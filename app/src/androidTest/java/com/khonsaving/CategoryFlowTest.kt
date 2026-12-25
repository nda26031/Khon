package com.khonsaving

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Luồng đầu cuối: Trang chủ → Danh mục → thêm, đổi tên, ẩn, hiện lại rồi xoá; tự dọn dữ liệu mẫu. */
@RunWith(AndroidJUnit4::class)
class CategoryFlowTest {
    // Cờ giới thiệu phải có trước khi Activity khởi chạy, nên quy tắc này chạy trước.
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val first = "Mẫu F03 kiểm thử"
    private val second = "Mẫu F03 đã đổi"

    @Test
    fun manageACategoryFromTheHomeShortcut() {
        // Chạm lối tắt Danh mục trên Trang chủ để mở màn quản lý.
        waitFor("Danh mục")
        tap("Danh mục")
        waitFor("Chi")
        compose.onNodeWithContentDescription("Thêm danh mục").performClick()
        compose.onNodeWithContentDescription("Tên danh mục").performTextReplacement(first)
        tap("Áp dụng")
        waitFor(first)
        waitFor("Chưa dùng")

        tap(first)
        waitFor("Đổi tên")
        tap("Đổi tên")
        waitFor("Đổi tên danh mục")
        compose.onNodeWithContentDescription("Tên danh mục").performTextReplacement(second)
        tap("Áp dụng")
        waitFor(second)
        waitGone(first)

        tap(second)
        waitFor("Ẩn danh mục")
        tap("Ẩn danh mục")
        waitFor("Đang ẩn")
        waitFor("Đang ẩn · Chưa dùng")
        // Chờ bảng thao tác đóng hẳn: lớp mờ của nó đang đóng sẽ nuốt cú chạm vào nút Quay lại.
        waitGone("Ẩn danh mục")
        // Danh mục ẩn không được gợi ý khi ghi khoản mới.
        compose.onNodeWithContentDescription("Quay lại").performClick()
        // Chờ rời hẳn màn Danh mục: chip "Chi" của màn đó cùng nhãn với nút Chi ở Trang chủ.
        waitFor("Hôm nay")
        compose.waitUntil(7_000) { compose.onAllNodesWithContentDescription("Thêm danh mục").fetchSemanticsNodes().isEmpty() }
        tap("Chi")
        waitFor("Lưu khoản chi")
        tap("Danh mục")
        waitFor("Chọn danh mục chi")
        waitGone(second)
        // Màn Ghi khoản cũng có nút Đóng riêng; nút X của bảng chọn nằm trên cùng nên là nút cuối.
        compose.onAllNodesWithContentDescription("Đóng").onLast().performClick()
        waitGone("Chọn danh mục chi")
        Espresso.pressBack()
        // Chờ rời hẳn màn Ghi khoản, vì dòng "Danh mục" của màn đó cũng cùng nhãn với lối tắt Trang chủ.
        waitGone("Lưu khoản chi")
        waitFor("Danh mục")
        tap("Danh mục")
        waitFor("Đang ẩn")

        tap(second)
        waitFor("Hiện lại danh mục")
        tap("Hiện lại danh mục")
        waitGone("Đang ẩn")

        tap(second)
        waitFor("Xoá danh mục")
        tap("Xoá danh mục")
        // Hộp xác nhận có thêm một nút cùng nhãn; bảng thao tác đã đóng nên chỉ còn nút trong hộp.
        waitFor("Giữ lại")
        compose.waitUntil(7_000) { compose.onAllNodesWithText("Xoá danh mục").fetchSemanticsNodes().size == 1 }
        tap("Xoá danh mục")
        waitGone(second)
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun waitFor(text: String) {
        compose.waitUntil(7_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitGone(text: String) {
        compose.waitUntil(7_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    }
}
