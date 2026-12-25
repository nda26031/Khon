package com.khonsaving.core.text

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{Mn}+")
private val spaces = Regex("\\s+")

/**
 * Khoá so khớp khi tìm kiếm: không phân biệt hoa thường và dấu tiếng Việt.
 * "Đầu tư" và "dau tu" cho cùng một khoá.
 */
internal fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace('đ', 'd')
        .replace('Đ', 'D')
        .lowercase(Locale.ROOT)
        .trim()
        .replace(spaces, " ")
