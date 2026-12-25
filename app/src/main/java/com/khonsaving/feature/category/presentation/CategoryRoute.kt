package com.khonsaving.feature.category.presentation

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastState
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.messageRes

@Composable
internal fun CategoryRoute(
    close: () -> Unit,
    messages: KhonToastState,
    model: CategoryViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val currentClose by rememberUpdatedState(close)
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    CategoryEffect.Close -> currentClose()
                    is CategoryEffect.Notify -> messages.show(effect.message(resources), KhonToastTone.Success)
                    is CategoryEffect.Failed -> messages.show(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
                }
            }
        }
    }
    BackHandler { model.onIntent(CategoryIntent.Close) }
    CategoryScreen(state, model::onIntent)
}

private fun CategoryEffect.Notify.message(resources: Resources): String = resources.getString(
    when (notice) {
        CategoryNotice.Hidden -> R.string.category_toast_hidden
        CategoryNotice.Shown -> R.string.category_toast_shown
        CategoryNotice.Deleted -> R.string.category_toast_deleted
    },
    name,
)
