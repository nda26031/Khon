package com.khonsaving.feature.bankdebug.presentation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R

@Composable
internal fun BankDebugRoute(viewModel: BankDebugViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val output = rememberLauncherForActivityResult(CreateDocument("text/csv")) {
        if (it != null) viewModel.onIntent(BankDebugIntent.Write(it))
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(BankDebugIntent.Refresh)
        onPauseOrDispose { }
    }
    LaunchedEffect(owner, viewModel) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                try {
                    when (effect) {
                        is BankDebugEffect.Store -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)))
                        BankDebugEffect.PickFile -> output.launch("khon-bank-debug.csv")
                        is BankDebugEffect.Notify -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                    }
                } catch (_: android.content.ActivityNotFoundException) {
                    Toast.makeText(context, R.string.lab_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    BankDebugScreen(state, viewModel::onIntent)
}
