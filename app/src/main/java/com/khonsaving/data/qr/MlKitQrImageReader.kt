package com.khonsaving.data.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Đọc mã QR trong ảnh bằng ML Kit bản bundled (mô hình có sẵn trong app, chạy được khi không có mạng).
 * Ảnh được giải mã với cạnh dài tối đa [MAX_SIDE] để ảnh chụp độ phân giải rất cao không làm hết bộ nhớ.
 */
internal class MlKitQrImageReader(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : QrImageReader {
    override suspend fun read(uri: String): QrImageReadResult = withContext(dispatcher) {
        try {
            val bitmap = decodeBounded(Uri.parse(uri)) ?: return@withContext QrImageReadResult.Unreadable
            try {
                scan(bitmap)
            } finally {
                bitmap.recycle()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // Chỉ ghi loại lỗi, tuyệt đối không ghi đường dẫn ảnh hay nội dung mã.
            Log.w(TAG, "Không đọc được ảnh: ${error.javaClass.simpleName}")
            QrImageReadResult.Unreadable
        } catch (_: OutOfMemoryError) {
            Log.w(TAG, "Không đọc được ảnh: hết bộ nhớ")
            QrImageReadResult.Unreadable
        }
    }

    private fun decodeBounded(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Khi chỉ đọc kích thước, decodeStream luôn trả null; kết quả nằm trong `bounds`, nên chỉ kiểm tra việc mở được tệp.
        val opened = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } != null || bounds.outWidth > 0
        if (!opened) return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private suspend fun scan(bitmap: Bitmap): QrImageReadResult = suspendCancellableCoroutine { continuation ->
        val scanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
        )
        continuation.invokeOnCancellation { scanner.close() }
        scanner.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { codes ->
                // Lấy mọi mã trong ảnh, không chỉ mã đầu tiên: nếu có nhiều mã thanh toán, người dùng phải được chọn.
                val raws = codes.mapNotNull { it.rawValue }
                if (continuation.isActive) {
                    continuation.resume(if (raws.isNotEmpty()) QrImageReadResult.Found(raws) else QrImageReadResult.NoCode)
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "ML Kit không đọc được ảnh: ${error.javaClass.simpleName}")
                if (continuation.isActive) continuation.resume(QrImageReadResult.Unreadable)
            }
            .addOnCompleteListener { scanner.close() }
    }

    private companion object {
        const val TAG = "QrImageReader"
        const val MAX_SIDE = 2048
    }
}
