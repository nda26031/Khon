package com.khonsaving.feature.entry.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.PostResult

internal enum class EntryError { AmountRequired, AmountLimit, Fields, Category, Storage, CategoryName, CategoryDuplicate, Changed }

internal data class EntryDetails(
    val date: String,
    val minuteOfDay: Int,
    val note: String,
)

internal data class EntryState(
    val entry: ManualEntry,
    val categories: List<EntryCategory> = emptyList(),
    val busy: Boolean = false,
    val error: EntryError? = null,
    /** Nguyên nhân khi `error == Storage`, để hiện đúng câu báo lỗi theo loại lỗi hạ tầng. */
    val failure: AppError? = null,
    val dirty: Boolean = false,
    val draftOffer: String? = null,
    val draftConflict: Boolean = false,
    val saved: PostResult.Saved? = null,
    val showCategories: Boolean = false,
    val details: EntryDetails? = null,
    val showExit: Boolean = false,
    val editing: Boolean = false,
)

internal sealed interface EntryIntent {
    data object Close : EntryIntent
    data object DismissDraftOffer : EntryIntent
    data class ChooseDraft(val resume: Boolean) : EntryIntent
    data class ChooseKind(val kind: EntryKind) : EntryIntent
    data class EnterDigits(val digits: String) : EntryIntent
    data object Backspace : EntryIntent
    data object OpenCategories : EntryIntent
    data object DismissCategories : EntryIntent
    data class ChooseCategory(val id: String) : EntryIntent
    data class AddCategory(val name: String) : EntryIntent
    data object OpenDetails : EntryIntent
    data object DismissDetails : EntryIntent
    data object PickDate : EntryIntent
    data object PickTime : EntryIntent
    data class ChangeDate(val date: String) : EntryIntent
    data class ChangeTime(val minuteOfDay: Int) : EntryIntent
    data class ChangeNote(val note: String) : EntryIntent
    data object ApplyDetails : EntryIntent
    data object Save : EntryIntent
    data object DismissExit : EntryIntent
    data class KeepDraft(val replace: Boolean = false) : EntryIntent
    data object CancelReplacement : EntryIntent
    data object DiscardDraft : EntryIntent
    data object Undo : EntryIntent
    data object AddAnother : EntryIntent
    data object Retry : EntryIntent
}

internal sealed interface EntryEffect {
    data object Close : EntryEffect
    data object Undone : EntryEffect
    data class ShowDatePicker(val date: String) : EntryEffect
    data class ShowTimePicker(val minuteOfDay: Int) : EntryEffect
}
