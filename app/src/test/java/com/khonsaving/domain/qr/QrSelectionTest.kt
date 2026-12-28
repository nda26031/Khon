package com.khonsaving.domain.qr

import com.khonsaving.domain.qr.usecase.Crc16
import com.khonsaving.domain.qr.usecase.QrSelection
import com.khonsaving.domain.qr.usecase.selectQr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chọn mã khi một khung hình hoặc một ảnh có nhiều mã QR: không bao giờ tự chọn thay người dùng giữa hai mã hợp lệ. */
class QrSelectionTest {
    private fun field(tag: String, value: String) = "%s%02d%s".format(tag, value.length, value)

    private fun payload(account: String, amount: String? = "80000", bin: String = "970422"): String {
        val napas = field("00", "A000000727") + field("01", field("00", bin) + field("01", account)) + field("02", "QRIBFTTA")
        val body = field("00", "01") + field("01", "12") + field("38", napas) + field("53", "704") +
            (amount?.let { field("54", it) } ?: "") + field("58", "VN") + "6304"
        return body + Crc16.ccittFalse(body.toByteArray())
    }

    @Test
    fun noCodesMeansNoCode() {
        assertEquals(QrSelection.NoCode, selectQr(emptyList()))
        assertEquals(QrSelection.NoCode, selectQr(listOf("", "   ")))
    }

    @Test
    fun aSingleCodeIsUsedWhetherOrNotItIsValidSoTheUserSeesWhy() {
        assertEquals(QrSelection.One("hello"), selectQr(listOf("hello")))
        val valid = payload("111")
        assertEquals(QrSelection.One(valid), selectQr(listOf(valid)))
    }

    @Test
    fun theSameCodeSeenTwiceIsOneCode() {
        val valid = payload("111")
        assertEquals(QrSelection.One(valid), selectQr(listOf(valid, valid, " $valid ")))
    }

    @Test
    fun oneValidPaymentCodeAmongOtherCodesIsUsed() {
        val valid = payload("111")
        assertEquals(QrSelection.One(valid), selectQr(listOf("https://example.com/promo", valid, "8934673123456")))
    }

    @Test
    fun twoDifferentValidPaymentCodesMustBeChosenByTheUser() {
        val first = payload("111")
        val second = payload("222")
        val result = selectQr(listOf(first, second)) as QrSelection.Several
        assertEquals(listOf("111", "222"), result.choices.map { it.accountNumber })
    }

    @Test
    fun twoStringsThatAreTheSamePaymentCountAsOneChoice() {
        val valid = payload("111")
        // Cùng khoản thanh toán nhưng chuỗi khác nhau (có xuống dòng thừa) không bắt người dùng chọn.
        val result = selectQr(listOf(valid, valid + "\n"))
        assertEquals(QrSelection.One(valid), result)
    }

    @Test
    fun aValidCodeNextToADamagedOneIsStillTheOnlyValidChoice() {
        val valid = payload("111")
        val damaged = payload("222").replace("80000", "89000")
        assertEquals(QrSelection.One(valid), selectQr(listOf(damaged, valid)))
    }

    @Test
    fun withNoValidCodeADamagedPaymentCodeIsReportedBeforeUnrelatedOnes() {
        val damaged = payload("222").replace("80000", "89000")
        assertEquals(QrSelection.One(damaged), selectQr(listOf("https://example.com", damaged, "hello")))
    }

    @Test
    fun withNoPaymentCodeAtAllTheFirstCodeIsReported() {
        assertEquals(QrSelection.One("https://a"), selectQr(listOf("https://a", "https://b")))
    }

    @Test
    fun threeValidCodesAreAllOffered() {
        val result = selectQr(listOf(payload("1"), payload("2"), payload("3")))
        assertTrue(result is QrSelection.Several)
        assertEquals(3, (result as QrSelection.Several).choices.size)
    }
}
