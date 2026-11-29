package com.cresci.finanzas.feature.asistente

import android.content.Context
import com.cresci.finanzas.core.model.Customer
import com.cresci.finanzas.core.model.InventoryProduct
import com.cresci.finanzas.core.model.StockMovementType
import com.cresci.finanzas.core.model.TransactionType
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.json.JSONArray
import org.json.JSONObject

enum class AutomaticMode(val label: String, val subtitle: String) {
    DICTIONARY("Diccionario", "Comandos, reglas y código local"),
    AGENTIC("Agéntico", "Planificador autónomo multi-herramienta"),
}

enum class DictionaryRuleType(val label: String, val codePrefix: String) {
    PRODUCT_ALIAS("Alias de producto", "producto"),
    ACTION_KEYWORD("Verbo / Acción", "accion"),
}

data class DictionaryCustomRule(
    val keyword: String,
    val type: DictionaryRuleType,
    val target: String,
)

data class DictionaryDefinitionItem(
    val category: String,
    val triggers: List<String>,
    val codeSyntax: String,
    val example: String,
)

enum class SalesQueryScope {
    TODAY,
    BY_DATE,
    ALL_TIME,
    TOP_PRODUCTS,
    BY_PRODUCT,
}

enum class AgentScreenDestination(val label: String) {
    CAJA("Caja Registradora"),
    METAS("Metas"),
    SERVICIOS("Servicios"),
    PERFIL("Perfil"),
    FIADOS("Fiados y WhatsApp"),
    INVENTARIO("Inventario"),
    PROVEEDORES("Proveedores"),
    REPORTES("Reportes"),
    FACTURACION("Facturación"),
    NOTIFICACIONES("Notificaciones"),
    INGRESO_INVENTARIO("Ingreso de Inventario"),
    VENTA_RAPIDA("Venta de Productos"),
}

sealed interface AutomaticAction {
    val codeSnippet: String
    val summaryTitle: String
    val summaryDetail: String
    val requiresConfirmation: Boolean

    data class RegisterSale(
        val product: InventoryProduct,
        val quantity: Int,
        val unitPriceMinor: Long,
        val totalMinor: Long,
        val matchedVia: String,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = true
    }

    data class RecordCashMovement(
        val type: TransactionType,
        val amountMinor: Long,
        val note: String,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = true
    }

    data class AdjustStock(
        val product: InventoryProduct,
        val movementType: StockMovementType,
        val quantity: Int,
        val reason: String,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = true
    }

    data class CreateProduct(
        val name: String,
        val unitPriceMinor: Long,
        val stock: Int,
        val unit: String,
        val category: String,
        val costPriceMinor: Long = 0L,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = true
    }

    data class CreateProductDraft(
        val name: String? = null,
        val unitPriceMinor: Long? = null,
        val stock: Int? = null,
        val unit: String = "Unidad",
        val category: String = "General",
        val costPriceMinor: Long = 0L,
        override val codeSnippet: String = "cresci.inventario.crearDraft()",
        override val summaryTitle: String = "Nuevo Producto (Asistente Guiado)",
        override val summaryDetail: String = "Completar datos del producto",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class AddToCart(
        val product: InventoryProduct,
        val quantity: Int,
        val unitPriceMinor: Long,
        val totalMinor: Long,
        val matchedVia: String,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class RemoveFromCart(
        val productQuery: String,
        val matchedProduct: InventoryProduct?,
        val quantity: Int? = null,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class CheckoutCart(
        override val codeSnippet: String = "cresci.carrito.cobrar()",
        override val summaryTitle: String = "Cobrar Carrito de Venta",
        override val summaryDetail: String = "Registrar venta completa en Caja e Inventario",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class ClearCart(
        override val codeSnippet: String = "cresci.carrito.vaciar()",
        override val summaryTitle: String = "Vaciar Carrito",
        override val summaryDetail: String = "Cancelar productos en el carrito",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class RecordFiado(
        val customerName: String,
        val matchedCustomer: Customer?,
        val isPayment: Boolean,
        val isFullSettlement: Boolean = false,
        val amountMinor: Long,
        val note: String,
        override val codeSnippet: String,
        override val summaryTitle: String,
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = true
    }

    data class RecordFiadoDraft(
        val customerName: String? = null,
        val matchedCustomer: Customer? = null,
        val isPayment: Boolean = false,
        val amountMinor: Long? = null,
        val note: String = "",
        override val codeSnippet: String = "cresci.fiados.asistenteGuiado()",
        override val summaryTitle: String = "Registro de Fiado (Asistente Guiado)",
        override val summaryDetail: String = "Completar cliente y monto",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryCustomerFiadoHistory(
        val customerName: String,
        val matchedCustomer: Customer?,
        override val codeSnippet: String,
        override val summaryTitle: String = "Estado de Cuenta de Fiado",
        override val summaryDetail: String,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryCashSummary(
        override val codeSnippet: String = "cresci.caja.resumen()",
        override val summaryTitle: String = "Consulta de Caja",
        override val summaryDetail: String = "Ingresos, gastos y saldo actual",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryLowStock(
        override val codeSnippet: String = "cresci.inventario.stockBajo()",
        override val summaryTitle: String = "Consulta de Stock Crítico",
        override val summaryDetail: String = "Productos por agotarse",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryReceivables(
        override val codeSnippet: String = "cresci.fiados.pendientes()",
        override val summaryTitle: String = "Consulta de Fiados",
        override val summaryDetail: String = "Cuentas por cobrar activas",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QuerySuppliers(
        override val codeSnippet: String = "cresci.proveedores.pendientes()",
        override val summaryTitle: String = "Consulta de Proveedores",
        override val summaryDetail: String = "Proveedores y pedidos pendientes",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryForecastAndAudit(
        override val codeSnippet: String = "cresci.automatic.auditoria360()",
        override val summaryTitle: String = "Pronóstico y Abastecimiento",
        override val summaryDetail: String = "Análisis de ventas y reposición",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QuerySalesStats(
        val scope: SalesQueryScope,
        val targetDate: LocalDate? = null,
        val showProductDetails: Boolean = true,
        val productQuery: String? = null,
        val matchedProduct: InventoryProduct? = null,
        override val codeSnippet: String = when (scope) {
            SalesQueryScope.TODAY -> "cresci.ventas.hoy()"
            SalesQueryScope.BY_DATE -> "cresci.ventas.fecha(\"${targetDate ?: ""}\")"
            SalesQueryScope.ALL_TIME -> "cresci.ventas.totalHistorico()"
            SalesQueryScope.TOP_PRODUCTS -> "cresci.ventas.masVendidos()"
            SalesQueryScope.BY_PRODUCT -> "cresci.ventas.producto(\"${matchedProduct?.name ?: productQuery.orEmpty()}\")"
        },
        override val summaryTitle: String = when (scope) {
            SalesQueryScope.TODAY -> "Ventas de Hoy"
            SalesQueryScope.BY_DATE -> "Ventas del ${targetDate ?: "Día"}"
            SalesQueryScope.ALL_TIME -> "Total de Ventas"
            SalesQueryScope.TOP_PRODUCTS -> "Productos Más Vendidos"
            SalesQueryScope.BY_PRODUCT -> "Ventas de ${matchedProduct?.name ?: productQuery ?: "Producto"}"
        },
        override val summaryDetail: String = when (scope) {
            SalesQueryScope.TODAY -> "Total vendido y detalle del día de hoy"
            SalesQueryScope.BY_DATE -> "Filtro de ventas por fecha"
            SalesQueryScope.ALL_TIME -> "Conteo y total acumulado de ventas"
            SalesQueryScope.TOP_PRODUCTS -> "Ranking de productos con mayor salida"
            SalesQueryScope.BY_PRODUCT -> "Detalle de ventas del producto"
        },
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryInventorySummary(
        val productQuery: String? = null,
        val matchedProduct: InventoryProduct? = null,
        override val codeSnippet: String = if (matchedProduct != null) {
            "cresci.inventario.producto(\"${matchedProduct.name}\")"
        } else {
            "cresci.inventario.resumen()"
        },
        override val summaryTitle: String = if (matchedProduct != null) {
            "Detalle de ${matchedProduct.name}"
        } else {
            "Resumen de Inventario"
        },
        override val summaryDetail: String = if (matchedProduct != null) {
            "Existencias y precio actual"
        } else {
            "Existencias totales y valoración"
        },
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class QueryExpensesAndProfit(
        val todayOnly: Boolean = false,
        override val codeSnippet: String = if (todayOnly) "cresci.caja.gastosYUtilidadHoy()" else "cresci.caja.gastosYUtilidad()",
        override val summaryTitle: String = if (todayOnly) "Gastos y Ganancias de Hoy" else "Gastos y Ganancias Totales",
        override val summaryDetail: String = "Balance operativo de ingresos y egresos",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class ConversationalReply(
        val replyText: String,
        val spokenText: String,
        val quickSuggestions: List<String> = emptyList(),
        val expectsFollowUp: Boolean = true,
        override val codeSnippet: String = "cresci.asistente.responder()",
        override val summaryTitle: String = "Asistente CRESCI",
        override val summaryDetail: String = "Asistencia conversacional",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class NavigateToScreen(
        val destination: AgentScreenDestination,
        override val codeSnippet: String = "cresci.app.abrir(\"${destination.name.lowercase()}\")",
        override val summaryTitle: String = "Abrir ${destination.label}",
        override val summaryDetail: String = "Navegando automáticamente a ${destination.label}",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class DictionaryHelp(
        override val codeSnippet: String = "cresci.diccionario.ayuda()",
        override val summaryTitle: String = "Guía de Comandos y Código",
        override val summaryDetail: String = "Muestra ejemplos compatibles",
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }

    data class Unrecognized(
        val rawInput: String,
        val suggestedHint: String,
        val quickSuggestions: List<String> = emptyList(),
        override val codeSnippet: String = "// Sugerencia inteligente de comando",
        override val summaryTitle: String = "¿Qué deseas hacer?",
        override val summaryDetail: String = suggestedHint,
    ) : AutomaticAction {
        override val requiresConfirmation: Boolean = false
    }
}

object CresciDictionaryEngine {

    private const val PREFS_NAME = "cresci_automatic_dict"
    private const val KEY_CUSTOM_RULES = "custom_rules_json"

    val actionTokenTargets = listOf(
        "VENTA",
        "CARRITO_AGREGAR",
        "CREAR_PRODUCTO",
        "INGRESO",
        "GASTO",
        "ENTRADA_STOCK",
        "MERMA_STOCK",
        "FIADO",
        "ABONO",
    )

    val builtInDefinitions: List<DictionaryDefinitionItem> = listOf(
        DictionaryDefinitionItem(
            category = "Registrar Venta",
            triggers = listOf("vendi", "venta", "vende", "cobre", "despache", "/venta", "venta(...)"),
            codeSyntax = "cresci.venta(producto, cant, [precio])",
            example = "Vendi 3 cocas  •  /venta coca 3",
        ),
        DictionaryDefinitionItem(
            category = "Carrito Conversacional",
            triggers = listOf("al carrito", "agrega al carrito", "quita", "cobrar carrito", "/carrito", "/cobrar"),
            codeSyntax = "cresci.carrito.agregar(producto, cant)",
            example = "Agrega 2 cocas al carrito  •  Cobrar carrito",
        ),
        DictionaryDefinitionItem(
            category = "Crear Producto en Inventario",
            triggers = listOf("crear producto", "nuevo producto", "registrar producto", "/crear", "crear(...)"),
            codeSyntax = "cresci.inventario.crear(nombre, precio, stock)",
            example = "Crear producto Café Molido precio 45 stock 10  •  /crear Café 45 10",
        ),
        DictionaryDefinitionItem(
            category = "Gasto / Compra en Caja",
            triggers = listOf("gasto", "gaste", "pague", "pago", "compre", "/gasto", "gasto(...)"),
            codeSyntax = "cresci.caja.gasto(monto, concepto)",
            example = "Gaste 250 en luz  •  /gasto 250 luz",
        ),
        DictionaryDefinitionItem(
            category = "Ingreso en Caja",
            triggers = listOf("ingreso", "ingrese", "recibi", "entrada caja", "/ingreso", "ingreso(...)"),
            codeSyntax = "cresci.caja.ingreso(monto, concepto)",
            example = "Ingreso 800 por servicio  •  /ingreso 800 servicio",
        ),
        DictionaryDefinitionItem(
            category = "Entrada o Merma de Stock",
            triggers = listOf("entraron", "meter al inventario", "agregar al inventario", "llegaron", "merma", "/stock"),
            codeSyntax = "cresci.inventario.ajustar(producto, delta)",
            example = "Meter 12 panes al inventario  •  Merma 2 leches",
        ),
        DictionaryDefinitionItem(
            category = "Fiados y Abonos",
            triggers = listOf("fiado", "fiados", "me debe", "quedo debiendo", "abono", "ya pago", "liquido", "/fiado", "/abono"),
            codeSyntax = "cresci.fiados.registrar(cliente, monto, fecha)",
            example = "Anota en fiados que Juan me debe 600 lps  •  Juan ya pagó lo que me debía",
        ),
        DictionaryDefinitionItem(
            category = "Consultas de Ventas e Inventario",
            triggers = listOf("cuantos productos vendi hoy", "vendidos por todo", "mas vendido", "stock bajo", "productos tengo"),
            codeSyntax = "cresci.ventas.hoy()  •  cresci.inventario.stockBajo()",
            example = "Dime cuántos productos he vendido hoy  •  Stock de productos bajos",
        ),
        DictionaryDefinitionItem(
            category = "Consultas de Caja y Pronóstico",
            triggers = listOf("caja", "resumen", "cuanto gaste", "ganancias", "quien debe", "proveedores", "prediccion"),
            codeSyntax = "cresci.consulta(modulo)",
            example = "¿Cómo va la caja?  •  ¿Cuánto gasté hoy?  •  Auditoría 360°",
        ),
    )

    private val saleVerbs = setOf("vendi", "vendio", "venta", "vende", "vender", "cobre", "cobro", "despache", "facture")
    private val expenseVerbs = setOf("gasto", "gaste", "gastar", "pague", "pagar", "compre", "comprar", "egreso", "salio dinero")
    private val incomeVerbs = setOf("ingreso", "ingrese", "recibi", "recibio", "gane", "abono caja")
    private val stockEntryVerbs = setOf(
        "entraron", "entro", "llegaron", "llego", "ingresaron", "abasteci", "reabasteci",
        "sumar stock", "agregar stock", "anadir stock", "meter stock",
        "meter", "mete", "meti", "ingresar al inventario", "agregar al inventario",
        "anadir al inventario", "poner en inventario", "meter al inventario",
    )
    private val stockWasteVerbs = setOf("merma", "dano", "danaron", "vencio", "caduco", "perdio", "ajuste", "baja stock")
    private val fiadoChargeVerbs = setOf(
        "fiado", "fiados", "fiao", "fiar", "fie", "fiale", "deuda", "credito", "anotar deuda",
        "me debe", "nos debe", "me quedo debiendo", "quedo debiendo", "debiendo",
        "saco fiado", "llevo fiado", "en fiados", "a fiados", "en fiado",
    )
    private val fiadoPaymentVerbs = setOf(
        "abono", "abono de", "abona", "abonar", "abone",
        "me pago", "ya pago", "ya me pago", "pago lo que", "pago todo", "pago su",
        "pago deuda", "pago fiado", "pago de", "liquido", "liquidar", "saldar", "saldo su",
    )
    private val cartRemoveVerbs = setOf("quita", "quitar", "elimina", "eliminar", "saca", "sacar", "borra", "borrar", "remueve", "remover")
    private val cartCheckoutVerbs = setOf(
        "cobrar carrito", "cobra carrito", "cierra carrito", "cerrar carrito",
        "finalizar carrito", "finalizar venta", "finaliza venta", "finaliza la venta",
        "completar venta", "completa la venta", "confirmar carrito",
        "cobrar la venta", "cobra la venta", "cobrar venta", "cobra venta",
        "cierra la venta", "cerrar la venta", "terminar venta", "termina la venta",
        "haz el cobro", "hacer el cobro", "realiza el cobro", "cobrar todo",
        "pasa a caja", "pasar a caja",
    )
    private val cartClearVerbs = setOf("vaciar carrito", "limpiar carrito", "cancelar carrito", "borrar carrito")

    private val stopWords = setOf(
        "de", "del", "la", "el", "los", "las", "un", "una", "unos", "unas",
        "por", "para", "en", "con", "a", "al", "y", "e", "pesos", "lempiras",
        "dolares", "quetzales", "cordobas", "unidades", "unidad", "pzas", "piezas",
        "quiero", "quisiera", "necesito", "voy", "dame", "ponme", "registrar",
        "botella", "botellas", "lata", "latas", "bolsa", "bolsas", "caja", "cajas",
        "paquete", "paquetes", "litro", "litros", "kilo", "kilos",
    )

    fun loadCustomRules(context: Context): List<DictionaryCustomRule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_RULES, null)
        if (raw.isNullOrBlank()) return defaultStarterRules()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeName = obj.optString("type", DictionaryRuleType.PRODUCT_ALIAS.name)
                    val type = runCatching { DictionaryRuleType.valueOf(typeName) }
                        .getOrDefault(DictionaryRuleType.PRODUCT_ALIAS)
                    val kw = obj.optString("keyword").trim()
                    val target = obj.optString("target").trim()
                    if (kw.isNotBlank() && target.isNotBlank()) {
                        add(DictionaryCustomRule(keyword = kw, type = type, target = target))
                    }
                }
            }
        }.getOrDefault(defaultStarterRules())
    }

    fun saveCustomRule(context: Context, rule: DictionaryCustomRule): List<DictionaryCustomRule> {
        val normKw = normalize(rule.keyword)
        if (normKw.isBlank() || rule.target.isBlank()) return loadCustomRules(context)
        val current = loadCustomRules(context)
            .filterNot { normalize(it.keyword) == normKw && it.type == rule.type }
            .toMutableList()
        current.add(0, rule.copy(keyword = rule.keyword.trim(), target = rule.target.trim()))
        persistRules(context, current)
        return current
    }

    fun deleteCustomRule(context: Context, rule: DictionaryCustomRule): List<DictionaryCustomRule> {
        val normKw = normalize(rule.keyword)
        val updated = loadCustomRules(context)
            .filterNot { normalize(it.keyword) == normKw && it.type == rule.type }
        persistRules(context, updated)
        return updated
    }

    private fun persistRules(context: Context, rules: List<DictionaryCustomRule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("keyword", r.keyword)
                    put("type", r.type.name)
                    put("target", r.target)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_RULES, arr.toString())
            .apply()
    }

    private fun defaultStarterRules(): List<DictionaryCustomRule> = listOf(
        DictionaryCustomRule("chesco", DictionaryRuleType.PRODUCT_ALIAS, "Coca Cola"),
        DictionaryCustomRule("soda", DictionaryRuleType.PRODUCT_ALIAS, "Coca Cola"),
        DictionaryCustomRule("despacho", DictionaryRuleType.ACTION_KEYWORD, "VENTA"),
        DictionaryCustomRule("reabastecer", DictionaryRuleType.ACTION_KEYWORD, "ENTRADA_STOCK"),
    )

    fun parseCompoundCommands(
        rawText: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        customRules: List<DictionaryCustomRule>,
        currencySymbol: String,
    ): List<AutomaticAction> {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return emptyList()

        // Si empieza con sintaxis de función o slash único, parsear directo
        val parts = if (trimmed.startsWith("/") || trimmed.contains("(")) {
            trimmed.split(";").map { it.trim() }.filter { it.isNotBlank() }
        } else {
            trimmed.split(
                Regex(
                    """\s*(?:;|\by luego\b|\by también\b|\by\b(?=\s+(?:vendi|vende|venta|gaste|gasto|pague|ingreso|entraron|meter|merma|fiado|abono|anota|registra|revisa|consulta|crear|nuevo|agrega|quita|elimina|cobra)))\s*""",
                    RegexOption.IGNORE_CASE,
                )
            )
                .map { it.trim() }
                .filter { it.isNotBlank() }
        }

        if (parts.size <= 1) {
            return listOf(parseSingleCommand(trimmed, products, customers, customRules, currencySymbol))
        }
        return parts.map { parseSingleCommand(it, products, customers, customRules, currencySymbol) }
    }

    fun parseSingleCommand(
        rawText: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        customRules: List<DictionaryCustomRule>,
        currencySymbol: String,
    ): AutomaticAction {
        val trimmed = rawText.trim()
        val norm = normalize(trimmed)
        if (norm.isBlank()) {
            return AutomaticAction.DictionaryHelp()
        }

        // 0. Comandos explícitos tipo código: /comando ... o comando(args)
        parseExplicitCodeCommand(trimmed, norm, products, customers, customRules, currencySymbol)?.let {
            return it
        }

        // 1. Verificar reglas de acción personalizadas en el diccionario
        val actionOverrides = customRules.filter { it.type == DictionaryRuleType.ACTION_KEYWORD }
        val customActionToken = actionOverrides.firstOrNull { rule ->
            containsWordOrPrefix(norm, normalize(rule.keyword))
        }?.target

        // 2. Consultas analíticas, estadísticas de ventas, inventario y conversación natural
        if (customActionToken == null) {
            parseAnalyticalOrConversationalQuery(
                rawText = trimmed,
                norm = norm,
                products = products,
                customers = customers,
                customRules = customRules,
            )?.let { return it }
        }

        // 2b. Acciones explícitas del Carrito de Venta
        if (cartClearVerbs.any { norm.contains(it) }) {
            return AutomaticAction.ClearCart()
        }
        if (cartCheckoutVerbs.any { norm.contains(it) } ||
            norm in setOf("cobrar", "cobra", "cobralo", "cobrala", "cobrame", "finalizar", "terminar")
        ) {
            return AutomaticAction.CheckoutCart()
        }
        val mentionsCart = norm.contains("carrito") || customActionToken == "CARRITO_AGREGAR"
        if (mentionsCart && hasVerb(norm, cartRemoveVerbs)) {
            val qty = if (hasNumberOrSpokenNumber(norm)) extractQuantity(norm) else null
            val productMatch = findBestProduct(norm, products, customRules)
            val fallbackQuery = cleanProductSearchQuery(norm, cartRemoveVerbs + setOf("carrito", "del", "de", "el", "la"))
            return AutomaticAction.RemoveFromCart(
                productQuery = productMatch?.first?.name ?: fallbackQuery,
                matchedProduct = productMatch?.first,
                quantity = qty,
                codeSnippet = "cresci.carrito.quitar(producto=\"${productMatch?.first?.name ?: fallbackQuery}\")",
                summaryTitle = "Quitar del Carrito",
                summaryDetail = productMatch?.first?.name ?: fallbackQuery.ifBlank { "Último artículo" },
            )
        }
        if (mentionsCart) {
            val qty = extractQuantity(norm) ?: 1
            val explicitUnitPrice = extractExplicitPrice(norm)
            val productMatch = findBestProduct(norm, products, customRules)
            if (productMatch != null) {
                val product = productMatch.first
                val unitMinor = explicitUnitPrice?.let { (it * 100.0).roundToLong() } ?: product.unitPrice.amountMinor
                val totalMinor = unitMinor * qty.toLong()
                val totalStr = "$currencySymbol${"%.2f".format(totalMinor / 100.0)}"
                return AutomaticAction.AddToCart(
                    product = product,
                    quantity = qty,
                    unitPriceMinor = unitMinor,
                    totalMinor = totalMinor,
                    matchedVia = productMatch.second,
                    codeSnippet = "cresci.carrito.agregar(producto=\"${product.name}\", cant=$qty)",
                    summaryTitle = "Agregar al Carrito",
                    summaryDetail = "${qty}x ${product.name} • $totalStr",
                )
            }
        }

        // 3. Crear Producto nuevo en Inventario
        val isCreateProduct = customActionToken == "CREAR_PRODUCTO" || isCreateProductIntent(norm)
        if (isCreateProduct) {
            return parseCreateProductOrDraft(trimmed, norm, currencySymbol)
        }

        // 4. Fiados / Abonos / Liquidación de cuentas
        val customerMatchEarly = findBestCustomer(norm, customers)
        val hasCustomerPaymentSignals = customerMatchEarly != null && (
            containsWordOrPrefix(norm, "pago") ||
                containsWordOrPrefix(norm, "abono") ||
                norm.contains("liquido") ||
                norm.contains("saldar") ||
                norm.contains("saldado")
            )
        val isFiadoPayment = customActionToken == "ABONO" || hasVerb(norm, fiadoPaymentVerbs) || hasCustomerPaymentSignals
        val isFiadoCharge = customActionToken == "FIADO" || hasVerb(norm, fiadoChargeVerbs) || isCreateFiadoRecordIntent(norm)
        if (isFiadoPayment || isFiadoCharge) {
            val amount = extractFirstDecimal(replaceSpokenNumbers(norm))
            val customerName = customerMatchEarly?.name ?: extractFiadoCustomerName(trimmed)
            val treatAsPayment = isFiadoPayment && !hasExplicitChargeSignal(norm)
            val isFullSettlement = treatAsPayment && amount == null && isFullSettlementPhrase(norm)
            val note = extractFiadoNote(trimmed, isPayment = treatAsPayment, isFullSettlement = isFullSettlement)

            if (isFullSettlement && customerName.isNotBlank()) {
                return AutomaticAction.RecordFiado(
                    customerName = customerName,
                    matchedCustomer = customerMatchEarly,
                    isPayment = true,
                    isFullSettlement = true,
                    amountMinor = 0L,
                    note = note,
                    codeSnippet = "cresci.fiados.liquidar(cliente=\"$customerName\")",
                    summaryTitle = "Liquidar Cuenta de Fiado",
                    summaryDetail = "$customerName • Pago total de saldo",
                )
            }

            if (amount != null && amount > 0.0 && customerName.isNotBlank()) {
                val amountMinor = (amount * 100.0).roundToLong()
                val fn = if (treatAsPayment) "abonar" else "cargar"
                val actionTitle = if (treatAsPayment) "Registrar Abono de Fiado" else "Registrar Fiado a Cliente"
                val formattedMoney = "$currencySymbol${"%.2f".format(amount)}"
                return AutomaticAction.RecordFiado(
                    customerName = customerName,
                    matchedCustomer = customerMatchEarly,
                    isPayment = treatAsPayment,
                    isFullSettlement = false,
                    amountMinor = amountMinor,
                    note = note,
                    codeSnippet = "cresci.fiados.$fn(cliente=\"$customerName\", monto=$formattedMoney)",
                    summaryTitle = actionTitle,
                    summaryDetail = "$customerName • $formattedMoney",
                )
            }

            // Comando incompleto de fiado/abono -> iniciar flujo guiado en Modo Agéntico
            return AutomaticAction.RecordFiadoDraft(
                customerName = customerName.ifBlank { null },
                matchedCustomer = customerMatchEarly,
                isPayment = treatAsPayment,
                amountMinor = amount?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() },
                note = note,
                codeSnippet = "cresci.fiados.asistenteGuiado(cliente=\"${customerName.ifBlank { "?" }}\")",
                summaryTitle = if (treatAsPayment) "Registrar Abono (Asistente Guiado)" else "Nuevo Registro de Fiado (Guiado)",
                summaryDetail = buildString {
                    append(customerName.ifBlank { "Cliente pendiente" })
                    amount?.takeIf { it > 0.0 }?.let { append(" • $currencySymbol${"%.2f".format(it)}") }
                },
            )
        }

        // 5. Stock: Entrada o Merma ("meter 10 cocas al inventario", "entraron 12 panes", etc.)
        val isStockEntry = customActionToken == "ENTRADA_STOCK" ||
            hasVerb(norm, stockEntryVerbs) ||
            ((norm.contains("inventario") || norm.contains("stock")) &&
                (norm.contains("agrega") || norm.contains("anade") || norm.contains("mete") || norm.contains("ingresa") || norm.contains("pone") || norm.contains("suma")))
        val isStockWaste = customActionToken == "MERMA_STOCK" || hasVerb(norm, stockWasteVerbs)
        if (isStockEntry || isStockWaste) {
            val qty = extractQuantity(norm) ?: 1
            val productMatch = findBestProduct(norm, products, customRules)
            if (productMatch != null) {
                val moveType = if (isStockWaste) StockMovementType.ADJUSTMENT else StockMovementType.ENTRY
                val fn = if (isStockWaste) "merma" else "entrada"
                val delta = if (isStockWaste) -qty else qty
                return AutomaticAction.AdjustStock(
                    product = productMatch.first,
                    movementType = moveType,
                    quantity = qty,
                    reason = if (isStockWaste) "Merma/Ajuste vía Cresci Automatic" else "Entrada vía Cresci Automatic",
                    codeSnippet = "cresci.inventario.$fn(producto=\"${productMatch.first.name}\", delta=$delta)",
                    summaryTitle = if (isStockWaste) "Registrar Merma / Ajuste" else "Registrar Entrada de Stock",
                    summaryDetail = "${productMatch.first.name} (${if (delta >= 0) "+$delta" else "$delta"} ${productMatch.first.unit})",
                )
            } else if (isStockEntry) {
                // Si intentó meter un producto al inventario que aún no existe, proponer crearlo guiado
                val candidateName = extractCandidateProductNameFromStock(trimmed)
                if (candidateName.isNotBlank()) {
                    return AutomaticAction.CreateProductDraft(
                        name = candidateName,
                        stock = if (hasNumberOrSpokenNumber(norm)) qty else null,
                        unit = inferUnit(norm),
                        category = inferCategory(normalize(candidateName)),
                        codeSnippet = "cresci.inventario.crearDraft(nombre=\"$candidateName\", stock=$qty)",
                        summaryTitle = "Producto nuevo detectado",
                        summaryDetail = "\"$candidateName\" no existe en inventario; completar precio para crearlo",
                    )
                }
            }
        }

        // 6. Venta de productos (prioridad si hay verbo de venta o match claro de producto + cantidad)
        val isSale = customActionToken == "VENTA" || hasVerb(norm, saleVerbs)
        if (isSale) {
            val qty = extractQuantity(norm) ?: 1
            val explicitUnitPrice = extractExplicitPrice(norm)
            val productMatch = findBestProduct(norm, products, customRules)
            if (productMatch != null) {
                val product = productMatch.first
                val unitMinor = explicitUnitPrice?.let { (it * 100.0).roundToLong() } ?: product.unitPrice.amountMinor
                val totalMinor = unitMinor * qty.toLong()
                val totalStr = "$currencySymbol${"%.2f".format(totalMinor / 100.0)}"
                return AutomaticAction.RegisterSale(
                    product = product,
                    quantity = qty,
                    unitPriceMinor = unitMinor,
                    totalMinor = totalMinor,
                    matchedVia = productMatch.second,
                    codeSnippet = "cresci.venta(producto=\"${product.name}\", cant=$qty, total=\"$totalStr\")",
                    summaryTitle = "Registrar Venta de Producto",
                    summaryDetail = "${qty}x ${product.name} • Total $totalStr",
                )
            } else {
                val missingName = cleanProductSearchQuery(norm, saleVerbs)
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                if (missingName.isNotBlank()) {
                    return AutomaticAction.Unrecognized(
                        rawInput = trimmed,
                        suggestedHint = "No encontré \"$missingName\" en tu catálogo activo. Puedes crearlo ahora o consultar los productos que tienes disponibles.",
                        quickSuggestions = listOf(
                            "Crear producto $missingName",
                            "¿Cuáles son los productos de mi catálogo?",
                            "Stock bajo",
                        ),
                    )
                }
            }
        }

        // 7. Gasto o Ingreso en Caja
        val isExpense = customActionToken == "GASTO" || hasVerb(norm, expenseVerbs)
        val isIncome = customActionToken == "INGRESO" || hasVerb(norm, incomeVerbs)
        if (isExpense || isIncome) {
            val amount = extractFirstDecimal(norm)
            if (amount != null && amount > 0.0) {
                val amountMinor = (amount * 100.0).roundToLong()
                val type = if (isExpense && !isIncome) TransactionType.EXPENSE else TransactionType.INCOME
                val concept = cleanConceptText(trimmed, if (type == TransactionType.EXPENSE) expenseVerbs else incomeVerbs)
                val fn = if (type == TransactionType.EXPENSE) "gasto" else "ingreso"
                val totalStr = "$currencySymbol${"%.2f".format(amount)}"
                return AutomaticAction.RecordCashMovement(
                    type = type,
                    amountMinor = amountMinor,
                    note = concept,
                    codeSnippet = "cresci.caja.$fn(monto=$totalStr, concepto=\"$concept\")",
                    summaryTitle = if (type == TransactionType.EXPENSE) "Registrar Gasto en Caja" else "Registrar Ingreso en Caja",
                    summaryDetail = "$concept • $totalStr",
                )
            }
        }

        // 8. Fallback inteligente: si mencionó un producto claro (con o sin cantidad, ej. "cocacola 20 botellas"), interpretarlo como venta
        val implicitProductMatch = findBestProduct(norm, products, customRules)
        if (implicitProductMatch != null) {
            val qty = extractQuantity(norm) ?: 1
            val product = implicitProductMatch.first
            val unitMinor = product.unitPrice.amountMinor
            val totalMinor = unitMinor * qty.toLong()
            val totalStr = "$currencySymbol${"%.2f".format(totalMinor / 100.0)}"
            return AutomaticAction.RegisterSale(
                product = product,
                quantity = qty,
                unitPriceMinor = unitMinor,
                totalMinor = totalMinor,
                matchedVia = implicitProductMatch.second,
                codeSnippet = "cresci.venta(producto=\"${product.name}\", cant=$qty, total=\"$totalStr\")",
                summaryTitle = "Registrar Venta de Producto",
                summaryDetail = "${qty}x ${product.name} • Total $totalStr",
            )
        }

        return buildSmartUnrecognized(trimmed, norm)
    }

    private fun parseExplicitCodeCommand(
        raw: String,
        norm: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        customRules: List<DictionaryCustomRule>,
        currencySymbol: String,
    ): AutomaticAction? {
        // Soporta /comando args  ó  comando(args)
        val slashMatch = Regex("""^/([a-zA-Z_]+)\s*(.*)$""").find(raw.trim())
        val fnMatch = Regex("""^(?:cresci\.)?(?:[a-z]+\.)?([a-zA-Z_]+)\((.*)\)$""").find(raw.trim())

        val cmd: String
        val argsRaw: String
        when {
            slashMatch != null -> {
                cmd = normalize(slashMatch.groupValues[1])
                argsRaw = slashMatch.groupValues[2].trim()
            }
            fnMatch != null -> {
                cmd = normalize(fnMatch.groupValues[1])
                argsRaw = fnMatch.groupValues[2].replace("\"", "").replace(",", " ").trim()
            }
            else -> return null
        }

        val normArgs = normalize(argsRaw)

        return when (cmd) {
            "caja", "resumen", "balance" -> AutomaticAction.QueryCashSummary()
            "ventas", "vendidos", "ventas_hoy" -> AutomaticAction.QuerySalesStats(SalesQueryScope.TODAY)
            "ventas_total", "total_vendido" -> AutomaticAction.QuerySalesStats(SalesQueryScope.ALL_TIME)
            "mas_vendidos", "top_ventas" -> AutomaticAction.QuerySalesStats(SalesQueryScope.TOP_PRODUCTS)
            "inventario" -> AutomaticAction.QueryInventorySummary()
            "ganancias", "gastos", "utilidad" -> AutomaticAction.QueryExpensesAndProfit()
            "stockbajo", "stock_bajo", "faltantes" -> AutomaticAction.QueryLowStock()
            "fiados", "pendientes" -> AutomaticAction.QueryReceivables()
            "proveedores" -> AutomaticAction.QuerySuppliers()
            "auditoria", "prediccion", "pronostico" -> AutomaticAction.QueryForecastAndAudit()
            "ayuda", "help" -> AutomaticAction.DictionaryHelp()
            "venta", "vender", "sell" -> {
                val qty = extractQuantity(normArgs) ?: 1
                val productMatch = findBestProduct(normArgs, products, customRules)
                if (productMatch != null) {
                    val product = productMatch.first
                    val totalMinor = product.unitPrice.amountMinor * qty.toLong()
                    val totalStr = "$currencySymbol${"%.2f".format(totalMinor / 100.0)}"
                    AutomaticAction.RegisterSale(
                        product = product,
                        quantity = qty,
                        unitPriceMinor = product.unitPrice.amountMinor,
                        totalMinor = totalMinor,
                        matchedVia = productMatch.second,
                        codeSnippet = "cresci.venta(producto=\"${product.name}\", cant=$qty, total=\"$totalStr\")",
                        summaryTitle = "Registrar Venta (Código)",
                        summaryDetail = "${qty}x ${product.name} • Total $totalStr",
                    )
                } else {
                    AutomaticAction.Unrecognized(
                        rawInput = raw,
                        suggestedHint = "No encontré ese producto en inventario. Usa /venta <producto> <cantidad>.",
                    )
                }
            }
            "gasto", "egreso" -> {
                val amount = extractFirstDecimal(normArgs)
                if (amount != null && amount > 0.0) {
                    val minor = (amount * 100.0).roundToLong()
                    val concept = normArgs.replace(Regex("""\b\d+(?:[.,]\d+)?\b"""), "").trim().ifBlank { "Gasto operativo" }
                    val totalStr = "$currencySymbol${"%.2f".format(amount)}"
                    AutomaticAction.RecordCashMovement(
                        type = TransactionType.EXPENSE,
                        amountMinor = minor,
                        note = concept.replaceFirstChar { it.uppercase() },
                        codeSnippet = "cresci.caja.gasto(monto=$totalStr, concepto=\"$concept\")",
                        summaryTitle = "Registrar Gasto (Código)",
                        summaryDetail = "$concept • $totalStr",
                    )
                } else null
            }
            "ingreso", "entrada_caja" -> {
                val amount = extractFirstDecimal(normArgs)
                if (amount != null && amount > 0.0) {
                    val minor = (amount * 100.0).roundToLong()
                    val concept = normArgs.replace(Regex("""\b\d+(?:[.,]\d+)?\b"""), "").trim().ifBlank { "Ingreso directo" }
                    val totalStr = "$currencySymbol${"%.2f".format(amount)}"
                    AutomaticAction.RecordCashMovement(
                        type = TransactionType.INCOME,
                        amountMinor = minor,
                        note = concept.replaceFirstChar { it.uppercase() },
                        codeSnippet = "cresci.caja.ingreso(monto=$totalStr, concepto=\"$concept\")",
                        summaryTitle = "Registrar Ingreso (Código)",
                        summaryDetail = "$concept • $totalStr",
                    )
                } else null
            }
            "stock", "entrada", "merma" -> {
                val isWaste = cmd == "merma" || argsRaw.contains("-")
                val qty = extractQuantity(normArgs) ?: 1
                val productMatch = findBestProduct(normArgs, products, customRules)
                if (productMatch != null) {
                    val moveType = if (isWaste) StockMovementType.ADJUSTMENT else StockMovementType.ENTRY
                    val delta = if (isWaste) -qty else qty
                    AutomaticAction.AdjustStock(
                        product = productMatch.first,
                        movementType = moveType,
                        quantity = qty,
                        reason = "Código /$cmd vía Cresci Automatic",
                        codeSnippet = "cresci.inventario.${if (isWaste) "merma" else "entrada"}(producto=\"${productMatch.first.name}\", delta=$delta)",
                        summaryTitle = if (isWaste) "Registrar Merma (Código)" else "Entrada de Stock (Código)",
                        summaryDetail = "${productMatch.first.name} (${if (delta >= 0) "+$delta" else "$delta"} ${productMatch.first.unit})",
                    )
                } else null
            }
            "carrito", "add_cart", "agregar_carrito" -> {
                val qty = extractQuantity(normArgs) ?: 1
                val productMatch = findBestProduct(normArgs, products, customRules)
                if (productMatch != null) {
                    val product = productMatch.first
                    val totalMinor = product.unitPrice.amountMinor * qty.toLong()
                    val totalStr = "$currencySymbol${"%.2f".format(totalMinor / 100.0)}"
                    AutomaticAction.AddToCart(
                        product = product,
                        quantity = qty,
                        unitPriceMinor = product.unitPrice.amountMinor,
                        totalMinor = totalMinor,
                        matchedVia = productMatch.second,
                        codeSnippet = "cresci.carrito.agregar(producto=\"${product.name}\", cant=$qty)",
                        summaryTitle = "Agregar al Carrito (Código)",
                        summaryDetail = "${qty}x ${product.name} • $totalStr",
                    )
                } else {
                    AutomaticAction.Unrecognized(
                        rawInput = raw,
                        suggestedHint = "No encontré ese producto. Usa /carrito <producto> <cantidad>.",
                    )
                }
            }
            "quitar", "eliminar", "sacar" -> {
                val qty = if (hasNumberOrSpokenNumber(normArgs)) extractQuantity(normArgs) else null
                val productMatch = findBestProduct(normArgs, products, customRules)
                AutomaticAction.RemoveFromCart(
                    productQuery = productMatch?.first?.name ?: argsRaw,
                    matchedProduct = productMatch?.first,
                    quantity = qty,
                    codeSnippet = "cresci.carrito.quitar(producto=\"${productMatch?.first?.name ?: argsRaw}\")",
                    summaryTitle = "Quitar del Carrito (Código)",
                    summaryDetail = productMatch?.first?.name ?: argsRaw.ifBlank { "Último artículo" },
                )
            }
            "cobrar", "finalizar_carrito" -> AutomaticAction.CheckoutCart()
            "vaciar_carrito" -> AutomaticAction.ClearCart()
            "crear", "crear_producto", "nuevo_producto", "producto" -> {
                parseCreateProductFromCodeArgs(argsRaw, normArgs, currencySymbol)
            }
            "fiado", "abono" -> {
                val isPay = cmd == "abono"
                val amount = extractFirstDecimal(normArgs)
                if (amount != null && amount > 0.0) {
                    val minor = (amount * 100.0).roundToLong()
                    val customerMatch = findBestCustomer(normArgs, customers)
                    val fallbackName = argsRaw.replace(Regex("""\b\d+(?:[.,]\d+)?\b"""), "").trim()
                    val finalName = customerMatch?.name ?: fallbackName.replaceFirstChar { it.uppercase() }
                    if (finalName.isNotBlank()) {
                        val totalStr = "$currencySymbol${"%.2f".format(amount)}"
                        AutomaticAction.RecordFiado(
                            customerName = finalName,
                            matchedCustomer = customerMatch,
                            isPayment = isPay,
                            amountMinor = minor,
                            note = raw,
                            codeSnippet = "cresci.fiados.${if (isPay) "abonar" else "cargar"}(cliente=\"$finalName\", monto=$totalStr)",
                            summaryTitle = if (isPay) "Registrar Abono (Código)" else "Registrar Fiado (Código)",
                            summaryDetail = "$finalName • $totalStr",
                        )
                    } else null
                } else null
            }
            else -> null
        }
    }

    fun findBestProduct(
        normQuery: String,
        products: List<InventoryProduct>,
        customRules: List<DictionaryCustomRule>,
    ): Pair<InventoryProduct, String>? {
        val activeProducts = products.filter { !it.isArchived }
        if (activeProducts.isEmpty()) return null

        // 1. Alias personalizados del diccionario
        val aliasRules = customRules.filter { it.type == DictionaryRuleType.PRODUCT_ALIAS }
        for (rule in aliasRules) {
            val normAlias = normalize(rule.keyword)
            if (normAlias.isNotBlank() && containsWordOrPrefix(normQuery, normAlias)) {
                val targetNorm = normalize(rule.target)
                val targetProd = activeProducts.firstOrNull { prod ->
                    val pNorm = normalize(prod.name)
                    pNorm == targetNorm || pNorm.contains(targetNorm) || targetNorm.contains(pNorm)
                }
                if (targetProd != null) {
                    return targetProd to "Alias \"${rule.keyword}\""
                }
            }
        }

        // 2. Tokens limpios del query (separando también guiones como "coca-colas")
        val searchNorm = normQuery.replace("-", " ").replace(Regex("""\s+"""), " ").trim()
        val queryTokens = searchNorm
            .split(Regex("""\s+"""))
            .map { singularize(it) }
            .filter { it.length >= 2 && it !in stopWords && !it.all { ch -> ch.isDigit() } }

        var bestProduct: InventoryProduct? = null
        var bestScore = 0.0

        for (prod in activeProducts) {
            val prodNorm = normalize(prod.name).replace("-", " ").replace(Regex("""\s+"""), " ").trim()
            val prodCompact = prodNorm.replace(" ", "")
            val queryCompact = searchNorm.replace(" ", "")
            val prodTokens = prodNorm.split(Regex("""\s+""")).map { singularize(it) }.filter { it.isNotBlank() }

            var score = 0.0
            if (prodCompact.length >= 4 && queryCompact.contains(prodCompact)) {
                score += 4.5
            }
            for (qt in queryTokens) {
                if (prodNorm.contains(qt) || prodCompact.contains(qt)) {
                    score += if (prodNorm == qt || prodCompact == qt) 5.0 else 3.0
                } else {
                    for (pt in prodTokens) {
                        if (pt.startsWith(qt) || qt.startsWith(pt)) {
                            score += 2.2
                        } else if (qt.length >= 4 && pt.length >= 4) {
                            val dist = levenshteinDistance(qt, pt)
                            val maxL = max(qt.length, pt.length)
                            val sim = 1.0 - (dist.toDouble() / maxL)
                            if (sim >= 0.72) {
                                score += sim * 2.0
                            }
                        }
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestProduct = prod
            }
        }

        return if (bestProduct != null && bestScore >= 1.8) {
            bestProduct to "Diccionario local"
        } else {
            null
        }
    }

    fun findBestCustomer(normQuery: String, customers: List<Customer>): Customer? {
        if (customers.isEmpty()) return null
        val queryTokens = normQuery.split(Regex("""\s+""")).filter { it.length >= 2 }
        return customers.maxByOrNull { cust ->
            val cNorm = normalize(cust.name)
            val cTokens = cNorm.split(Regex("""\s+""")).filter { it.isNotBlank() }
            var score = 0
            if (Regex("""\b${Regex.escape(cNorm)}\b""").containsMatchIn(normQuery)) score += 10
            for (qt in queryTokens) {
                if (cTokens.any { it == qt || (qt.length >= 3 && it.startsWith(qt)) }) score += 4
            }
            score
        }?.takeIf { cust ->
            val cNorm = normalize(cust.name)
            val cTokens = cNorm.split(Regex("""\s+""")).filter { it.length >= 3 }
            Regex("""\b${Regex.escape(cNorm)}\b""").containsMatchIn(normQuery) ||
                cTokens.any { ct -> queryTokens.any { qt -> qt == ct || (qt.length >= 3 && ct.startsWith(qt)) } }
        }
    }

    private fun isFiadoIntentText(norm: String): Boolean =
        hasVerb(norm, fiadoChargeVerbs) || hasVerb(norm, fiadoPaymentVerbs) || isCreateFiadoRecordIntent(norm)

    private fun isCreateFiadoRecordIntent(norm: String): Boolean {
        val mentionsFiadoContext = norm.contains("fiado") || norm.contains("debe") || norm.contains("debiendo") ||
            norm.contains("abono") || norm.contains("deuda") || norm.contains("credito")
        val hasCreateVerb = listOf("crea", "crear", "anota", "anotar", "registra", "registrar", "nuevo", "agrega", "apunta")
            .any { containsWordOrPrefix(norm, it) }
        return mentionsFiadoContext && (hasCreateVerb || norm.contains("registro"))
    }

    private fun hasExplicitChargeSignal(norm: String): Boolean =
        norm.contains("me debe") || norm.contains("nos debe") || norm.contains("quedo debiendo") ||
            norm.contains("debiendo") || norm.contains("saco fiado") || norm.contains("llevo fiado") ||
            norm.contains("fiale") || norm.contains("anotar deuda")

    fun isFullSettlementPhrase(normInput: String): Boolean {
        val norm = normalize(normInput)
        return listOf(
            "lo que me debia", "lo que debia", "todo lo que debia", "toda su deuda",
            "toda la deuda", "su deuda", "su cuenta", "ya pago", "ya me pago",
            "pago todo", "pago completo", "liquido", "saldar", "saldo todo", "todo",
        ).any { norm.contains(it) }
    }

    private fun parseCustomerFiadoQuery(
        rawText: String,
        norm: String,
        customers: List<Customer>,
    ): AutomaticAction.QueryCustomerFiadoHistory? {
        val isDateOrHistoryQuestion = norm.contains("cuando") && (
            norm.contains("pago") || norm.contains("abono") || norm.contains("fio") ||
                norm.contains("debe") || norm.contains("saldo")
            )
        val isBalanceOrAccountQuestion = (norm.contains("cuanto me debe") || norm.contains("cuanto nos debe") ||
            norm.contains("cuanto debe") || norm.contains("que debe") ||
            norm.contains("saldo de") || norm.contains("cuenta de") ||
            norm.contains("historial de") || norm.contains("movimientos de")) &&
            !hasNumberOrSpokenNumber(norm)

        if (!isDateOrHistoryQuestion && !isBalanceOrAccountQuestion) return null

        val customerMatch = findBestCustomer(norm, customers)
        val extracted = if (customerMatch == null) extractFiadoCustomerName(rawText) else ""
        val customerName = customerMatch?.name ?: extracted
        if (customerName.isBlank()) return null

        return AutomaticAction.QueryCustomerFiadoHistory(
            customerName = customerName,
            matchedCustomer = customerMatch,
            codeSnippet = "cresci.fiados.historial(cliente=\"$customerName\")",
            summaryDetail = "Movimientos y fechas de $customerName",
        )
    }

    private val fiadoNoiseWords = setOf(
        "fiado", "fiados", "fiao", "registro", "cuenta", "deuda", "abono", "pago",
        "todo", "toda", "todos", "todas", "lps", "lempiras", "pesos", "dolares",
        "quetzales", "cordobas", "mas", "otra", "vez", "que", "el", "la", "los",
        "las", "un", "una", "mi", "su", "persona", "cliente", "clientes",
        "puedes", "crear", "crea", "anota", "anotar", "registra", "registrar",
        "hoy", "ayer", "fecha", "cuando", "cuanto",
    )

    fun extractFiadoCustomerName(rawText: String): String {
        val withoutNumbers = rawText
            .replace(Regex("""\b\d+(?:[.,]\d{1,2})?\s*(?:lps\.?|lempiras|pesos|dolares|quetzales|cordobas)?\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""[,;:.!?"]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // 1. Nombre antes del verbo de fiado/pago (ej. "... que Juan Pérez me debe ..." o "María ya pagó ...")
        val subjectMatch = Regex(
            """(?:^.*?\bque\s+)?(?:(?:otra\s+vez|nuevamente)\s+)?([A-Za-zÁÉÍÓÚáéíóúÑñ]+(?:\s+[A-Za-zÁÉÍÓÚáéíóúÑñ]+){0,3}?)\s+(?:me\s+debe|nos\s+debe|debe|me\s+qued[oó]\s+debiendo|qued[oó]\s+debiendo|ya\s+me\s+pag[oó]|ya\s+pag[oó]|me\s+pag[oó]|pag[oó]|me\s+abon[oó]|abon[oó]|liquid[oó]|sac[oó]\s+fiado|llev[oó]\s+fiado)\b""",
            RegexOption.IGNORE_CASE,
        ).find(withoutNumbers)
        val subjectCandidate = cleanCustomerCandidate(subjectMatch?.groupValues?.get(1).orEmpty())
        if (subjectCandidate.isNotBlank()) return subjectCandidate

        // 2. Nombre después de preposición ("a Juan", "de María", "para Carlos", "cuenta de Pedro")
        val prepRegex = Regex(
            """\b(?:cuenta\s+de|cliente|a|de|para)\s+([A-Za-zÁÉÍÓÚáéíóúÑñ]+(?:\s+[A-Za-zÁÉÍÓÚáéíóúÑñ]+){0,2})""",
            RegexOption.IGNORE_CASE,
        )
        for (m in prepRegex.findAll(withoutNumbers)) {
            val cleaned = cleanCustomerCandidate(m.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned
        }

        return ""
    }

    private fun cleanCustomerCandidate(candidate: String): String {
        val cutTail = candidate
            .replace(Regex("""\b(?:por|en|con|que|mas|más)\b.*""", RegexOption.IGNORE_CASE), "")
            .trim()
        val tokens = cutTail.split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .dropWhile { normalize(it) in fiadoNoiseWords }
            .dropLastWhile { normalize(it) in fiadoNoiseWords }
        if (tokens.isEmpty()) return ""
        val valid = tokens.filter { normalize(it) !in fiadoNoiseWords }
        if (valid.isEmpty()) return ""
        return valid.take(3).joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    private fun extractFiadoNote(
        rawText: String,
        isPayment: Boolean,
        isFullSettlement: Boolean,
    ): String {
        val afterAmountConcept = Regex(
            """\b\d+(?:[.,]\d{1,2})?\s*(?:lps\.?|lempiras|pesos|dolares|quetzales|cordobas)?\s*(?:de|por|en)\s+(.+)$""",
            RegexOption.IGNORE_CASE,
        ).find(rawText.trim())?.groupValues?.get(1)
            ?.replace(Regex("""\b(?:en\s+su\s+misma\s+cuenta|en\s+su\s+cuenta|en\s+fiados|otra\s+vez|mas|más)\b""", RegexOption.IGNORE_CASE), "")
            ?.trim()
            ?.takeIf { it.length >= 3 && normalize(it) !in setOf("lo que debia", "lo que me debia", "deuda", "fiado") }

        return when {
            afterAmountConcept != null -> "${afterAmountConcept.replaceFirstChar { it.uppercase() }} (Cresci Automatic)"
            isFullSettlement -> "Liquidación total de deuda (Cresci Automatic)"
            isPayment -> "Abono vía Cresci Automatic"
            else -> "Fiado vía Cresci Automatic"
        }
    }

    private val spokenNumbers = mapOf(
        "un" to "1", "uno" to "1", "una" to "1", "dos" to "2", "tres" to "3",
        "cuatro" to "4", "cinco" to "5", "seis" to "6", "siete" to "7", "ocho" to "8",
        "nueve" to "9", "diez" to "10", "once" to "11", "doce" to "12",
        "trece" to "13", "catorce" to "14", "quince" to "15",
        "dieciseis" to "16", "diecisiete" to "17", "dieciocho" to "18", "diecinueve" to "19",
        "veinte" to "20", "veintiuno" to "21", "veintiuna" to "21", "veintidos" to "22",
        "veintitres" to "23", "veinticuatro" to "24", "veinticinco" to "25",
        "veintiseis" to "26", "veintisiete" to "27", "veintiocho" to "28", "veintinueve" to "29",
        "treinta" to "30", "cuarenta" to "40", "cincuenta" to "50",
        "sesenta" to "60", "setenta" to "70", "ochenta" to "80", "noventa" to "90",
        "cien" to "100", "ciento" to "100", "doscientos" to "200", "trescientos" to "300",
        "cuatrocientos" to "400", "quinientos" to "500", "seiscientos" to "600",
        "setecientos" to "700", "ochocientos" to "800", "novecientos" to "900", "mil" to "1000",
    )

    fun stripPolitePrefixes(norm: String): String =
        norm.replace(
            Regex("""^(?:(?:hola|hey|oye|cresci|disculpa|por favor|porfa|buenos dias|buenas tardes|buenas noches)\s*[,;:.]*\s*)+"""),
            "",
        ).trim()

    private fun isQuestionOrReadCue(norm: String): Boolean {
        val questionTokens = listOf(
            "cuanto", "cuantos", "cuanta", "cuantas", "cual", "cuales", "quien", "quienes",
            "cuando", "como va", "como esta", "como estan", "dime", "decime", "me puedes decir",
            "puedes decirme", "quiero saber", "necesito saber", "muestrame", "ensenane",
            "revisa", "consulta", "ver ", "lista", "resumen", "reporte", "estadistica",
            "informe", "balance", "total de", "totales", "en total", "por todo",
        )
        return questionTokens.any { norm.contains(it) } ||
            Regex("""^(?:que|hay|tengo|llevo)\b""").containsMatchIn(norm)
    }

    private val spanishMonths = mapOf(
        "enero" to 1, "ene" to 1,
        "febrero" to 2, "feb" to 2,
        "marzo" to 3, "mar" to 3,
        "abril" to 4, "abr" to 4,
        "mayo" to 5, "may" to 5,
        "junio" to 6, "jun" to 6,
        "julio" to 7, "jul" to 7,
        "agosto" to 8, "ago" to 8,
        "septiembre" to 9, "setiembre" to 9, "sep" to 9, "sept" to 9,
        "octubre" to 10, "oct" to 10,
        "noviembre" to 11, "nov" to 11,
        "diciembre" to 12, "dic" to 12,
    )

    fun extractQueryDate(
        rawOrNorm: String,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    ): LocalDate? {
        val norm = normalize(rawOrNorm)

        // 1. Formato numérico dd/MM/yy, dd/MM/yyyy, dd-MM-yy, dd-MM-yyyy
        val numericMatch = Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](\d{2,4})\b""").find(norm)
        if (numericMatch != null) {
            val day = numericMatch.groupValues[1].toIntOrNull()
            val month = numericMatch.groupValues[2].toIntOrNull()
            val rawYear = numericMatch.groupValues[3].toIntOrNull()
            if (day != null && month != null && rawYear != null) {
                val year = if (rawYear < 100) 2000 + rawYear else rawYear
                return runCatching { LocalDate(year, month, day) }.getOrNull()
            }
        }

        // 2. Formato hablado "29 de noviembre" o "29 de noviembre de 2026"
        val spokenMatch = Regex("""\b(\d{1,2})\s+de\s+([a-z]+)(?:\s+(?:de|del)\s+(\d{2,4}))?\b""").find(norm)
        if (spokenMatch != null) {
            val day = spokenMatch.groupValues[1].toIntOrNull()
            val month = spanishMonths[spokenMatch.groupValues[2]]
            val rawYear = spokenMatch.groupValues[3].toIntOrNull()
            if (day != null && month != null) {
                val year = when {
                    rawYear == null -> today.year
                    rawYear < 100 -> 2000 + rawYear
                    else -> rawYear
                }
                return runCatching { LocalDate(year, month, day) }.getOrNull()
            }
        }

        // 3. Fechas relativas
        return when {
            Regex("""\b(?:antier|anteayer)\b""").containsMatchIn(norm) -> today.minus(2, DateTimeUnit.DAY)
            Regex("""\bayer\b""").containsMatchIn(norm) -> today.minus(1, DateTimeUnit.DAY)
            Regex("""\b(?:hoy|el dia de hoy)\b""").containsMatchIn(norm) -> today
            else -> null
        }
    }

    private fun parseAnalyticalOrConversationalQuery(
        rawText: String,
        norm: String,
        products: List<InventoryProduct>,
        customers: List<Customer>,
        customRules: List<DictionaryCustomRule>,
    ): AutomaticAction? {
        val cleanNorm = stripPolitePrefixes(norm)

        // 2.0 Automatización de interfaz: abrir módulos / pantallas por voz
        parseNavigationCommand(cleanNorm)?.let { return it }

        // 2.1 Historial o saldo de fiado de un cliente puntual
        parseCustomerFiadoQuery(rawText, norm, customers)?.let { return it }

        // 2.2 Ayuda / Qué puedes hacer
        if (cleanNorm in setOf("ayuda", "help", "comandos", "diccionario", "codigo", "?") ||
            cleanNorm.contains("que puedes hacer") || cleanNorm.contains("que sabes hacer") ||
            cleanNorm.contains("como funciona") || cleanNorm.contains("para que sirves") ||
            cleanNorm.contains("en que me ayudas")
        ) {
            return AutomaticAction.DictionaryHelp()
        }

        // 2.3 Saludos y cortesía natural
        val isGreeting = cleanNorm.isBlank() ||
            norm in setOf("hola", "buenos dias", "buenas tardes", "buenas noches", "hey", "que tal", "como estas", "saludos", "buenas", "hola cresci") ||
            Regex("""^(?:hola|buenos dias|buenas tardes|buenas noches|que tal|como estas)\s*(?:cresci|asistente|amigo)?$""").matches(norm)
        if (isGreeting) {
            return AutomaticAction.ConversationalReply(
                replyText = "¡Hola! Qué gusto saludarte. Puedo decirte cuántos productos vendiste hoy o en total, revisar stock bajo, consultar fiados o registrar ventas y gastos al instante.",
                spokenText = "¡Hola! Qué gusto saludarte. Pregúntame cuántos productos has vendido hoy, qué productos tienen stock bajo, o dime qué venta deseas registrar.",
                quickSuggestions = listOf(
                    "¿Cuántos productos vendí hoy?",
                    "Total productos vendidos",
                    "Stock bajo",
                    "Resumen de caja",
                ),
            )
        }

        if (cleanNorm in setOf("gracias", "muchas gracias", "mil gracias", "te agradezco", "excelente", "perfecto", "genial", "super")) {
            return AutomaticAction.ConversationalReply(
                replyText = "¡Con mucho gusto! Aquí sigo atento para ayudarte con tus ventas, inventario, caja o fiados.",
                spokenText = "¡Con mucho gusto! Aquí sigo atento para ayudarte cuando lo necesites.",
                quickSuggestions = listOf(
                    "Auditoría 360°",
                    "¿Cuántos productos vendí hoy?",
                    "¿Quién me debe?",
                ),
                expectsFollowUp = false,
            )
        }

        // 2.4 Auditoría / Pronóstico / Recomendación estratégica
        if (cleanNorm.contains("auditoria") || cleanNorm.contains("prediccion") || cleanNorm.contains("pronostico") ||
            cleanNorm.contains("abastecimiento") || cleanNorm.contains("analiza") || cleanNorm.contains("recomienda") ||
            cleanNorm.contains("diagnostico") || cleanNorm.contains("como va mi negocio") || cleanNorm.contains("salud del negocio")
        ) {
            return AutomaticAction.QueryForecastAndAudit()
        }

        val isCreateProd = isCreateProductIntent(cleanNorm)
        val isStockWrite = hasVerb(cleanNorm, stockEntryVerbs) || hasVerb(cleanNorm, stockWasteVerbs)

        // 2.5 Stock bajo / Agotado / Qué falta surtir
        val mentionsLowCue = listOf(
            "bajo", "baja", "poco", "poca", "falta", "faltan", "faltante",
            "agot", "acaba", "critic", "minim", "surtir", "reabastec", "comprar", "sin stock", "cero",
        ).any { cleanNorm.contains(it) }
        val mentionsStockDomain = cleanNorm.contains("stock") || cleanNorm.contains("inventario") ||
            cleanNorm.contains("existencia") || cleanNorm.contains("producto")
        if (!isCreateProd && !isStockWrite && (
                (mentionsStockDomain && mentionsLowCue) ||
                    cleanNorm.contains("que falta") ||
                    cleanNorm.contains("que se esta acabando") ||
                    cleanNorm.contains("necesito surtir") ||
                    cleanNorm.contains("sin stock")
                )
        ) {
            return AutomaticAction.QueryLowStock()
        }

        // 2.6 Preguntas de ventas y productos vendidos (hoy, por fecha específica ej. 29/11/26, en total o por producto)
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val parsedDate = extractQueryDate(cleanNorm, today)
        val hasQuestionCue = isQuestionOrReadCue(cleanNorm) || isQuestionOrReadCue(norm)
        val mentionsSoldParticiple = listOf(
            "vendido", "vendida", "vendimos", "vendieron", "he vendido", "llevo vendido",
            "se ha vendido", "se han vendido", "productos vend", "mas vend", "mejor vend",
            "menos vend", "top venta", "total de ventas", "ventas totales", "ventas de ",
            "ventas del ", "ventas hoy", "ventas de hoy", "ventas del dia", "cuantas ventas",
            "cuanto vend", "que vend",
        ).any { cleanNorm.contains(it) }
        val asksAboutSalesVerb = (hasQuestionCue || parsedDate != null) &&
            (cleanNorm.contains("vendi") || cleanNorm.contains("vendio") || cleanNorm.contains("venta"))
        if ((mentionsSoldParticiple || asksAboutSalesVerb) && !isFiadoIntentText(cleanNorm)) {
            // Evitar robar un comando imperativo directo como "Vendi 3 cocas" cuando no hay palabras de pregunta ni fecha
            val isPlainSaleOrder = !hasQuestionCue && parsedDate == null && !mentionsSoldParticiple &&
                hasNumberOrSpokenNumber(cleanNorm) && findBestProduct(cleanNorm, products, customRules) != null
            if (!isPlainSaleOrder) {
                val asksProductDetails = listOf(
                    "que vend", "que product", "cuales product", "cuantos product",
                    "productos vend", "lista", "detalle", "articulos vend", "vendieron",
                ).any { cleanNorm.contains(it) }

                when {
                    cleanNorm.contains("mas vend") || cleanNorm.contains("mejor vend") ||
                        cleanNorm.contains("top") || cleanNorm.contains("estrella") || cleanNorm.contains("popular") ->
                        return AutomaticAction.QuerySalesStats(scope = SalesQueryScope.TOP_PRODUCTS)

                    parsedDate != null -> {
                        val scope = if (parsedDate == today) SalesQueryScope.TODAY else SalesQueryScope.BY_DATE
                        return AutomaticAction.QuerySalesStats(
                            scope = scope,
                            targetDate = parsedDate,
                            showProductDetails = asksProductDetails,
                        )
                    }

                    cleanNorm.contains("por todo") || cleanNorm.contains("en total") ||
                        cleanNorm.contains("todo el tiempo") || cleanNorm.contains("siempre") ||
                        cleanNorm.contains("historico") || cleanNorm.contains("acumulado") ||
                        ((cleanNorm.contains("total") || cleanNorm.contains("totales")) && !cleanNorm.contains("hoy")) ->
                        return AutomaticAction.QuerySalesStats(
                            scope = SalesQueryScope.ALL_TIME,
                            showProductDetails = asksProductDetails,
                        )

                    else -> {
                        val mentionsGenericProducts = cleanNorm.contains("producto") || cleanNorm.contains("todo") || cleanNorm.contains("totales")
                        val prodMatch = if (!mentionsGenericProducts) findBestProduct(cleanNorm, products, customRules) else null
                        if (prodMatch != null) {
                            return AutomaticAction.QuerySalesStats(
                                scope = SalesQueryScope.BY_PRODUCT,
                                productQuery = prodMatch.first.name,
                                matchedProduct = prodMatch.first,
                                showProductDetails = true,
                            )
                        }
                        return AutomaticAction.QuerySalesStats(
                            scope = SalesQueryScope.TODAY,
                            targetDate = today,
                            showProductDetails = asksProductDetails,
                        )
                    }
                }
            }
        }

        // 2.7 Fiados generales (lista de deudores / cuánto me deben)
        if (cleanNorm.contains("quien me debe") || cleanNorm.contains("quienes me deben") ||
            cleanNorm.contains("quien nos debe") || cleanNorm.contains("cuentas por cobrar") ||
            cleanNorm.contains("cuanto me deben") || cleanNorm.contains("cuanto nos deben") ||
            cleanNorm.contains("total de fiados") || cleanNorm.contains("deudores") ||
            cleanNorm in setOf("fiado", "fiados", "ver fiados", "lista de fiados", "consultar fiados", "fiados pendientes")
        ) {
            return AutomaticAction.QueryReceivables()
        }

        // 2.8 Proveedores
        if (cleanNorm.contains("proveedor") || cleanNorm.contains("pedidos pendientes")) {
            return AutomaticAction.QuerySuppliers()
        }

        // 2.9 Gastos, ingresos o ganancias consultadas como pregunta
        if (hasQuestionCue && !isFiadoIntentText(cleanNorm) && (
                cleanNorm.contains("gast") || cleanNorm.contains("egres") ||
                    cleanNorm.contains("gananc") || cleanNorm.contains("gane") ||
                    cleanNorm.contains("ganado") || cleanNorm.contains("utilidad") ||
                    cleanNorm.contains("margen") || cleanNorm.contains("ingres")
                )
        ) {
            val todayOnly = cleanNorm.contains("hoy") || cleanNorm.contains("dia")
            return AutomaticAction.QueryExpensesAndProfit(todayOnly = todayOnly)
        }

        // 2.10 Inventario general o consulta de stock/precio/existencias disponibles de un producto puntual
        if (!isCreateProd && !isStockWrite && !hasVerb(cleanNorm, saleVerbs) && !isFiadoIntentText(cleanNorm)) {
            val asksInventoryOrPrice = hasQuestionCue || cleanNorm.startsWith("precio ") || cleanNorm.startsWith("stock ") ||
                cleanNorm.contains("cuanto cuesta") || cleanNorm.contains("cuanto vale") || cleanNorm.contains("a como") ||
                cleanNorm.contains("quedan") || cleanNorm.contains("queda") || cleanNorm.contains("restan") || cleanNorm.contains("sobran")
            val mentionsInvDomain = cleanNorm.contains("inventario") || cleanNorm.contains("stock") ||
                cleanNorm.contains("existencia") || cleanNorm.contains("productos") ||
                cleanNorm.contains("mercancia") || cleanNorm.contains("catalogo") ||
                cleanNorm.contains("quedan") || cleanNorm.contains("queda") ||
                cleanNorm.contains("restan") || cleanNorm.contains("sobran") ||
                cleanNorm.contains("disponible") || cleanNorm.contains("hay") || cleanNorm.contains("tengo")
            if (asksInventoryOrPrice) {
                val mentionsGenericCatalog = (cleanNorm.contains("productos") || cleanNorm.contains("catalogo")) &&
                    !cleanNorm.contains("precio") && !cleanNorm.contains("cuesta") && !cleanNorm.contains("vale")
                val prodMatch = if (!mentionsGenericCatalog) findBestProduct(cleanNorm, products, customRules) else null
                if (prodMatch != null) {
                    return AutomaticAction.QueryInventorySummary(
                        productQuery = prodMatch.first.name,
                        matchedProduct = prodMatch.first,
                    )
                }
                if (mentionsInvDomain) {
                    return AutomaticAction.QueryInventorySummary()
                }
            }
        }

        // 2.11 Resumen de caja / saldo disponible
        if ((cleanNorm.contains("caja") || cleanNorm.contains("balance") || cleanNorm.contains("resumen") ||
                cleanNorm.contains("como va") || cleanNorm.contains("cuanto tengo") || cleanNorm.contains("dinero tengo") ||
                cleanNorm.contains("efectivo") || cleanNorm.contains("movimientos de hoy")) &&
            !hasVerb(cleanNorm, expenseVerbs) && !hasVerb(cleanNorm, incomeVerbs) &&
            !isFiadoIntentText(cleanNorm)
        ) {
            return AutomaticAction.QueryCashSummary()
        }

        return null
    }

    private fun parseNavigationCommand(cleanNorm: String): AutomaticAction.NavigateToScreen? {
        val hasNavVerb = Regex(
            """\b(?:abre|abrir|abreme|ve a|ir a|llevame|entra a|entrar a|cambia a|navega a|pasa a|mostrar pantalla|muestrame la pantalla)\b"""
        ).containsMatchIn(cleanNorm)
        if (!hasNavVerb) return null

        val dest = when {
            cleanNorm.contains("notificacion") || cleanNorm.contains("alertas") -> AgentScreenDestination.NOTIFICACIONES
            cleanNorm.contains("fiado") || cleanNorm.contains("recordatorio") -> AgentScreenDestination.FIADOS
            cleanNorm.contains("factur") -> AgentScreenDestination.FACTURACION
            cleanNorm.contains("reporte") || cleanNorm.contains("estadistica") -> AgentScreenDestination.REPORTES
            cleanNorm.contains("proveedor") -> AgentScreenDestination.PROVEEDORES
            cleanNorm.contains("ingreso inventario") || cleanNorm.contains("nuevo producto") -> AgentScreenDestination.INGRESO_INVENTARIO
            cleanNorm.contains("venta rapida") || cleanNorm.contains("punto de venta") -> AgentScreenDestination.VENTA_RAPIDA
            cleanNorm.contains("inventario") || cleanNorm.contains("catalogo") -> AgentScreenDestination.INVENTARIO
            cleanNorm.contains("meta") -> AgentScreenDestination.METAS
            cleanNorm.contains("servicio") -> AgentScreenDestination.SERVICIOS
            cleanNorm.contains("perfil") || cleanNorm.contains("cuenta") || cleanNorm.contains("suscripcion") -> AgentScreenDestination.PERFIL
            cleanNorm.contains("caja") -> AgentScreenDestination.CAJA
            else -> null
        } ?: return null

        return AutomaticAction.NavigateToScreen(destination = dest)
    }

    private fun buildSmartUnrecognized(rawText: String, norm: String): AutomaticAction.Unrecognized {
        val clean = stripPolitePrefixes(norm)
        return when {
            clean.contains("vend") || clean.contains("venta") -> AutomaticAction.Unrecognized(
                rawInput = rawText,
                suggestedHint = "No logré ubicar el producto o período exacto. ¿Quieres saber tus ventas de hoy, el total histórico o registrar una venta?",
                quickSuggestions = listOf(
                    "¿Cuántos productos vendí hoy?",
                    "Total productos vendidos",
                    "Producto más vendido",
                    "Agrega 2 cocas al carrito",
                ),
            )
            clean.contains("stock") || clean.contains("inventario") || clean.contains("product") -> AutomaticAction.Unrecognized(
                rawInput = rawText,
                suggestedHint = "No identifiqué ese producto en tu inventario. Puedo mostrarte el stock bajo, el resumen total o ayudarte a crear un producto nuevo.",
                quickSuggestions = listOf(
                    "Stock bajo",
                    "¿Cuántos productos tengo?",
                    "Quiero crear un producto",
                    "Meter 10 cocas al inventario",
                ),
            )
            clean.contains("fiad") || clean.contains("debe") || clean.contains("abon") || clean.contains("cobr") -> AutomaticAction.Unrecognized(
                rawInput = rawText,
                suggestedHint = "Para Fiados dime el nombre del cliente y el monto, o pregúntame quién tiene saldos pendientes.",
                quickSuggestions = listOf(
                    "¿Quién me debe?",
                    "Crear un registro en fiados",
                    "Anota en fiados que Juan me debe 200",
                ),
            )
            clean.contains("caja") || clean.contains("gast") || clean.contains("dinero") || clean.contains("gan") -> AutomaticAction.Unrecognized(
                rawInput = rawText,
                suggestedHint = "Puedo mostrarte el resumen de caja, cuánto gastaste hoy o registrar un ingreso o gasto nuevo.",
                quickSuggestions = listOf(
                    "Resumen de caja",
                    "¿Cuánto gasté hoy?",
                    "Gaste 150 en luz",
                    "Auditoría 360°",
                ),
            )
            else -> AutomaticAction.Unrecognized(
                rawInput = rawText,
                suggestedHint = "No capté por completo esa orden, pero puedo consultarte ventas de hoy o totales, revisar tu stock bajo, ver fiados o registrar movimientos.",
                quickSuggestions = listOf(
                    "¿Cuántos productos vendí hoy?",
                    "Total productos vendidos",
                    "Stock bajo",
                    "Resumen de caja",
                ),
            )
        }
    }

    fun extractSinglePriceMinor(rawText: String): Long? {
        val norm = normalize(rawText)
        val withDigits = replaceSpokenNumbers(norm)
        val decimal = Regex("""\b(\d+(?:[.,]\d{1,2})?)\b""").find(withDigits)
            ?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
        return decimal?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() }
    }

    fun extractSingleQuantity(rawText: String): Int? {
        val norm = normalize(rawText)
        if (!hasNumberOrSpokenNumber(norm)) return null
        return extractQuantity(norm)
    }

    fun isAffirmative(rawText: String): Boolean {
        val clean = normalize(rawText).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        return clean in setOf(
            "si", "sii", "ok", "okay", "vale", "dale", "claro", "por supuesto",
            "confirma", "confirmar", "aceptar", "ejecutar", "guarda", "guardalo", "hazlo", "listo",
            "cobra", "cobrar", "cobrala", "cobralo", "cobrame", "cobra la venta", "cobrar la venta",
            "registra", "registralo", "registrala", "aplica", "aplicalo", "adelante", "procede",
        ) || clean.startsWith("si ") || clean.startsWith("dale ") || clean.startsWith("confirm") || clean.startsWith("cobra")
    }

    fun isCartCheckoutCommand(rawText: String): Boolean {
        val clean = stripPolitePrefixes(normalize(rawText))
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean in setOf("cobrar", "cobra", "cobro", "cobrame", "cobrala", "cobralo", "finalizar", "terminar", "listo", "confirmar", "facturar")) {
            return true
        }
        return cartCheckoutVerbs.any { clean.contains(it) } ||
            ((clean.contains("cobra") || clean.contains("cobro") || clean.contains("cierra") || clean.contains("finaliza") || clean.contains("termina")) &&
                (clean.contains("venta") || clean.contains("carrito") || clean.contains("todo")))
    }

    fun isNegativeOrDone(rawText: String): Boolean {
        val clean = normalize(rawText).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        return clean in setOf(
            "no", "nop", "nope", "nada", "nada mas", "eso es todo", "es todo",
            "ya estuvo", "terminamos", "gracias", "no gracias",
        ) || clean.startsWith("no ") || clean.contains("eso es todo")
    }

    fun isCancelCommand(rawText: String): Boolean {
        val clean = normalize(rawText).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        return clean in setOf("cancelar", "cancela", "olvida", "olvidalo", "salir", "abortar", "detener") ||
            clean.contains("cancelar") || clean.contains("no quiero")
    }

    private fun isCreateProductIntent(norm: String): Boolean {
        return Regex(
            """\b(?:crear|crea|nuevo|nueva|registrar|registra|agregar|agrega|anadir|anade|dar de alta|alta|meter)\s+(?:un\s+)?(?:nuevo\s+|nueva\s+)?(?:producto|articulo)\b"""
        ).containsMatchIn(norm) ||
            norm.startsWith("nuevo producto") ||
            norm.startsWith("crear producto") ||
            (norm.contains("llamado ") && (norm.contains("precio") || norm.contains("cuesta") || norm.contains("stock")))
    }

    private fun parseCreateProductOrDraft(
        rawText: String,
        norm: String,
        currencySymbol: String,
    ): AutomaticAction {
        val withDigits = replaceSpokenNumbers(norm)

        // Costo opcional
        val costMatch = Regex("""\b(?:costo|cuesta comprar|me sale en)\s*(?:de|a)?\s*(?:l\.?|lempiras|pesos)?\s*(\d+(?:[.,]\d{1,2})?)""")
            .find(withDigits)
        val costMinor = costMatch?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
            ?.let { (it * 100.0).roundToLong() } ?: 0L

        // Precio de venta explícito
        val priceRegexes = listOf(
            Regex("""\b(?:precio(?:\s+de\s+venta)?|cuesta|vale|valor(?:\s+de)?|a)\s*(?:de)?\s*(?:l\.?|lempiras|pesos)?\s*(\d+(?:[.,]\d{1,2})?)"""),
            Regex("""\b(\d+(?:[.,]\d{1,2})?)\s*(?:lempiras|lps|pesos|dolares)\b"""),
        )
        val priceDouble = priceRegexes.firstNotNullOfOrNull { it.find(withDigits)?.groupValues?.get(1) }
            ?.replace(",", ".")?.toDoubleOrNull()

        // Stock inicial explícito
        val stockRegexes = listOf(
            Regex("""\b(?:stock(?:\s+inicial)?|cantidad|existencias?|con|meto|meter|tengo)\s*(?:de)?\s*(\d+)\b"""),
            Regex("""\b(\d+)\s*(?:unidades|unidad|pzas|piezas|botellas|cajas|paquetes|litros|kilos|libras|bolsas)\b"""),
        )
        val stockInt = stockRegexes.firstNotNullOfOrNull { it.find(withDigits)?.groupValues?.get(1)?.toIntOrNull() }

        // Extraer categoría explícita si la mencionó
        val categoryExplicit = Regex(
            """\bcategoria\s+([a-z]+(?:\s+[a-z]+)?)(?=\s+(?:precio|stock|cantidad|con|a|unidad|costo|$))"""
        ).find(norm)?.groupValues?.get(1)?.trim()

        val unit = inferUnit(norm)

        // Extraer nombre del producto
        val cleanedName = extractNewProductName(rawText)
        val category = categoryExplicit
            ?.split(" ")?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            ?: inferCategory(normalize(cleanedName))

        val priceMinor = priceDouble?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() }

        return if (cleanedName.isNotBlank() && priceMinor != null && stockInt != null) {
            val priceStr = "$currencySymbol${"%.2f".format(priceMinor / 100.0)}"
            AutomaticAction.CreateProduct(
                name = cleanedName,
                unitPriceMinor = priceMinor,
                stock = stockInt,
                unit = unit,
                category = category,
                costPriceMinor = costMinor,
                codeSnippet = "cresci.inventario.crear(nombre=\"$cleanedName\", precio=$priceStr, stock=$stockInt)",
                summaryTitle = "Crear Producto en Inventario",
                summaryDetail = "$cleanedName • $priceStr • $stockInt $unit ($category)",
            )
        } else {
            AutomaticAction.CreateProductDraft(
                name = cleanedName.ifBlank { null },
                unitPriceMinor = priceMinor,
                stock = stockInt,
                unit = unit,
                category = category,
                costPriceMinor = costMinor,
                codeSnippet = "cresci.inventario.crearDraft(nombre=\"${cleanedName.ifBlank { "?" }}\")",
                summaryTitle = "Nuevo Producto (Asistente Guiado)",
                summaryDetail = buildString {
                    append(cleanedName.ifBlank { "Nombre pendiente" })
                    priceMinor?.let { append(" • $currencySymbol${"%.2f".format(it / 100.0)}") }
                    stockInt?.let { append(" • $it $unit") }
                },
            )
        }
    }

    private fun parseCreateProductFromCodeArgs(
        argsRaw: String,
        normArgs: String,
        currencySymbol: String,
    ): AutomaticAction {
        if (normArgs.isBlank()) {
            return AutomaticAction.CreateProductDraft()
        }
        val tokens = argsRaw.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        val numbers = tokens.mapNotNull { it.replace(",", ".").toDoubleOrNull() }
        val textParts = tokens.filter { it.replace(",", ".").toDoubleOrNull() == null }
        val name = textParts.joinToString(" ").trim()
            .split(" ").filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        val priceDouble = numbers.getOrNull(0)
        val stockInt = numbers.getOrNull(1)?.toInt()

        return if (name.isNotBlank() && priceDouble != null && priceDouble > 0.0 && stockInt != null) {
            val priceMinor = (priceDouble * 100.0).roundToLong()
            val priceStr = "$currencySymbol${"%.2f".format(priceDouble)}"
            val category = inferCategory(normalize(name))
            val unit = inferUnit(normArgs)
            AutomaticAction.CreateProduct(
                name = name,
                unitPriceMinor = priceMinor,
                stock = stockInt,
                unit = unit,
                category = category,
                codeSnippet = "cresci.inventario.crear(nombre=\"$name\", precio=$priceStr, stock=$stockInt)",
                summaryTitle = "Crear Producto (Código)",
                summaryDetail = "$name • $priceStr • $stockInt $unit",
            )
        } else {
            AutomaticAction.CreateProductDraft(
                name = name.ifBlank { null },
                unitPriceMinor = priceDouble?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() },
                stock = stockInt,
                unit = inferUnit(normArgs),
                category = inferCategory(normalize(name)),
            )
        }
    }

    private fun extractNewProductName(rawText: String): String {
        val afterCalled = Regex(
            """\b(?:llamad[oa]|se llama|nombre)\s+(.+)""",
            RegexOption.IGNORE_CASE,
        ).find(rawText)?.groupValues?.get(1)

        var candidate = afterCalled ?: rawText
            .replace(
                Regex(
                    """^.*?\b(?:crear|crea|nuevo|nueva|registrar|registra|agregar|agrega|anadir|anade|dar de alta|meter)\s+(?:un\s+)?(?:nuevo\s+|nueva\s+)?(?:producto|articulo)\b""",
                    RegexOption.IGNORE_CASE,
                ),
                "",
            )

        // Cortar en cláusulas de precio, stock, costo, categoría o unidad
        candidate = candidate.replace(
            Regex(
                """\b(?:precio(?:\s+de\s+venta)?|cuesta|vale|valor|costo|stock|cantidad|existencias|categoria|unidad|con\s+\d+|a\s+\d+|\d+\s*(?:lempiras|lps|pesos|unidades|pzas|piezas|botellas|cajas|paquetes|litros|kilos|libras))\b.*""",
                RegexOption.IGNORE_CASE,
            ),
            "",
        )
        // Limpiar prefijos residuales y signos
        candidate = candidate
            .replace(Regex("""[,;:.!?"]+"""), " ")
            .replace(Regex("""^\s*(?:que|es|un|una|el|la|de|a)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        return candidate
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    private fun extractCandidateProductNameFromStock(rawText: String): String {
        var cleaned = rawText
            .replace(Regex("""\b\d+(?:[.,]\d{1,2})?\b"""), " ")
        (stockEntryVerbs + setOf("al inventario", "en inventario", "inventario", "stock")).forEach { phrase ->
            cleaned = cleaned.replace(Regex("""\b${Regex.escape(phrase)}\b""", RegexOption.IGNORE_CASE), " ")
        }
        cleaned = cleaned
            .replace(Regex("""\b(?:al|en|el|la|los|las|de|del|un|una|unos|unas|unidades|unidad|pzas|piezas|botellas|cajas|paquetes|litros|kilos|libras)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    private fun cleanProductSearchQuery(norm: String, extraWords: Set<String>): String {
        return norm
            .replace(Regex("""\b\d+\b"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() && it !in extraWords && it !in stopWords }
            .joinToString(" ")
            .trim()
    }

    private fun inferUnit(norm: String): String = when {
        norm.contains("kilo") || norm.contains("kg") -> "Kilogramo"
        norm.contains("litro") -> "Litro"
        norm.contains("caja") -> "Caja"
        norm.contains("paquete") -> "Paquete"
        else -> "Unidad"
    }

    private fun inferCategory(normName: String): String = when {
        listOf("agua", "coca", "soda", "jugo", "refresco", "cafe", "te", "bebida", "fresco", "cerveza").any { normName.contains(it) } -> "Bebidas"
        listOf("leche", "queso", "crema", "mantequilla", "yogur").any { normName.contains(it) } -> "Lácteos"
        listOf("jabon", "shampoo", "pasta", "papel", "desodorante", "cloro").any { normName.contains(it) } -> "Cuidado Personal"
        listOf("arroz", "frijol", "azucar", "sal", "aceite", "pan", "huevo", "galleta", "harina").any { normName.contains(it) } -> "Abarrotes"
        else -> "General"
    }

    private fun replaceSpokenNumbers(norm: String): String {
        return norm.split(Regex("""\s+""")).joinToString(" ") { tok ->
            if (tok in setOf("un", "una")) tok else (spokenNumbers[tok] ?: tok)
        }
    }

    private fun hasNumberOrSpokenNumber(norm: String): Boolean {
        return hasNumber(norm) || norm.split(Regex("""\s+""")).any { it in spokenNumbers.keys }
    }

    private fun extractQuantity(norm: String): Int? {
        val withDigits = replaceSpokenNumbers(norm)
        // Evita tomar el precio después de "a" / "por" como cantidad si hay otro número antes
        val strippedPrice = withDigits.replace(Regex("""\b(?:a|por|en)\s+\d+(?:[.,]\d+)?"""), "")
        val m = Regex("""\b(\d+)\b""").find(strippedPrice) ?: Regex("""\b(\d+)\b""").find(withDigits)
        return m?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1)
    }

    private fun extractFirstDecimal(norm: String): Double? {
        val m = Regex("""\b(\d+(?:[.,]\d{1,2})?)\b""").find(norm)
        return m?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
    }

    private fun extractExplicitPrice(norm: String): Double? {
        val m = Regex("""\b(?:a|por)\s+(\d+(?:[.,]\d{1,2})?)""").find(norm)
        return m?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
    }

    private fun cleanConceptText(raw: String, verbsToStrip: Set<String>): String {
        var cleaned = raw.trim()
        cleaned = cleaned.replace(Regex("""\b\d+(?:[.,]\d{1,2})?\b"""), " ")
        verbsToStrip.forEach { verb ->
            cleaned = cleaned.replace(Regex("""\b$verb\b""", RegexOption.IGNORE_CASE), " ")
        }
        cleaned = cleaned.replace(Regex("""\b(en|de|por|para|lempiras|pesos|dolares)\b""", RegexOption.IGNORE_CASE), " ")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        return cleaned.ifBlank { "Movimiento vía Cresci Automatic" }.replaceFirstChar { it.uppercase() }
    }

    private fun hasVerb(norm: String, verbs: Set<String>): Boolean =
        verbs.any { v -> containsWordOrPrefix(norm, v) }

    private fun hasNumber(norm: String): Boolean = Regex("""\d""").containsMatchIn(norm)

    private fun containsWordOrPrefix(text: String, keyword: String): Boolean {
        val kw = keyword.trim()
        if (kw.isBlank()) return false
        if (kw.contains(' ')) {
            return Regex("""\b${Regex.escape(kw)}\b""").containsMatchIn(text)
        }
        val tokens = text.split(Regex("""\s+"""))
        val singularKw = singularize(kw)
        return tokens.any { tok ->
            tok == kw || singularize(tok) == singularKw
        }
    }

    private fun singularize(token: String): String {
        return when {
            token.length > 4 && token.endsWith("ces") -> token.dropLast(3) + "z"
            token.length > 4 && token.endsWith("es") && token[token.length - 3] in setOf('n', 'r', 'l', 'd', 'j', 'y', 's') ->
                token.dropLast(2)
            token.length > 3 && token.endsWith("s") -> token.dropLast(1)
            else -> token
        }
    }

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase().trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9.,/()_\\-+\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }
}
