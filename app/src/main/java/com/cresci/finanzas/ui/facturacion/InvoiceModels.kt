package com.cresci.finanzas.ui.facturacion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class InvoiceStatus(val label: String) {
    ISSUED("Timbrada"),
    CANCELLED("Anulada"),
}

data class InvoiceLineItem(
    val description: String,
    val quantity: Int,
    val unitPriceMinor: Long,
) {
    val lineTotalMinor: Long get() = unitPriceMinor * quantity.toLong()
}

data class InvoiceRecord(
    val id: String,
    val folio: String,
    val fiscalUuid: String,
    val customerName: String,
    val customerTaxId: String,
    val customerPhone: String,
    val customerAddress: String = "",
    val items: List<InvoiceLineItem>,
    val taxRatePercent: Int,
    val subtotalMinor: Long,
    val taxMinor: Long,
    val totalMinor: Long,
    val status: InvoiceStatus,
    val createdAtEpochMs: Long,
)

object InvoiceLocalStore {
    private const val PREFS_NAME = "cresci_invoices_prefs"
    private const val KEY_INVOICES_JSON = "invoices_json"
    private const val KEY_FOLIO_SEQ = "invoice_folio_seq"

    fun loadAll(context: Context): List<InvoiceRecord> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_INVOICES_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                    val items = buildList {
                        for (j in 0 until itemsArr.length()) {
                            val itemObj = itemsArr.getJSONObject(j)
                            add(
                                InvoiceLineItem(
                                    description = itemObj.optString("description"),
                                    quantity = itemObj.optInt("quantity", 1),
                                    unitPriceMinor = itemObj.optLong("unitPriceMinor", 0L),
                                )
                            )
                        }
                    }
                    val statusName = obj.optString("status", InvoiceStatus.ISSUED.name)
                    val status = runCatching { InvoiceStatus.valueOf(statusName) }
                        .getOrDefault(InvoiceStatus.ISSUED)
                    add(
                        InvoiceRecord(
                            id = obj.optString("id"),
                            folio = obj.optString("folio"),
                            fiscalUuid = obj.optString("fiscalUuid"),
                            customerName = obj.optString("customerName"),
                            customerTaxId = obj.optString("customerTaxId"),
                            customerPhone = obj.optString("customerPhone"),
                            customerAddress = obj.optString("customerAddress"),
                            items = items,
                            taxRatePercent = obj.optInt("taxRatePercent", 15),
                            subtotalMinor = obj.optLong("subtotalMinor", 0L),
                            taxMinor = obj.optLong("taxMinor", 0L),
                            totalMinor = obj.optLong("totalMinor", 0L),
                            status = status,
                            createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                        )
                    )
                }
            }.sortedByDescending { it.createdAtEpochMs }
        }.getOrDefault(emptyList())
    }

    fun saveAll(context: Context, invoices: List<InvoiceRecord>) {
        val array = JSONArray()
        invoices.forEach { inv ->
            val itemsArr = JSONArray()
            inv.items.forEach { item ->
                itemsArr.put(
                    JSONObject().apply {
                        put("description", item.description)
                        put("quantity", item.quantity)
                        put("unitPriceMinor", item.unitPriceMinor)
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", inv.id)
                    put("folio", inv.folio)
                    put("fiscalUuid", inv.fiscalUuid)
                    put("customerName", inv.customerName)
                    put("customerTaxId", inv.customerTaxId)
                    put("customerPhone", inv.customerPhone)
                    put("customerAddress", inv.customerAddress)
                    put("items", itemsArr)
                    put("taxRatePercent", inv.taxRatePercent)
                    put("subtotalMinor", inv.subtotalMinor)
                    put("taxMinor", inv.taxMinor)
                    put("totalMinor", inv.totalMinor)
                    put("status", inv.status.name)
                    put("createdAtEpochMs", inv.createdAtEpochMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INVOICES_JSON, array.toString())
            .apply()
    }

    fun nextFolio(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val next = prefs.getInt(KEY_FOLIO_SEQ, 0) + 1
        prefs.edit().putInt(KEY_FOLIO_SEQ, next).apply()
        return "FAC-${next.toString().padStart(4, '0')}"
    }
}
