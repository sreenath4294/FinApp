package com.project.finapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kv_store")
data class KeyValue(
    @PrimaryKey val key: String,
    val value: String
)