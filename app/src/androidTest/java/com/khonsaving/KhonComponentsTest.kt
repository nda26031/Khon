package com.khonsaving

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.ui.component.KhonBankRow
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderTextAction
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextAction
import com.khonsaving.core.ui.component.KhonTextActionSize
import com.khonsaving.core.ui.component.KhonTextField
import com.khonsaving.navigation.KhonBottomBar
import com.khonsaving.navigation.MainTab
import com.khonsaving.core.ui.theme.KhonTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KhonComponentsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bankSwitchAndDefaultActionAreIndependent() {
        var defaults = 0
        compose.setContent {
            var enabled by remember { mutableStateOf(false) }
            KhonTheme {
                KhonBankRow(
                    initials = "VD",
                    name = "Ngân hàng ví dụ",
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    onMakeDefault = { defaults++ },
                )
            }
        }

        val bankToggle = compose.onNodeWithContentDescription("Sử dụng Ngân hàng ví dụ")
        bankToggle.assertIsOff().performClick()
        bankToggle.assertIsOn()
        compose.runOnIdle { assertEquals(0, defaults) }

        compose.onNodeWithText("Ngân hàng ví dụ").performClick()
        bankToggle.assertIsOn()
        compose.runOnIdle { assertEquals(1, defaults) }
    }

    @Test
    fun textFieldEditsValueAndDisabledButtonIgnoresClick() {
        var submitted = 0
        compose.setContent {
            var input by remember { mutableStateOf("") }
            KhonTheme {
                Column {
                    KhonTextField(input, { input = it }, "Tên")
                    KhonButton("Lưu", { submitted++ }, enabled = input.isNotBlank())
                }
            }
        }

        compose.onNodeWithText("Lưu").assertIsNotEnabled().performClick()
        compose.runOnIdle { assertEquals(0, submitted) }
        compose.onNodeWithContentDescription("Tên").performTextInput("Mẫu")
        compose.onNodeWithText("Lưu").performClick()
        compose.runOnIdle { assertEquals(1, submitted) }
    }

    @Test
    fun textIsReadOnlyAndTextActionRespectsEnabledState() {
        var clicks = 0
        compose.setContent {
            KhonTheme {
                Column {
                    KhonText("Gần đây")
                    KhonTextAction("Xem tất cả", { clicks++ }, size = KhonTextActionSize.Small)
                    KhonTextAction("Xong", { clicks++ }, enabled = false)
                }
            }
        }

        compose.onNodeWithText("Gần đây").assertHasNoClickAction()
        compose.onNodeWithText("Xong").assertIsNotEnabled().performClick()
        compose.runOnIdle { assertEquals(0, clicks) }
        compose.onNodeWithText("Xem tất cả").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun headerOmitsEmptyContentAndDispatchesEachActionIndependently() {
        val clicks = mutableListOf<String>()
        compose.setContent {
            KhonTheme {
                Column {
                    KhonHeader(modifier = Modifier.testTag("Empty header"))
                    KhonHeader(
                        label = "Chi tiết khoản",
                        leftIcon = KhonHeaderIconAction(KhonGlyph.Back, "Quay lại") {
                            clicks.add("back")
                        },
                        rightIcon = KhonHeaderIconAction(KhonGlyph.Edit, "Sửa khoản") {
                            clicks.add("edit")
                        },
                    )
                    KhonHeader(rightAction = KhonHeaderTextAction("Xong") { clicks.add("done") })
                }
            }
        }

        compose.onNodeWithTag("Empty header").assertDoesNotExist()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithContentDescription("Sửa khoản").performClick()
        compose.onNodeWithText("Xong").performClick()
        compose.runOnIdle { assertEquals(listOf("back", "edit", "done"), clicks) }
    }

    @Test
    fun menuCanStartWithoutASelectedTab() {
        compose.setContent {
            var selected by remember { mutableStateOf<MainTab?>(null) }
            KhonTheme {
                KhonBottomBar(selected, { selected = it }, {})
            }
        }

        listOf("Trang chủ", "Báo cáo", "Lịch sử", "Cài đặt").forEach {
            compose.onNodeWithContentDescription(it).assertIsNotSelected()
        }
        val report = compose.onNodeWithContentDescription("Báo cáo")
        report.performClick()
        report.assertIsSelected()
    }
}
