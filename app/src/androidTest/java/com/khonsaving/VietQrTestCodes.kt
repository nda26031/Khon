package com.khonsaving

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.khonsaving.domain.qr.usecase.Crc16
import java.io.File
import java.io.FileOutputStream

/** Mã VietQR và ảnh QR dùng chung cho các test màn Quét. Chỉ dùng dữ liệu giả, không có tài khoản thật. */
internal object VietQrTestCodes {
    private fun field(tag: String, value: String) = "%s%02d%s".format(tag, value.length, value)

    fun payload(
        amount: String? = "80000",
        note: String? = "Tien an trua",
        name: String? = "NGUYEN VAN A",
        bin: String = "970422",
        account: String = "0123456789",
        service: String = "QRIBFTTA",
        initiation: String = "12",
    ): String {
        val napas = field("00", "A000000727") + field("01", field("00", bin) + field("01", account)) + field("02", service)
        val body = buildString {
            append(field("00", "01"))
            append(field("01", initiation))
            append(field("38", napas))
            append(field("53", "704"))
            amount?.let { append(field("54", it)) }
            append(field("58", "VN"))
            name?.let { append(field("59", it)) }
            note?.let { append(field("62", field("08", it))) }
            append("6304")
        }
        return body + Crc16.ccittFalse(body.toByteArray(Charsets.UTF_8))
    }

    /** Làm hỏng một ký tự trong nội dung nhưng giữ nguyên cấu trúc, nên chỉ CRC sai. */
    fun tampered(raw: String): String = raw.replace("80000", "89000")

    fun qrBitmap(text: String, size: Int = 600): Bitmap {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 4))
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) for (y in 0 until size) bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
        return bitmap
    }

    /** Ghi ảnh ra bộ nhớ đệm của app và trả URI tệp, đủ để bộ đọc ảnh mở qua ContentResolver. */
    fun write(bitmap: Bitmap, name: String): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file).toString()
    }
}
