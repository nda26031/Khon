package com.khonsaving.data.ledger.datasource.local

import androidx.room.withTransaction
import com.khonsaving.data.ledger.datasource.local.entity.LedgerCategory
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.MAX_CATEGORY_LENGTH
import java.util.UUID
import java.text.Normalizer
import java.util.Locale

internal fun categoryNameKey(name: String): String =
    Normalizer.normalize(name.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)

/** Tên hợp lệ dài 1–30 ký tự sau khi cắt khoảng trắng hai đầu; dùng chung cho màn Ghi khoản và màn Danh mục. */
internal fun validCategoryName(input: String): String? =
    input.trim().takeUnless { it.isBlank() || it.length > MAX_CATEGORY_LENGTH }

/** Danh mục người dùng tự thêm: tự gán biểu tượng và màu mặc định (1A), chọn riêng thuộc 1B. */
internal fun newCategory(kind: EntryKind, name: String, now: Long) = LedgerCategory(
    UUID.randomUUID().toString(), kind.name, name, categoryNameKey(name),
    "grid", "other", createdAt = now, updatedAt = now,
)

/**
 * Tạo danh sách mặc định nếu sổ chưa có danh mục nào. Phải chạy trước mọi thao tác thêm danh mục
 * (kể cả từ màn Danh mục), vì chỉ cần có một dòng là bước này bị bỏ qua vĩnh viễn.
 */
internal suspend fun LedgerDatabase.seedDefaultCategories(now: Long) = withTransaction {
    val dao = ledgerDao()
    if (!dao.hasCategories()) dao.insertCategories(defaultCategories(now))
}

internal fun defaultCategories(now: Long): List<LedgerCategory> {
    fun category(kind: EntryKind, id: String, name: String, icon: String, color: String) =
        LedgerCategory(id, kind.name, name, categoryNameKey(name), icon, color, createdAt = now, updatedAt = now)

    val expense = EntryKind.EXPENSE
    val income = EntryKind.INCOME
    return listOf(
        category(expense, "expense-food", "Ăn uống", "food", "food"),
        category(expense, "expense-travel", "Đi lại", "car", "travel"),
        category(expense, "expense-shopping", "Mua sắm", "bag", "shopping"),
        category(expense, "expense-bills", "Hoá đơn", "bill", "bills"),
        category(expense, "expense-health", "Sức khoẻ", "heart", "health"),
        category(expense, "expense-study", "Học tập", "book", "study"),
        category(expense, "expense-other", "Chưa phân loại", "grid", "other"),
        category(income, "income-salary", "Lương", "laptop", "income"),
        category(income, "income-freelance", "Làm tự do", "laptop", "income"),
        category(income, "income-bonus", "Thưởng", "star", "income"),
        category(income, "income-sales", "Bán hàng", "bag", "income"),
        category(income, "income-other", "Thu nhập khác", "grid", "other"),
    )
}
