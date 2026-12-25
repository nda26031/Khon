package com.khonsaving

import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import com.khonsaving.core.di.LedgerDatabaseFile

/**
 * Bộ chạy test trên thiết bị. Đổi tên tệp sổ trước khi app dựng kết nối Room, nên toàn bộ test
 * (kể cả những test mở MainActivity) chỉ đọc và xoá dữ liệu trong sổ thử, không đụng sổ thật.
 */
class KhonTestRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle?) {
        LedgerDatabaseFile.name = TEST_DATABASE_NAME
        super.onCreate(arguments)
    }

    companion object {
        const val TEST_DATABASE_NAME = "khon-ledger-test.db"
    }
}
