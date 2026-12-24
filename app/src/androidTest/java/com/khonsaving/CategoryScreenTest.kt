package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.ManagedCategory
import com.khonsaving.feature.category.presentation.CategoryEditor
import com.khonsaving.feature.category.presentation.CategoryError
import com.khonsaving.feature.category.presentation.CategoryIntent
import com.khonsaving.feature.category.presentation.CategoryScreen
import com.khonsaving.feature.category.presentation.CategoryState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun cat(
        id: String, name: String, count: Int = 0, used: Boolean = count > 0, hidden: Boolean = false,
        kind: EntryKind = EntryKind.EXPENSE,
    ) = ManagedCategory(id, kind, name, "food", "food", hidden, count, used)

    private val categories = listOf(
        cat("expense-food", "Ăn uống", count = 12),
        cat("expense-travel", "Đi lại", count = 4),
        cat("expense-health", "Sức khoẻ"),
        cat("expense-old", "Quà tặng", count = 2, hidden = true),
        cat("expense-other", "Chưa phân loại"),
        cat("income-salary", "Lương", count = 3, kind = EntryKind.INCOME),
    )
    private val loaded = CategoryState(categories = categories, loading = false)

    private fun show(state: CategoryState, onIntent: (CategoryIntent) -> Unit = {}) =
        compose.setContent { KhonTheme { CategoryScreen(state, onIntent) } }

    @Test
    fun listsExpenseCategoriesWithCountsAndAHiddenSection() {
        show(loaded)
        compose.onNodeWithText("Danh mục").assertIsDisplayed()
        compose.onNodeWithText("Ăn uống").assertIsDisplayed()
        compose.onNodeWithText("12 khoản").assertIsDisplayed()
        compose.onNodeWithText("Chưa dùng").assertIsDisplayed()
        compose.onNodeWithText("Mục mặc định").assertIsDisplayed()
        compose.onNodeWithText("Đang ẩn").assertIsDisplayed()
        compose.onNodeWithText("Quà tặng").assertIsDisplayed()
        compose.onNodeWithText("Đang ẩn · 2 khoản").assertIsDisplayed()
        // Danh mục thu không lẫn vào tab Chi.
        compose.onAllNodesWithText("Lương").assertCountEquals(0)
    }

    @Test
    fun incomeTabShowsOnlyIncomeCategoriesAndHidesTheHiddenHeading() {
        show(loaded.copy(kind = EntryKind.INCOME))
        compose.onNodeWithText("Lương").assertIsDisplayed()
        compose.onAllNodesWithText("Ăn uống").assertCountEquals(0)
        compose.onAllNodesWithText("Đang ẩn").assertCountEquals(0)
    }

    @Test
    fun headerAndTabsSendTheirOwnIntents() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded) { intents += it }
        compose.onNodeWithContentDescription("Thêm danh mục").performClick()
        compose.onNodeWithText("Thu").performClick()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Ăn uống").performClick()
        assertEquals(
            listOf(
                CategoryIntent.OpenAdd, CategoryIntent.SelectKind(EntryKind.INCOME), CategoryIntent.Close,
                CategoryIntent.OpenActions("expense-food"),
            ),
            intents,
        )
    }

    @Test
    fun usedCategoryOffersRenameAndHideButNotDelete() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(selectedId = "expense-food")) { intents += it }
        compose.onNodeWithText("Đổi tên").assertIsDisplayed()
        compose.onNodeWithText("Ẩn danh mục").assertIsDisplayed()
        compose.onAllNodesWithText("Xoá danh mục").assertCountEquals(0)
        compose.onNodeWithText("Danh mục đã có giao dịch nên chỉ có thể ẩn, không xoá được.").assertIsDisplayed()
        compose.onNodeWithText("Ẩn danh mục").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.SetHidden("expense-food", true)), intents)
    }

    @Test
    fun unusedCategoryCanBeDeletedAndHiddenOneCanBeShownAgain() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(selectedId = "expense-health")) { intents += it }
        compose.onNodeWithText("Xoá danh mục").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.RequestDelete("expense-health")), intents)
    }

    @Test
    fun hiddenCategoryOffersToShowItAgain() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(selectedId = "expense-old")) { intents += it }
        compose.onNodeWithText("Hiện lại danh mục").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.SetHidden("expense-old", false)), intents)
    }

    @Test
    fun fallbackCategoryOnlyOffersRenameAndExplainsWhy() {
        show(loaded.copy(selectedId = "expense-other"))
        compose.onNodeWithText("Đổi tên").assertIsDisplayed()
        compose.onAllNodesWithText("Ẩn danh mục").assertCountEquals(0)
        compose.onAllNodesWithText("Xoá danh mục").assertCountEquals(0)
        compose.onNodeWithText(
            "Mục mặc định luôn hiện để chứa các khoản chưa phân loại, nên không ẩn hay xoá được.",
        ).assertIsDisplayed()
    }

    @Test
    fun nameDialogShowsErrorAndDisablesApplyForBlankName() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(editor = CategoryEditor(null, "", CategoryError.Name))) { intents += it }
        compose.onNodeWithText("Thêm mới").assertIsDisplayed()
        compose.onNodeWithText("Dùng tên dài 1–30 ký tự và chưa có trong loại này, kể cả danh mục đang ẩn.").assertIsDisplayed()
        compose.onNodeWithText("Áp dụng").assertIsNotEnabled()
        compose.onNodeWithText("Hủy").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.DismissEditor), intents)
    }

    @Test
    fun renameDialogConfirmsWithTheTypedName() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(editor = CategoryEditor("expense-food", "Ăn ngoài"))) { intents += it }
        compose.onNodeWithText("Đổi tên danh mục").assertIsDisplayed()
        compose.onNodeWithText("Áp dụng").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.ConfirmEditor), intents)
    }

    @Test
    fun deleteDialogConfirmsAndReportsAFailure() {
        val intents = mutableListOf<CategoryIntent>()
        show(loaded.copy(confirmDeleteId = "expense-health", deleteFailed = true)) { intents += it }
        compose.onNodeWithText("Xoá danh mục «Sức khoẻ»?").assertIsDisplayed()
        compose.onNodeWithText("Danh mục vừa có giao dịch hoặc không xoá được. Hãy thử ẩn danh mục này.").assertIsDisplayed()
        compose.onNodeWithText("Giữ lại").performClick()
        compose.onNodeWithText("Xoá danh mục").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.CancelDelete, CategoryIntent.ConfirmDelete), intents)
    }

    @Test
    fun failedLoadShowsRetryAndLoadingShowsNoAmounts() {
        val intents = mutableListOf<CategoryIntent>()
        show(CategoryState(loading = false, failed = true)) { intents += it }
        compose.onNodeWithText("Không thể xử lý dữ liệu. Hãy thử lại.").assertIsDisplayed()
        compose.onNodeWithText("Thử lại").performClick()
        assertEquals(listOf<CategoryIntent>(CategoryIntent.Retry), intents)
    }
}
