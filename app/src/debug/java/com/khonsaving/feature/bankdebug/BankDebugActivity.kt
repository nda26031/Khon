package com.khonsaving.feature.bankdebug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.feature.bankdebug.presentation.BankDebugRoute
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BankDebugActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { KhonTheme { BankDebugRoute() } }
    }
}
