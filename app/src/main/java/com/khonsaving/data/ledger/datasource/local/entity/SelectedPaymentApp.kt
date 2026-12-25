package com.khonsaving.data.ledger.datasource.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Chỉ giữ app người dùng đã bật và app họ thêm từ máy. Không có số dư hay số tài khoản.
 * [label] và [packageName] chỉ có ở app thêm từ máy.
 */
@Entity(tableName = "selected_payment_apps")
internal data class SelectedPaymentApp(
    @PrimaryKey val appId: String,
    val enabled: Boolean,
    val isDefault: Boolean,
    val label: String? = null,
    val packageName: String? = null,
    val updatedAt: Long,
)
