package com.khonsaving.data.ledger.datasource.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(
        entity = LedgerCategory::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.RESTRICT,
    )],
    indices = [Index("categoryId", "transactionDate"), Index("deletedAt", "transactionDate")],
)
internal data class LedgerTransaction(
    @PrimaryKey val id: String,
    val kind: String,
    val amountVnd: Long,
    val transactionDate: String,
    val minuteOfDay: Int,
    val categoryId: String,
    val note: String,
    val origin: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
