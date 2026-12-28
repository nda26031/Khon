package com.khonsaving.domain.qr.usecase

import com.khonsaving.domain.ledger.model.MAX_AMOUNT_VND
import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.model.VietQrPayment

/**
 * Bộ đọc mã VietQR chuyển khoản (chuẩn NAPAS 247, dạng EMV QR) chạy hoàn toàn trên máy, không cần mạng.
 *
 * Nguyên tắc: chỉ nhận mã đúng hồ sơ VietQR chuyển vào tài khoản và toàn vẹn (cấu trúc và CRC khớp).
 * Mã thanh toán khác trả "chưa hỗ trợ", mã bị cắt hay sửa trả "hỏng". Trường nào mã không có thì để `null`,
 * tuyệt đối không bịa người nhận hay số tiền. Nội dung mã không bao giờ được ghi nhật ký.
 */
internal object VietQrParser {
    /** Chuẩn EMV giới hạn 512 ký tự; chừa dư để không từ chối mã hợp lệ có tên dài, nhưng chặn dữ liệu bất thường. */
    private const val MAX_LENGTH = 1024
    private const val NAPAS_GUI = "A000000727"
    private const val SERVICE_ACCOUNT = "QRIBFTTA"
    private const val SERVICE_CARD = "QRIBFTTC"
    private const val CURRENCY_VND = "704"
    private const val COUNTRY_VN = "VN"
    private const val MAX_ACCOUNT_LENGTH = 19
    private val ACCOUNT = Regex("[A-Za-z0-9]{1,$MAX_ACCOUNT_LENGTH}")
    private val BIN = Regex("[0-9]{6}")
    private val AMOUNT = Regex("([0-9]{1,13})(\\.0*)?")
    private val HEX4 = Regex("[0-9A-Fa-f]{4}")

    fun parse(raw: String): QrParseResult {
        val text = raw.trim()
        // Mọi mã EMV đều mở đầu bằng trường 00 giá trị 01. Không phải thì đây là văn bản, đường dẫn hay mã khác.
        if (!text.startsWith("000201")) return QrParseResult.Unsupported(UnsupportedReason.NotPaymentCode)
        if (text.length > MAX_LENGTH) return QrParseResult.Damaged(DamagedReason.TooLong)

        val top = readFields(text).let { it as? Fields.Ok ?: return damaged((it as Fields.Bad).reason) }
        val crcField = top.last
        if (crcField.first != "63" || !HEX4.matches(crcField.second)) return damaged(DamagedReason.MissingField)
        // CRC tính trên toàn bộ nội dung từ đầu tới hết "6304", tức bỏ 4 ký tự mã kiểm tra cuối cùng.
        val expected = Crc16.ccittFalse(text.substring(0, text.length - 4).toByteArray(Charsets.UTF_8))
        if (!crcField.second.equals(expected, ignoreCase = true)) return damaged(DamagedReason.Checksum)

        val initiation = top.fields["01"]
        if (initiation != "11" && initiation != "12") return damaged(DamagedReason.MissingField)

        val napas = top.fields["38"] ?: return QrParseResult.Unsupported(UnsupportedReason.NotVietQr)
        val account = readFields(napas).let { it as? Fields.Ok ?: return damaged((it as Fields.Bad).reason) }
        if (account.fields["00"] != NAPAS_GUI) return QrParseResult.Unsupported(UnsupportedReason.NotVietQr)
        when (account.fields["02"]) {
            SERVICE_ACCOUNT -> Unit
            SERVICE_CARD -> return QrParseResult.Unsupported(UnsupportedReason.CardTransfer)
            else -> return QrParseResult.Unsupported(UnsupportedReason.UnknownService)
        }
        val beneficiary = account.fields["01"] ?: return damaged(DamagedReason.MissingField)
        val beneficiaryFields = readFields(beneficiary).let { it as? Fields.Ok ?: return damaged((it as Fields.Bad).reason) }
        val bin = beneficiaryFields.fields["00"] ?: return damaged(DamagedReason.MissingField)
        val number = beneficiaryFields.fields["01"] ?: return damaged(DamagedReason.MissingField)
        if (!BIN.matches(bin) || !ACCOUNT.matches(number)) return damaged(DamagedReason.Account)

        val currency = top.fields["53"] ?: return damaged(DamagedReason.MissingField)
        if (currency != CURRENCY_VND) return QrParseResult.Unsupported(UnsupportedReason.Currency)
        top.fields["58"]?.let { if (it != COUNTRY_VN) return QrParseResult.Unsupported(UnsupportedReason.Country) }

        val amount = top.fields["54"]?.let { parseAmount(it) ?: return damaged(DamagedReason.Amount) }
        val note = top.fields["62"]?.let { extra ->
            val extraFields = readFields(extra).let { it as? Fields.Ok ?: return damaged((it as Fields.Bad).reason) }
            extraFields.fields["08"]
        }

        return QrParseResult.Valid(
            VietQrPayment(
                bankBin = bin,
                accountNumber = number,
                amountVnd = amount,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                declaredName = top.fields["59"]?.trim()?.takeIf { it.isNotEmpty() },
                isDynamic = initiation == "12",
            ),
        )
    }

    private fun damaged(reason: DamagedReason) = QrParseResult.Damaged(reason)

    /** Số tiền VND là số nguyên dương; chấp nhận phần thập phân toàn số 0 ("50000.00") vì nhiều app tạo mã như vậy. */
    private fun parseAmount(value: String): Long? {
        val whole = AMOUNT.matchEntire(value)?.groupValues?.get(1) ?: return null
        return whole.toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT_VND }
    }

    private sealed interface Fields {
        data class Ok(val fields: Map<String, String>, val last: Pair<String, String>) : Fields
        data class Bad(val reason: DamagedReason) : Fields
    }

    /** Đọc chuỗi trường-độ dài-giá trị (2 số tên, 2 số độ dài). Hết chuỗi đúng ranh giới mới hợp lệ. */
    private fun readFields(text: String): Fields {
        val fields = LinkedHashMap<String, String>()
        var last: Pair<String, String>? = null
        var index = 0
        while (index < text.length) {
            if (index + 4 > text.length) return Fields.Bad(DamagedReason.Structure)
            val tag = text.substring(index, index + 2)
            val lengthText = text.substring(index + 2, index + 4)
            if (!tag.all(::isAsciiDigit) || !lengthText.all(::isAsciiDigit)) return Fields.Bad(DamagedReason.Structure)
            val length = lengthText.toInt()
            val start = index + 4
            if (start + length > text.length) return Fields.Bad(DamagedReason.Structure)
            val value = text.substring(start, start + length)
            if (fields.put(tag, value) != null) return Fields.Bad(DamagedReason.DuplicateField)
            last = tag to value
            index = start + length
        }
        return if (last == null) Fields.Bad(DamagedReason.Structure) else Fields.Ok(fields, last)
    }

    private fun isAsciiDigit(char: Char) = char in '0'..'9'
}

/** CRC-16/CCITT-FALSE (đa thức 0x1021, khởi tạo 0xFFFF) theo EMV QR; trả 4 ký tự hex in hoa. */
internal object Crc16 {
    fun ccittFalse(bytes: ByteArray): String {
        var crc = 0xFFFF
        for (byte in bytes) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return "%04X".format(crc)
    }
}
