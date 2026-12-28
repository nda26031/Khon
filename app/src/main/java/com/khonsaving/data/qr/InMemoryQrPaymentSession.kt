package com.khonsaving.data.qr

import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.domain.qr.repository.QrPaymentSession
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Chỉ giữ phiên mới nhất: mở phiên mới thì phiên cũ không còn ai dùng và bị bỏ. */
internal class InMemoryQrPaymentSession(
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : QrPaymentSession {
    private val sessions = ConcurrentHashMap<String, VietQrPayment>()

    override fun open(payment: VietQrPayment): String {
        val id = newId()
        sessions.clear()
        sessions[id] = payment
        return id
    }

    override fun get(id: String): VietQrPayment? = sessions[id]

    override fun close(id: String) {
        sessions.remove(id)
    }
}
