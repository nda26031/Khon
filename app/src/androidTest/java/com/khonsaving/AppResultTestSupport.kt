package com.khonsaving

import com.khonsaving.core.result.AppResult

/** Các thao tác trên Room thật trong test không được phép thất bại, nên lấy thẳng giá trị thành công. */
internal fun <T> AppResult<T>.ok(): T = (this as AppResult.Success).value
