package com.khonsaving.data.ledger.datasource.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories", indices = [Index("kind", "nameKey", unique = true)])
internal data class LedgerCategory(
    @PrimaryKey val id: String,
    val kind: String,
    val name: String,
    val nameKey: String,
    val iconKey: String,
    val colorKey: String,
    val hiddenAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
