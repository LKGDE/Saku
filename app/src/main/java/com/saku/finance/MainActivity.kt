package com.saku.finance

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.saku.finance.domain.model.ThemeMode
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.ui.SakuApp
import com.saku.finance.ui.SakuViewModel
import com.saku.finance.ui.theme.SakuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SakuApplication
        val factory = SakuViewModel.Factory(app.repository, app.preferences)

        setContent {
            val viewModel: SakuViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val isDark = when (uiState.themeMode) {
                ThemeMode.AMOLED_DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                FinanceCalculator.setRegionalPreferences(
                    currencyCode = uiState.currencyCode,
                    languageCode = uiState.languageCode
                )
            }

            SideEffect {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            SakuTheme(themeMode = uiState.themeMode) {
                SakuApp(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}
