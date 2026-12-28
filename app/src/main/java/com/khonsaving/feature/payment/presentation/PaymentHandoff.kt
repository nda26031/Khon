package com.khonsaving.feature.payment.presentation

import com.khonsaving.core.ui.format.formatAccount
import com.khonsaving.core.ui.format.formatVnd

/**
 * Các mục để người dùng chép sang app ngân hàng. Hiển thị cho dễ đọc nhưng chuỗi chép là chuỗi thô:
 * số tài khoản và số tiền chỉ gồm chữ số, nội dung chuyển khoản giữ nguyên như mã khai (chỉ cắt khoảng trắng hai đầu).
 */
internal fun handoffItems(recipient: PaymentRecipient, amountVnd: Long, transferContent: String): List<HandoffItem> =
    buildList {
        val bank = recipient.bankName ?: recipient.bankBin
        add(HandoffItem(HandoffField.Bank, bank, bank))
        add(HandoffItem(HandoffField.Account, formatAccount(recipient.accountNumber), recipient.accountNumber))
        add(HandoffItem(HandoffField.Amount, "${formatVnd(amountVnd)}đ", amountVnd.toString()))
        val content = transferContent.trim()
        if (content.isNotEmpty()) add(HandoffItem(HandoffField.Content, content, content))
    }
