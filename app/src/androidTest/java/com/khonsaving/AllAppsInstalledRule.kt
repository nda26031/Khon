package com.khonsaving

import com.khonsaving.data.bank.InstalledAppsOverride
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Coi mọi app trong danh mục là đã cài, để test chạy luồng thật (bật công tắc ngân hàng) không phụ thuộc máy thử
 * đang có app ngân hàng nào. Cần đứng trước quy tắc tạo Activity vì app đọc danh sách ngay khi màn hiện.
 */
class AllAppsInstalledRule : TestWatcher() {
    override fun starting(description: Description) {
        InstalledAppsOverride.ids = PaymentAppCatalog.apps.map { it.id }.toSet()
    }

    override fun finished(description: Description) {
        InstalledAppsOverride.ids = null
    }
}
