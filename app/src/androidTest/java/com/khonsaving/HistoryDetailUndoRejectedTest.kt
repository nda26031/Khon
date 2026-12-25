package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.feature.history.presentation.detail.HistoryDetailScreen
import com.khonsaving.feature.history.presentation.detail.HistoryDetailState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryDetailUndoRejectedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aRejectedUndoTellsTheUserTheRecordChanged() {
        compose.setContent {
            KhonTheme { HistoryDetailScreen(HistoryDetailState(loading = false, undoRejected = true), {}) }
        }
        compose.onNodeWithText("Không thể hoàn tác vì khoản đã thay đổi. Màn hình đã hiện trạng thái hiện tại.").assertIsDisplayed()
    }
}
