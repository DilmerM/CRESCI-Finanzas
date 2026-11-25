package com.cresci.finanzas.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Almacena el cursor del último pull para sync incremental. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val id: Int = 1,  // fila única
    val cursor: Long = 0L,        // número de secuencia del último evento recibido
)
