package com.khonsaving.domain.ledger.model

import java.math.BigInteger

internal enum class ReportPeriod { Week, Month, Year }

/** Khoảng ngày nửa mở [start, endExclusive), dạng ISO `YYYY-MM-DD` theo múi giờ Asia/Ho_Chi_Minh. */
internal data class ReportRange(val start: String, val endExclusive: String, val lastDay: String)

/**
 * Một cột của biểu đồ xu hướng. [unit] là chỉ số thứ trong tuần 0..6 (thứ Hai là 0) với [ReportPeriod.Week],
 * và là tháng dương lịch 1..12 với chế độ xem tháng và năm.
 */
internal data class ReportBar(val unit: Int, val amount: BigInteger, val highlighted: Boolean)

internal data class ReportCategory(
    val id: String,
    val name: String,
    val icon: String,
    val color: String,
    val amount: BigInteger,
    val percent: Int,
)

/** Đoạn có cùng độ dài của tháng trước, dùng cho dòng "ít hơn/nhiều hơn". */
internal data class ReportComparison(val previousSpent: BigInteger, val from: String, val through: String)

internal data class ReportSummary(
    val period: ReportPeriod,
    val range: ReportRange,
    val spent: BigInteger,
    val income: BigInteger,
    val bars: List<ReportBar>,
    val categories: List<ReportCategory>,
    val hasData: Boolean,
    /** Chỉ ở chế độ xem tháng; null khi đoạn tháng trước không có khoản chi. */
    val comparison: ReportComparison? = null,
    /** Chế độ xem tuần: ngày hôm nay khi tuần đang xem là tuần hiện tại. */
    val asOfDate: String? = null,
    /** Chế độ xem năm: tổng chi chia cho số tháng được tính. */
    val monthlyAverage: BigInteger? = null,
)

internal data class ReportCalendarDay(val date: String, val spent: BigInteger, val level: Int)
