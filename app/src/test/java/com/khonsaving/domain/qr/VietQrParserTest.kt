package com.khonsaving.domain.qr

import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.domain.qr.usecase.Crc16
import com.khonsaving.domain.qr.usecase.VietQrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietQrParserTest {
    private fun field(tag: String, value: String) = "%s%02d%s".format(tag, value.length, value)

    /** Dựng một mã VietQR chuyển khoản hợp lệ, cho phép ghi đè từng phần để tạo ca lỗi. */
    private fun payload(
        initiation: String = "12",
        gui: String = "A000000727",
        service: String? = "QRIBFTTA",
        bin: String = "970416",
        account: String = "123456789",
        amount: String? = "80000",
        currency: String? = "704",
        country: String? = "VN",
        name: String? = null,
        note: String? = "Tien an trua",
        extraBeforeCrc: String = "",
    ): String {
        val beneficiary = field("00", bin) + field("01", account)
        val napas = field("00", gui) + field("01", beneficiary) + (service?.let { field("02", it) } ?: "")
        val body = buildString {
            append(field("00", "01"))
            append(field("01", initiation))
            append(field("38", napas))
            currency?.let { append(field("53", it)) }
            amount?.let { append(field("54", it)) }
            country?.let { append(field("58", it)) }
            name?.let { append(field("59", it)) }
            note?.let { append(field("62", field("08", it))) }
            append(extraBeforeCrc)
            append("6304")
        }
        return body + Crc16.ccittFalse(body.toByteArray(Charsets.UTF_8))
    }

    private fun valid(raw: String): VietQrPayment =
        (VietQrParser.parse(raw) as? QrParseResult.Valid ?: error("không hợp lệ: ${VietQrParser.parse(raw)}")).payment

    @Test
    fun crcMatchesTheStandardCheckValue() {
        // Giá trị kiểm chuẩn công bố của CRC-16/CCITT-FALSE cho chuỗi "123456789".
        assertEquals("29B1", Crc16.ccittFalse("123456789".toByteArray()))
    }

    @Test
    fun readsEveryFieldOfADynamicCodeWithAmountAndNote() {
        val payment = valid(payload(name = "NGUYEN VAN A"))
        assertEquals("970416", payment.bankBin)
        assertEquals("123456789", payment.accountNumber)
        assertEquals(80_000L, payment.amountVnd)
        assertEquals("Tien an trua", payment.note)
        assertEquals("NGUYEN VAN A", payment.declaredName)
        assertTrue(payment.isDynamic)
    }

    @Test
    fun aStaticCodeWithoutAmountKeepsTheAmountEmpty() {
        val payment = valid(payload(initiation = "11", amount = null, note = null))
        assertNull(payment.amountVnd)
        assertNull(payment.note)
        assertNull(payment.declaredName)
        assertTrue(!payment.isDynamic)
    }

    @Test
    fun neverInventsAReceiverNameWhenTheCodeHasNone() {
        assertNull(valid(payload(name = null)).declaredName)
        assertNull(valid(payload(name = "   ")).declaredName)
    }

    @Test
    fun keepsLeadingZerosAndLettersInTheAccountNumber() {
        assertEquals("0012345678", valid(payload(account = "0012345678")).accountNumber)
        assertEquals("VQRQ0001234", valid(payload(account = "VQRQ0001234")).accountNumber)
    }

    @Test
    fun acceptsAWholeNumberAmountWithZeroDecimals() {
        assertEquals(50_000L, valid(payload(amount = "50000.00")).amountVnd)
        assertEquals(50_000L, valid(payload(amount = "50000.")).amountVnd)
    }

    @Test
    fun trimsSurroundingWhitespaceBeforeReading() {
        assertEquals(80_000L, valid("  " + payload() + "\n").amountVnd)
    }

    @Test
    fun knownBinGetsABankNameAndUnknownBinOnlyKeepsTheCode() {
        assertEquals("MBBank", valid(payload(bin = "970422")).bankName)
        val unknown = valid(payload(bin = "999999"))
        assertNull(unknown.bankName)
        assertEquals("999999", unknown.bankBin)
    }

    @Test
    fun aChangedCharacterIsReportedAsAChecksumError() {
        val code = payload()
        val tampered = code.replace("80000", "89000")
        assertEquals(QrParseResult.Damaged(DamagedReason.Checksum), VietQrParser.parse(tampered))
    }

    @Test
    fun aWrongChecksumValueIsReportedAsDamaged() {
        val code = payload()
        val wrong = code.dropLast(4) + if (code.endsWith("0000")) "FFFF" else "0000"
        assertEquals(QrParseResult.Damaged(DamagedReason.Checksum), VietQrParser.parse(wrong))
    }

    @Test
    fun lowercaseChecksumIsAccepted() {
        val code = payload()
        valid(code.dropLast(4) + code.takeLast(4).lowercase())
    }

    @Test
    fun aTruncatedCodeIsDamagedNotUnsupported() {
        val code = payload()
        listOf(code.length - 1, code.length - 6, code.length / 2, 12).forEach { cut ->
            val result = VietQrParser.parse(code.take(cut))
            assertTrue("cắt $cut: $result", result is QrParseResult.Damaged)
        }
    }

    @Test
    fun aFieldLongerThanTheRestOfTheCodeIsAStructureError() {
        assertEquals(QrParseResult.Damaged(DamagedReason.Structure), VietQrParser.parse("0002010102129999"))
    }

    @Test
    fun nonDigitTagOrLengthIsAStructureError() {
        assertEquals(QrParseResult.Damaged(DamagedReason.Structure), VietQrParser.parse("00020101AB12"))
    }

    @Test
    fun aRepeatedTopLevelFieldIsRejected() {
        val result = VietQrParser.parse(payload(extraBeforeCrc = field("54", "1000")))
        assertEquals(QrParseResult.Damaged(DamagedReason.DuplicateField), result)
    }

    @Test
    fun aCodeWithoutAChecksumFieldIsDamaged() {
        val body = field("00", "01") + field("01", "12")
        assertEquals(QrParseResult.Damaged(DamagedReason.MissingField), VietQrParser.parse(body))
    }

    @Test
    fun missingRequiredFieldsAreReported() {
        assertEquals(QrParseResult.Damaged(DamagedReason.MissingField), VietQrParser.parse(payload(currency = null)))
        assertEquals(QrParseResult.Damaged(DamagedReason.MissingField), VietQrParser.parse(payload(initiation = "99")))
    }

    @Test
    fun badAmountIsReported() {
        listOf("0", "0.00", "-5000", "12.5", "abc", "1234567890123456", "1000000000000").forEach { amount ->
            assertEquals(amount, QrParseResult.Damaged(DamagedReason.Amount), VietQrParser.parse(payload(amount = amount)))
        }
    }

    @Test
    fun badBinOrAccountIsReported() {
        assertEquals(QrParseResult.Damaged(DamagedReason.Account), VietQrParser.parse(payload(bin = "9704")))
        assertEquals(QrParseResult.Damaged(DamagedReason.Account), VietQrParser.parse(payload(bin = "97O416")))
        assertEquals(QrParseResult.Damaged(DamagedReason.Account), VietQrParser.parse(payload(account = "1".repeat(20))))
        assertEquals(QrParseResult.Damaged(DamagedReason.Account), VietQrParser.parse(payload(account = "12 34")))
    }

    @Test
    fun textAndLinksAreNotPaymentCodes() {
        listOf("", "   ", "hello", "https://example.com/pay?id=1", "8934673123456", "{\"a\":1}").forEach { raw ->
            assertEquals(raw, QrParseResult.Unsupported(UnsupportedReason.NotPaymentCode), VietQrParser.parse(raw))
        }
    }

    @Test
    fun anotherPaymentSchemeIsNotVietQr() {
        // Mã EMV của hệ thống khác: có CRC đúng nhưng không có tài khoản NAPAS (trường 38).
        val body = field("00", "01") + field("01", "11") + field("29", field("00", "A000000677010111") + field("01", "0066")) +
            field("53", "764") + field("58", "TH") + "6304"
        val code = body + Crc16.ccittFalse(body.toByteArray())
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.NotVietQr), VietQrParser.parse(code))
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.NotVietQr), VietQrParser.parse(payload(gui = "A000000999")))
    }

    @Test
    fun cardTransferAndUnknownServicesAreUnsupported() {
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.CardTransfer), VietQrParser.parse(payload(service = "QRIBFTTC")))
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.UnknownService), VietQrParser.parse(payload(service = "QRSOMETHING")))
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.UnknownService), VietQrParser.parse(payload(service = null)))
    }

    @Test
    fun foreignCurrencyAndCountryAreUnsupported() {
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.Currency), VietQrParser.parse(payload(currency = "840")))
        assertEquals(QrParseResult.Unsupported(UnsupportedReason.Country), VietQrParser.parse(payload(country = "TH")))
        // Không có trường quốc gia vẫn đọc được: Khôn không cần trường này.
        assertEquals(80_000L, valid(payload(country = null)).amountVnd)
    }

    @Test
    fun anOversizedCodeIsRejectedBeforeParsing() {
        val result = VietQrParser.parse("000201" + "0".repeat(2000))
        assertEquals(QrParseResult.Damaged(DamagedReason.TooLong), result)
    }

    @Test
    fun parserNeverThrowsOnArbitraryInput() {
        val random = java.util.Random(7)
        val alphabet = "0123456789AB:/ .-"
        repeat(2_000) {
            val raw = "000201" + String(CharArray(random.nextInt(80)) { alphabet[random.nextInt(alphabet.length)] })
            VietQrParser.parse(raw)
        }
    }
}
