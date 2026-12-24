package com.khonsaving.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

internal enum class KhonToastTone { Success, Info, Warning, Danger }

internal enum class KhonToastResult { Dismissed, ActionPerformed }

internal const val KHON_TOAST_DEFAULT_DURATION_MS = 3_000L
internal const val KHON_TOAST_ACTION_DURATION_MS = 5_000L

/** Toast một lần, điều khiển bằng [visible]; tự gọi [onDismiss] sau [durationMillis]. */
@Composable
internal fun KhonToast(
    message: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: KhonToastTone = KhonToastTone.Info,
    durationMillis: Long = KHON_TOAST_DEFAULT_DURATION_MS,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    LaunchedEffect(visible, message) {
        if (visible) {
            delay(durationMillis)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        KhonToastContent(message, tone, actionLabel = actionLabel, onAction = onAction)
    }
}

@Composable
internal fun KhonToastContent(
    message: String,
    tone: KhonToastTone,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalKhonColors.current
    val (container, iconColor, glyph) = when (tone) {
        KhonToastTone.Success -> Triple(colors.soft, colors.income, KhonGlyph.Check)
        KhonToastTone.Info -> Triple(colors.soft, colors.primary, KhonGlyph.Info)
        KhonToastTone.Warning -> Triple(colors.warningSoft, colors.warning, KhonGlyph.Warning)
        KhonToastTone.Danger -> Triple(colors.dangerSoft, colors.danger, KhonGlyph.Warning)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(16.dp))
            .padding(horizontal = KhonSpacing.Large, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KhonIcon(glyph.drawable, contentDescription = null, tint = iconColor, size = 20.dp)
        KhonText(
            message,
            modifier = Modifier.weight(1f),
            style = KhonType.LabelS,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            KhonTextAction(actionLabel, onAction, size = KhonTextActionSize.Small)
        }
    }
}

private class KhonToastData(
    val message: String,
    val tone: KhonToastTone,
    val actionLabel: String?,
    val result: CompletableDeferred<KhonToastResult>,
)

/**
 * Hàng đợi toast dùng chung cho một màn hoặc cả app. [show] chờ đến khi toast đóng
 * và cho biết người dùng có bấm hành động hay không.
 */
@Stable
internal class KhonToastState {
    private val mutex = Mutex()
    private var data by mutableStateOf<KhonToastData?>(null)

    suspend fun show(
        message: String,
        tone: KhonToastTone = KhonToastTone.Info,
        actionLabel: String? = null,
        durationMillis: Long = if (actionLabel == null) KHON_TOAST_DEFAULT_DURATION_MS else KHON_TOAST_ACTION_DURATION_MS,
    ): KhonToastResult = mutex.withLock {
        val result = CompletableDeferred<KhonToastResult>()
        data = KhonToastData(message, tone, actionLabel, result)
        try {
            withTimeoutOrNull(durationMillis) { result.await() } ?: KhonToastResult.Dismissed
        } finally {
            data = null
        }
    }

    internal fun current(): Triple<String, KhonToastTone, String?>? = data?.let { Triple(it.message, it.tone, it.actionLabel) }

    internal fun perform() {
        data?.result?.complete(KhonToastResult.ActionPerformed)
    }

    internal fun dismiss() {
        data?.result?.complete(KhonToastResult.Dismissed)
    }
}

@Composable
internal fun rememberKhonToastState(): KhonToastState = remember { KhonToastState() }

/** Đặt ở vị trí hiển thị toast, ví dụ slot `snackbarHost` của Scaffold. */
@Composable
internal fun KhonToastHost(state: KhonToastState, modifier: Modifier = Modifier) {
    val current = state.current()
    var last by remember { mutableStateOf(current) }
    if (current != null) last = current
    AnimatedVisibility(
        visible = current != null,
        modifier = modifier.padding(horizontal = KhonSpacing.Large, vertical = KhonSpacing.Small),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        last?.let { (message, tone, action) ->
            KhonToastContent(
                message = message,
                tone = tone,
                actionLabel = action,
                onAction = state::perform,
            )
        }
    }
}
