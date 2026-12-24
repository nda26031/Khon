package com.khonsaving.data.ledger.datasource.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "drafts",
    foreignKeys = [
        ForeignKey(
            entity = LedgerCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = LedgerTransaction::class,
            parentColumns = ["id"],
            childColumns = ["linkedTransactionId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("state", "updatedAt"),
        Index("categoryId"),
        Index("linkedTransactionId"),
        Index("manualSlot", unique = true),
    ],
)
internal data class LedgerDraft(
    @PrimaryKey val id: String,
    val origin: String,
    val state: String,
    val manualSlot: String?,
    val kind: String?,
    val amountVnd: Long?,
    val transactionDate: String?,
    val minuteOfDay: Int?,
    val categoryId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val linkedTransactionId: String? = null,
)
