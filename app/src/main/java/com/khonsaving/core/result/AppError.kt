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
 * Đổi ngoại lệ của nguồn cục bộ (Room, tệp trên máy) thành [AppError]. Ngoại lệ I/O ở đây là lỗi đọc
 * ghi tệp, không phải lỗi mạng, nên cũng là lỗi lưu trữ. Đây là bộ đổi mặc định vì mọi nguồn hiện có
 * đều cục bộ.
 */
internal fun Throwable.toLocalError(): AppError = when (this) {
    is SQLException, is IOException -> AppError.Storage(this)
    else -> AppError.Unknown(this)
}

/**
 * Đổi ngoại lệ của nguồn từ xa (HTTP, Firebase) thành [AppError]. Truyền hàm này vào `safeCall` và
 * `asResult` ở repository dùng mạng; nguồn nào cần phân loại riêng (hết hạn đăng nhập, thiếu quyền)
 * thêm nhánh của mình vào đây hoặc viết bộ đổi riêng.
 */
internal fun Throwable.toRemoteError(): AppError = when (this) {
    is IOException -> AppError.Network(this)
    is SQLException -> AppError.Storage(this)
    else -> AppError.Unknown(this)
}
