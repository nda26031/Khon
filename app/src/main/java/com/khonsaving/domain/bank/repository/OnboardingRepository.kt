package com.khonsaving.domain.bank.repository

internal interface OnboardingRepository {
    /** Đã xem hoặc bỏ qua phần giới thiệu. Đọc đồng bộ mỗi lần hỏi nên màn đầu không nháy sai. */
    val completed: Boolean

    fun complete()
}
