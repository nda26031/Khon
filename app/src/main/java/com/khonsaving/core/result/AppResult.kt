package com.khonsaving.core.result

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Kết quả của một lệnh gọi xuống tầng dữ liệu: thành công kèm giá trị, hoặc lỗi hạ tầng [AppError].
 * Đây là kiểu của tầng dữ liệu, không phải trạng thái giao diện (loading/failed vẫn nằm ở State từng màn).
 */
internal sealed interface AppResult<out T> {
    data class Success<out T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

internal inline fun <T, R> AppResult<T>.fold(
    onSuccess: (T) -> R,
    onFailure: (AppError) -> R,
): R = when (this) {
    is AppResult.Success -> onSuccess(value)
    is AppResult.Failure -> onFailure(error)
}

internal inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

/** Lấy giá trị thành công, hoặc chạy [onFailure] (thường là `return@...`) khi gặp lỗi hạ tầng. */
internal inline fun <T> AppResult<T>.getOrElse(onFailure: (AppError) -> Nothing): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> onFailure(error)
}

internal fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.value

internal fun <T> AppResult<T>.errorOrNull(): AppError? = (this as? AppResult.Failure)?.error

/**
 * Chạy [block] và gói kết quả. Ngoại lệ được đổi thành [AppResult.Failure], riêng việc huỷ coroutine
 * luôn được ném lại để không làm hỏng cơ chế huỷ.
 */
internal suspend inline fun <T> safeCall(
    mapError: (Throwable) -> AppError = Throwable::toLocalError,
    block: () -> T,
): AppResult<T> = try {
    AppResult.Success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    AppResult.Failure(mapError(failure))
}

/** Bọc từng phần tử thành công và đổi lỗi của luồng thành một [AppResult.Failure] rồi kết thúc luồng. */
internal fun <T> Flow<T>.asResult(
    mapError: (Throwable) -> AppError = Throwable::toLocalError,
): Flow<AppResult<T>> = map<T, AppResult<T>> { AppResult.Success(it) }
    .catch { emit(AppResult.Failure(mapError(it))) }
