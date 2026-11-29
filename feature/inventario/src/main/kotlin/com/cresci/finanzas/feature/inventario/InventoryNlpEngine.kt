package com.cresci.finanzas.feature.inventario

import android.content.Context
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.StockMovementType
import kotlin.math.max
import kotlin.math.min

data class ParsedInventoryCommand(
    val type: StockMovementType,
    val quantity: Int,
    val productQuery: String,
    val matchedProduct: InventoryProduct?,
    val unitAmount: Double?,
)

object InventoryNlpEngine {

    private const val PREFS_NAME = "cresci_nlp_dict"
    private const val KEY_RULES = "custom_category_rules"

    private val defaultKeywordCategories: Map<String, String> = mapOf(
        "jabon" to "Cuidado Personal",
        "shampoo" to "Cuidado Personal",
        "crema" to "Cuidado Personal",
        "pasta" to "Cuidado Personal",
        "desodorante" to "Cuidado Personal",
        "coca" to "Bebidas",
        "refresco" to "Bebidas",
        "soda" to "Bebidas",
        "agua" to "Bebidas",
        "jugo" to "Bebidas",
        "cafe" to "Bebidas",
        "cerveza" to "Bebidas",
        "leche" to "Lácteos",
        "queso" to "Lácteos",
        "yogurt" to "Lácteos",
        "mantequilla" to "Lácteos",
        "arroz" to "Abarrotes",
        "frijol" to "Abarrotes",
        "azucar" to "Abarrotes",
        "sal" to "Abarrotes",
        "aceite" to "Abarrotes",
        "harina" to "Abarrotes",
        "huevo" to "Abarrotes",
        "pan" to "Abarrotes",
        "cloro" to "Limpieza",
        "detergente" to "Limpieza",
        "escoba" to "Limpieza",
        "desinfectante" to "Limpieza",
        "papas" to "Snacks",
        "galleta" to "Snacks",
        "churro" to "Snacks",
        "dulce" to "Snacks",
    )

    fun loadCustomRules(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RULES, "") ?: ""
        if (raw.isBlank()) return emptyMap()
        return raw.split("\n")
            .mapNotNull { line ->
                val parts = line.split("=>", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0].trim().lowercase() to parts[1].trim()
                } else null
            }
            .toMap()
    }

    fun saveCustomRule(context: Context, keyword: String, category: String) {
        val current = loadCustomRules(context).toMutableMap()
        current[normalize(keyword)] = category.trim()
        val serialized = current.entries.joinToString("\n") { "${it.key}=>${it.value}" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RULES, serialized)
            .apply()
    }

    fun removeCustomRule(context: Context, keyword: String) {
        val current = loadCustomRules(context).toMutableMap()
        current.remove(normalize(keyword))
        val serialized = current.entries.joinToString("\n") { "${it.key}=>${it.value}" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RULES, serialized)
            .apply()
    }

    fun suggestCategory(
        name: String,
        description: String,
        customRules: Map<String, String>,
    ): String? {
        val text = normalize("$name $description")
        if (text.isBlank()) return null

        // Prioridad 1: diccionario configurable del usuario
        for ((kw, cat) in customRules) {
            if (kw.isNotBlank() && text.contains(kw)) return cat
        }
        // Prioridad 2: diccionario local integrado
        for ((kw, cat) in defaultKeywordCategories) {
            if (text.contains(kw)) return cat
        }
        return null
    }

    fun standardizeUnit(rawUnit: String): String {
        return when (normalize(rawUnit)) {
            "pza", "pz", "pieza", "piezas", "u", "und" -> "Unidad"
            "kg", "kilo", "kilos", "kilogramo", "kilogramos" -> "Kilogramo"
            "l", "lt", "lts", "litro", "litros" -> "Litro"
            "cj", "caja", "cajas" -> "Caja"
            "pq", "paq", "paquete", "paquetes", "bolsa" -> "Paquete"
            "m", "mt", "mts", "metro", "metros" -> "Metro"
            else -> rawUnit
        }
    }

    fun findSimilarProducts(
        candidateName: String,
        existing: List<InventoryProduct>,
        excludeId: String? = null,
    ): List<InventoryProduct> {
        val normCandidate = normalize(candidateName)
        if (normCandidate.length < 3) return emptyList()
        return existing.filter { prod ->
            if (prod.id == excludeId) return@filter false
            val normExisting = normalize(prod.name)
            val dist = levenshteinDistance(normCandidate, normExisting)
            val maxLen = max(normCandidate.length, normExisting.length)
            val similarity = if (maxLen == 0) 0.0 else 1.0 - (dist.toDouble() / maxLen)
            similarity >= 0.72 || normExisting.contains(normCandidate) || normCandidate.contains(normExisting)
        }
    }

    fun parseNaturalCommand(
        rawText: String,
        products: List<InventoryProduct>,
    ): ParsedInventoryCommand? {
        val norm = normalize(rawText)
        if (norm.isBlank()) return null

        val type = when {
            listOf("vendi", "venta", "salio", "salieron", "cobre", "despache").any { norm.contains(it) } ->
                StockMovementType.SALE
            listOf("merma", "dano", "danaron", "perdio", "vencio", "caduco", "ajuste").any { norm.contains(it) } ->
                StockMovementType.ADJUSTMENT
            listOf("ingresaron", "ingreso", "entraron", "entro", "llegaron", "compre", "compra", "agreg").any { norm.contains(it) } ->
                StockMovementType.ENTRY
            else -> StockMovementType.ENTRY
        }

        val qtyMatch = Regex("""\b(\d+)\b""").find(norm)
        val quantity = qtyMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1

        // Buscar precio después de "a ", "por ", "en " (ej: "a 20 lempiras", "a 25.50")
        val priceRegex = Regex("""(?:a|por|en)\s+(\d+(?:[.,]\d+)?)""")
        val priceMatch = priceRegex.find(norm)
        val unitAmount = priceMatch?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()

        // Extraer nombre aproximado del producto quitando verbos, números, moneda y preposiciones
        var cleaned = norm
        if (priceMatch != null) {
            cleaned = cleaned.replace(priceMatch.value, " ")
        }
        val stopWords = setOf(
            "ingresaron", "ingreso", "entraron", "entro", "llegaron", "compre", "compra",
            "vendi", "venta", "salio", "salieron", "cobre", "despache",
            "merma", "dano", "danaron", "perdio", "vencio", "caduco", "ajuste",
            "lempiras", "pesos", "dolares", "quetzales", "unidades", "unidad", "de", "el", "la", "los", "las", "un", "una"
        )
        val tokens = cleaned.split(Regex("""\s+"""))
            .filter { it.isNotBlank() && !it.all { ch -> ch.isDigit() } && it !in stopWords }
        val productQuery = tokens.joinToString(" ").trim()

        // Buscar mejor coincidencia en el catálogo local usando contains + Levenshtein
        val matched = if (productQuery.isNotBlank()) {
            products.filter { !it.isArchived }.minByOrNull { prod ->
                val pNorm = normalize(prod.name)
                if (pNorm.contains(productQuery) || productQuery.contains(pNorm)) {
                    0
                } else {
                    levenshteinDistance(productQuery, pNorm)
                }
            }?.takeIf { prod ->
                val pNorm = normalize(prod.name)
                val dist = levenshteinDistance(productQuery, pNorm)
                pNorm.contains(productQuery) || productQuery.contains(pNorm) || dist <= max(3, pNorm.length / 2)
            }
        } else null

        return ParsedInventoryCommand(
            type = type,
            quantity = quantity,
            productQuery = productQuery.replaceFirstChar { it.uppercase() },
            matchedProduct = matched,
            unitAmount = unitAmount,
        )
    }

    fun levenshteinDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[m][n]
    }

    private fun normalize(input: String): String {
        return input.lowercase()
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
            .replace("ñ", "n")
            .trim()
    }
}
