package com.khonsaving.core.result

import android.database.SQLException
import java.io.IOException

/**
 * Lỗi hạ tầng dùng chung cho cả app (Room, mạng, Firebase sau này).
 * Lỗi nghiệp vụ như "tên trùng" hay "danh mục không hợp lệ" KHÔNG thuộc đây: chúng nằm trong giá trị
 * thành công của từng repository (ví dụ `CategoryResult`).
 */
internal sealed interface AppError {
    /** Nguyên nhân gốc, chỉ để ghi nhận và gỡ lỗi; không hiển thị cho người dùng. */
    val cause: Throwable?

    /** Đọc hoặc ghi bộ nhớ cục bộ thất bại (Room, SQLite). */
    data class Storage(override val cause: Throwable? = null) : AppError

    /** Không có mạng hoặc không tới được máy chủ. */
    data class Network(override val cause: Throwable? = null) : AppError

    /** Cần đăng nhập để thực hiện thao tác. */
    data object Unauthenticated : AppError {
        override val cause: Throwable? = null
    }

    /** Đã đăng nhập nhưng không đủ quyền với dữ liệu này. */
    data object Permission : AppError {
        override val cause: Throwable? = null
    }

    data class Unknown(override val cause: Throwable? = null) : AppError
}

/**
 * Đổi ngoại lệ thành [AppError]. Mỗi nguồn dữ liệu mới (Firebase, HTTP) thêm nhánh của mình ở đây
 * hoặc truyền bộ đổi riêng vào `safeCall` và `asResult`.
 */
internal fun Throwable.toAppError(): AppError = when (this) {
    is SQLException -> AppError.Storage(this)
    is IOException -> AppError.Network(this)
    else -> AppError.Unknown(this)
}
