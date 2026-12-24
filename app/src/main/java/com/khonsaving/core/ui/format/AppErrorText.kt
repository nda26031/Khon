package com.khonsaving.core.ui.format

import androidx.annotation.StringRes
import com.khonsaving.R
import com.khonsaving.core.result.AppError

/** Câu báo lỗi hướng người dùng cho từng loại lỗi hạ tầng; một nơi duy nhất để mọi màn dùng chung. */
@StringRes
internal fun AppError.messageRes(): Int = when (this) {
    is AppError.Storage -> R.string.entry_error_storage
    is AppError.Network -> R.string.error_network
    AppError.Unauthenticated -> R.string.error_unauthenticated
    AppError.Permission -> R.string.error_permission
    is AppError.Unknown -> R.string.error_unknown
}
