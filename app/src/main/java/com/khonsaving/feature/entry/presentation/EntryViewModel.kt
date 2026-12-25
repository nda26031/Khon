package com.khonsaving.feature.entry.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.fold
import com.khonsaving.core.result.getOrElse
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.appendAmount
import com.khonsaving.domain.ledger.model.defaultCategoryId
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.repository.AddCategoryResult
import com.khonsaving.domain.ledger.repository.KeepDraftResult
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.HistoryRepository
import com.khonsaving.domain.ledger.repository.HistoryUpdate
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PostResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
internal class EntryViewModel @Inject constructor(
    private val ledger: ManualEntryRepository,
    private val history: HistoryRepository,
    private val savedState: SavedStateHandle,
) : MviViewModel<EntryState, EntryIntent, EntryEffect>(restoreState(savedState)) {
    private var retryAction: (suspend () -> Unit)? = null
    // Lỗi hạ tầng của lần chạy hiện tại trong runStorage; null nghĩa là thao tác không gặp lỗi.
    private var storageFailure: AppError? = null
    private var categoryJob: Job? = null
    private val editId: String? = savedState["editId"]
    private var originalCategory: EntryCategory? = null

    init {
        initialize()
    }

    override fun onIntent(intent: EntryIntent) {
        when (intent) {
            EntryIntent.Close -> close()
            EntryIntent.DismissDraftOffer -> if (!state.value.busy) emit(EntryEffect.Close)
            is EntryIntent.ChooseDraft -> chooseDraft(intent.resume)
            is EntryIntent.ChooseKind -> chooseKind(intent.kind)
            is EntryIntent.EnterDigits -> enterDigits(intent.digits)
            EntryIntent.Backspace -> change { it.copy(amountVnd = it.amountVnd / 10) }
            EntryIntent.OpenCategories -> updatePresentation { copy(showCategories = true) }
            EntryIntent.DismissCategories -> updatePresentation {
                copy(showCategories = false, error = error.takeUnless { it == EntryError.CategoryName || it == EntryError.CategoryDuplicate })
            }
            is EntryIntent.ChooseCategory -> {
                change { it.copy(categoryId = intent.id) }
                updatePresentation { copy(showCategories = false) }
            }
            is EntryIntent.AddCategory -> addCategory(intent.name)
            EntryIntent.OpenDetails -> updatePresentation {
                copy(details = EntryDetails(entry.date, entry.minuteOfDay, entry.note))
            }
            EntryIntent.DismissDetails -> updatePresentation { copy(details = null) }
            EntryIntent.PickDate -> state.value.details?.let { emit(EntryEffect.ShowDatePicker(it.date)) }
            EntryIntent.PickTime -> state.value.details?.let { emit(EntryEffect.ShowTimePicker(it.minuteOfDay)) }
            is EntryIntent.ChangeDate -> updateDetails { copy(date = intent.date) }
            is EntryIntent.ChangeTime -> updateDetails { copy(minuteOfDay = intent.minuteOfDay) }
            is EntryIntent.ChangeNote -> updateDetails { copy(note = intent.note) }
            EntryIntent.ApplyDetails -> applyDetails()
            EntryIntent.Save -> save()
            EntryIntent.DismissExit -> updatePresentation { copy(showExit = false) }
            is EntryIntent.KeepDraft -> keepDraft(intent.replace)
            EntryIntent.CancelReplacement -> updatePresentation { copy(draftConflict = false) }
            EntryIntent.DiscardDraft -> discardDraft()
            EntryIntent.Undo -> undo()
            EntryIntent.AddAnother -> addAnother()
            EntryIntent.Retry -> retryAction?.let { runStorage(it) }
        }
    }

    private fun close() {
        val current = state.value
        if (current.busy) return
        if (current.dirty && current.saved == null && current.draftOffer == null) {
            updatePresentation { copy(showExit = true) }
        } else {
            emit(EntryEffect.Close)
        }
    }

    private fun initialize() {
        runStorage {
            ledger.seedCategories().getOrElse { return@runStorage fail(it) }
            if (editId != null) {
                initializeEdit(editId)
                return@runStorage
            }
            val entry = state.value.entry
            when (val posted = ledger.existingResult(entry.id).getOrElse { return@runStorage fail(it) }) {
                is PostResult.Saved -> setState { copy(saved = posted) }
                PostResult.AlreadyUndone -> sendEffect(EntryEffect.Undone)
                PostResult.Discarded -> sendEffect(EntryEffect.Close)
                else -> {
                    val dirty = savedState.get<Boolean>("entry.dirty") == true
                    val offer = if (savedState.get<Boolean>("entry.started") == true) {
                        savedState.get<String>("entry.offer")
                    } else {
                        ledger.currentDraft(entry.kind).getOrElse { return@runStorage fail(it) }
                    }
                    setState { copy(dirty = dirty, draftOffer = offer) }
                }
            }
            remember()
            observeCategories()
        }
    }

    private suspend fun initializeEdit(id: String) {
        val record = history.record(id).first().getOrElse { return fail(it) }
        if (record == null) {
            setState { copy(error = EntryError.Changed) }
            return
        }
        val item = record.transaction
        originalCategory = EntryCategory(
            record.categoryId, item.kind, record.categoryName, record.categoryIcon, record.categoryColor,
        )
        if (savedState.get<Long>("entry.editVersion") == null) {
            savedState["entry.editVersion"] = record.updatedAt
            setState { copy(entry = ManualEntry(id, item.kind, item.amountVnd, record.categoryId, item.transactionDate, item.minuteOfDay, record.note)) }
        } else {
            setState { copy(dirty = savedState.get<Boolean>("entry.dirty") == true) }
        }
        remember()
        observeCategories()
    }

    private fun observeCategories() {
        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            ledger.categories.collect { result ->
                result.fold(
                    onSuccess = { items ->
                        val original = originalCategory
                        val categories = if (original != null && items.none { it.id == original.id }) items + original else items
                        setState { copy(categories = categories) }
                    },
                    onFailure = { error ->
                        setState { copy(error = EntryError.Storage, failure = error) }
                        retryAction = { observeCategories() }
                    },
                )
            }
        }
    }

    private fun chooseDraft(continueDraft: Boolean) {
        val id = state.value.draftOffer ?: return
        runStorage {
            val draft = if (continueDraft) ledger.loadDraft(id).getOrElse { return@runStorage fail(it) } else null
            setState {
                copy(entry = draft ?: entry, dirty = false, draftOffer = null)
            }
            remember()
        }
    }

    private fun chooseKind(kind: EntryKind) {
        if (state.value.entry.kind != kind) change { it.copy(kind = kind, categoryId = kind.defaultCategoryId()) }
    }

    private fun enterDigits(digits: String) {
        if (state.value.busy) return
        val next = appendAmount(state.value.entry.amountVnd, digits)
        if (next == null) setState { copy(error = EntryError.AmountLimit) }
        else change { it.copy(amountVnd = next) }
    }

    private fun applyDetails() {
        val details = state.value.details ?: return
        change { it.copy(date = details.date, minuteOfDay = details.minuteOfDay, note = details.note) }
        updatePresentation { copy(details = null) }
    }

    private fun addCategory(name: String) {
        runStorage {
            when (val result = ledger.addCategory(state.value.entry.kind, name).getOrElse { return@runStorage fail(it) }) {
                is AddCategoryResult.Added -> {
                    setState {
                        copy(entry = entry.copy(categoryId = result.category.id), dirty = true, showCategories = false)
                    }
                    remember()
                }
                AddCategoryResult.InvalidName -> setState { copy(error = EntryError.CategoryName) }
                AddCategoryResult.Duplicate -> setState { copy(error = EntryError.CategoryDuplicate) }
            }
        }
    }

    private fun save() {
        if (state.value.editing && savedState.get<Long>("entry.editVersion") == null) return
        if (state.value.entry.amountVnd == 0L) {
            setState { copy(error = EntryError.AmountRequired) }
            return
        }
        runStorage {
            val editVersion = savedState.get<Long>("entry.editVersion")
            if (state.value.editing && editVersion != null) {
                when (history.update(state.value.entry, editVersion).getOrElse { return@runStorage fail(it) }) {
                    HistoryUpdate.Saved -> sendEffect(EntryEffect.Close)
                    HistoryUpdate.InvalidCategory -> setState { copy(error = EntryError.Category) }
                    HistoryUpdate.InvalidFields -> setState { copy(error = EntryError.Fields) }
                    HistoryUpdate.Changed -> setState { copy(error = EntryError.Changed) }
                }
                return@runStorage
            }
            when (val result = ledger.post(state.value.entry).getOrElse { return@runStorage fail(it) }) {
                is PostResult.Saved -> setState { copy(saved = result) }
                PostResult.InvalidCategory -> setState { copy(error = EntryError.Category) }
                PostResult.InvalidFields -> setState { copy(error = EntryError.Fields) }
                PostResult.AlreadyUndone -> sendEffect(EntryEffect.Undone)
                PostResult.Discarded -> sendEffect(EntryEffect.Close)
            }
        }
    }

    private fun keepDraft(replace: Boolean) = runStorage {
        when (ledger.keepDraft(state.value.entry, replace).getOrElse { return@runStorage fail(it) }) {
            KeepDraftResult.Kept, KeepDraftResult.Closed -> sendEffect(EntryEffect.Close)
            KeepDraftResult.Occupied -> updatePresentation { copy(draftConflict = true) }
        }
    }

    private fun discardDraft() = runStorage {
        if (!state.value.editing) ledger.discardDraft(state.value.entry.id).getOrElse { return@runStorage fail(it) }
        sendEffect(EntryEffect.Close)
    }

    private fun undo() = runStorage {
        val saved = state.value.saved ?: return@runStorage
        ledger.undo(saved.id).getOrElse { return@runStorage fail(it) }
        sendEffect(EntryEffect.Undone)
    }

    private fun addAnother() {
        val saved = state.value.saved ?: return
        if (state.value.busy) return
        val entry = newEntry(saved.kind)
        setState {
            copy(entry = entry, saved = null, dirty = false, error = null)
        }
        remember()
    }

    private fun updatePresentation(update: EntryState.() -> EntryState) {
        setState(update)
        remember()
    }

    private fun updateDetails(update: EntryDetails.() -> EntryDetails) =
        updatePresentation { copy(details = details?.update()) }

    private fun emit(effect: EntryEffect) {
        viewModelScope.launch { sendEffect(effect) }
    }

    private fun change(update: (ManualEntry) -> ManualEntry) {
        if (state.value.busy || state.value.saved != null) return
        setState {
            val next = update(entry)
            copy(entry = next, dirty = dirty || next != entry, error = null)
        }
        remember()
    }

    private fun runStorage(action: suspend () -> Unit) {
        if (state.value.busy) return
        setState { copy(busy = true, error = null) }
        viewModelScope.launch {
            storageFailure = null
            withLoading { action() }
            val failure = storageFailure
            if (failure == null) {
                retryAction = null
            } else {
                retryAction = action
                setState { copy(error = EntryError.Storage, failure = failure) }
            }
            setState { copy(busy = false) }
        }
    }

    /** Ghi nhận lỗi hạ tầng để runStorage báo lỗi và cho thử lại. */
    private fun fail(error: AppError) {
        storageFailure = error
    }

    private fun remember() {
        val current = state.value
        val entry = current.entry
        savedState["entry.id"] = entry.id
        savedState["entry.kind"] = entry.kind.name
        savedState["entry.amount"] = entry.amountVnd
        savedState["entry.category"] = entry.categoryId
        savedState["entry.date"] = entry.date
        savedState["entry.minute"] = entry.minuteOfDay
        savedState["entry.note"] = entry.note
        savedState["entry.dirty"] = current.dirty
        savedState["entry.started"] = true
        savedState["entry.offer"] = current.draftOffer
        savedState["entry.categoriesOpen"] = current.showCategories
        savedState["entry.details.date"] = current.details?.date
        savedState["entry.details.minute"] = current.details?.minuteOfDay
        savedState["entry.details.note"] = current.details?.note
        savedState["entry.exitOpen"] = current.showExit
        savedState["entry.draftConflict"] = current.draftConflict
    }
}

private fun newEntry(kind: EntryKind): ManualEntry {
    val now = ledgerCalendar()
    return ManualEntry(UUID.randomUUID().toString(), kind, 0, kind.defaultCategoryId(), now.ledgerDate(), now.minuteOfDay(), "")
}

private fun restoreState(savedState: SavedStateHandle): EntryState {
    val id = savedState.get<String>("entry.id")
    val entry = if (id == null) {
        newEntry(EntryKind.valueOf(requireNotNull(savedState.get<String>("kind"))))
    } else {
        ManualEntry(
            id,
            EntryKind.valueOf(requireNotNull(savedState.get<String>("entry.kind"))),
            requireNotNull(savedState.get<Long>("entry.amount")),
            requireNotNull(savedState.get<String>("entry.category")),
            requireNotNull(savedState.get<String>("entry.date")),
            requireNotNull(savedState.get<Int>("entry.minute")),
            savedState.get<String>("entry.note").orEmpty(),
        )
    }
    return EntryState(
        entry = entry,
        showCategories = savedState.get<Boolean>("entry.categoriesOpen") == true,
        details = savedState.get<String>("entry.details.date")?.let { date ->
            EntryDetails(
                date,
                requireNotNull(savedState.get<Int>("entry.details.minute")),
                savedState.get<String>("entry.details.note").orEmpty(),
            )
        },
        showExit = savedState.get<Boolean>("entry.exitOpen") == true,
        draftConflict = savedState.get<Boolean>("entry.draftConflict") == true,
        editing = savedState.get<String>("editId") != null,
    )
}
