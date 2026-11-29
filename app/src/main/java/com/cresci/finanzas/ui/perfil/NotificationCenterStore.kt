package com.cresci.finanzas.ui.perfil

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class NotificationCategory(val label: String) {
    PAYMENT("Pagos y Plan"),
    STOCK("Inventario"),
    FIADO("Fiados"),
    SUPPLIER("Proveedores"),
    SYSTEM("Sistema"),
}

data class CresciNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory,
    val timestampLabel: String,
    val isRead: Boolean,
    val isDynamicAlert: Boolean = false,
)

data class StoredNotificationEvent(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory,
    val createdAtMillis: Long,
)

object NotificationCenterStore {
    private const val PREFS_NAME = "cresci_prefs"
    private const val KEY_EVENTS_JSON = "notifications_events_json"
    private const val KEY_READ_IDS = "notifications_read_ids"
    private const val KEY_DISMISSED_IDS = "notifications_dismissed_ids"
    private const val MAX_STORED_EVENTS = 30

    private val timestampFormatter = SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale.forLanguageTag("es-HN"))

    fun formatTimestamp(millis: Long): String = timestampFormatter.format(Date(millis))

    fun loadStoredEvents(context: Context): List<StoredNotificationEvent> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_EVENTS_JSON, null)
        if (raw.isNullOrBlank()) {
            val welcome = StoredNotificationEvent(
                id = "sys_welcome",
                title = "Centro de Notificaciones activo",
                message = "Aquí verás alertas de stock bajo, fiados pendientes, pedidos a proveedores y comprobantes de PixelPay.",
                category = NotificationCategory.SYSTEM,
                createdAtMillis = System.currentTimeMillis(),
            )
            saveEvents(context, listOf(welcome))
            return listOf(welcome)
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val catName = obj.optString("category", NotificationCategory.SYSTEM.name)
                    val category = runCatching { NotificationCategory.valueOf(catName) }
                        .getOrDefault(NotificationCategory.SYSTEM)
                    add(
                        StoredNotificationEvent(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            message = obj.optString("message"),
                            category = category,
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun recordEvent(
        context: Context,
        title: String,
        message: String,
        category: NotificationCategory,
    ) {
        val current = loadStoredEvents(context).toMutableList()
        current.add(
            0,
            StoredNotificationEvent(
                id = "evt_${UUID.randomUUID()}",
                title = title,
                message = message,
                category = category,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
        saveEvents(context, current.take(MAX_STORED_EVENTS))
    }

    fun getReadIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_READ_IDS, emptySet())
            ?.toSet()
            ?: emptySet()

    fun getDismissedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_DISMISSED_IDS, emptySet())
            ?.toSet()
            ?: emptySet()

    fun markAsRead(context: Context, ids: Collection<String>): Set<String> {
        if (ids.isEmpty()) return getReadIds(context)
        val updated = getReadIds(context).toMutableSet().apply { addAll(ids) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_READ_IDS, updated)
            .apply()
        return updated
    }

    fun dismissNotification(context: Context, id: String): Set<String> {
        val updated = getDismissedIds(context).toMutableSet().apply { add(id) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_DISMISSED_IDS, updated)
            .apply()
        return updated
    }

    fun countUnreadStoredEvents(context: Context): Int {
        val readIds = getReadIds(context)
        val dismissedIds = getDismissedIds(context)
        return loadStoredEvents(context).count { it.id !in readIds && it.id !in dismissedIds }
    }

    private fun saveEvents(context: Context, events: List<StoredNotificationEvent>) {
        val arr = JSONArray()
        events.forEach { evt ->
            arr.put(
                JSONObject().apply {
                    put("id", evt.id)
                    put("title", evt.title)
                    put("message", evt.message)
                    put("category", evt.category.name)
                    put("createdAtMillis", evt.createdAtMillis)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EVENTS_JSON, arr.toString())
            .apply()
    }
}
