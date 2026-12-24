package com.khonsaving.data.ledger.datasource.local

import com.khonsaving.data.ledger.datasource.local.entity.LedgerCategory
import com.khonsaving.domain.ledger.model.EntryKind
import java.text.Normalizer
import java.util.Locale

internal fun categoryNameKey(name: String): String =
    Normalizer.normalize(name.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)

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
