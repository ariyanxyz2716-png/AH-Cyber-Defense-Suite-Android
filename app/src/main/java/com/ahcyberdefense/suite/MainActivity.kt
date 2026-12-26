package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.ui.i18n.Lang
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahcyberdefense.suite.ui.navigation.AHCyberDefenseNavHost
import com.ahcyberdefense.suite.ui.screens.AuthScreen
import com.ahcyberdefense.suite.ui.theme.AHCyberDefenseTheme
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Lang.load(this)
        val app = application as AHCyberDefenseApp

        setContent {
            AHCyberDefenseTheme {
                val vm: SuiteViewModel = viewModel(
                    factory = SuiteViewModelFactory(app)
                )
                if (app.authStore.loggedIn) {
                    AHCyberDefenseNavHost(viewModel = vm, onLogout = app.authStore::logout)
                } else {
                    AuthScreen(app.authStore)
                }
            }
        }
    }
}
