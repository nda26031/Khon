package com.khonsaving

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.feature.payment.presentation.ReturnPromptEffect
import com.khonsaving.feature.payment.presentation.ReturnPromptViewModel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Rời Khôn rồi quay lại khi đang có khoản bàn giao thì mới hỏi "Bạn đã trả chưa?". */
@RunWith(AndroidJUnit4::class)
class ReturnPromptEffectTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tracker = InMemoryPaymentHandoffTracker()
    private var shows = 0

    @Before
    fun host() {
        val model = ReturnPromptViewModel(tracker)
        compose.setContent { ReturnPromptEffect(onShowReturn = { shows++ }, model = model) }
    }

    private fun leaveAndComeBack() {
        val scenario = compose.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
    }

    private fun begin(id: String = "p1") = tracker.begin(PaymentHandoff(id, "MB", System.currentTimeMillis()))

    @Test
    fun comingBackAfterLeavingWithAHandoffOpenAsksOnce() {
        begin()
        leaveAndComeBack()
        compose.waitUntil(5_000) { shows == 1 }
        assertEquals(1, shows)
    }

    @Test
    fun leavingWithNothingHandedOverNeverAsks() {
        leaveAndComeBack()
        compose.waitForIdle()
        assertEquals(0, shows)
    }

    @Test
    fun aHandoffResolvedWhileAwayIsNotAskedAbout() {
        begin()
        val scenario = compose.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        tracker.clear("p1")
        scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertEquals(0, shows)
    }

    @Test
    fun everyNewLeaveAsksAgainUntilItIsResolved() {
        begin()
        leaveAndComeBack()
        compose.waitUntil(5_000) { shows == 1 }
        leaveAndComeBack()
        compose.waitUntil(5_000) { shows == 2 }
        tracker.clear("p1")
        leaveAndComeBack()
        compose.waitForIdle()
        assertEquals(2, shows)
    }
}
