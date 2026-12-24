package com.khonsaving.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.khonsaving.core.ui.theme.KhonType

@Composable
internal fun KhonInlineError(message: String) {
    KhonText(
        message,
        tone = KhonTextTone.Danger,
        style = KhonType.LabelS,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
