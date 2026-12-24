package com.khonsaving.core.ui.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

@Composable
internal fun KhonInlineError(message: String) {
    Text(
        message,
        color = LocalKhonColors.current.danger,
        style = KhonType.LabelS,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
