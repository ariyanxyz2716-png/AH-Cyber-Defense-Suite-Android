package com.ahcyberdefense.suite.ui.screens

import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.i18n.LanguageButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.security.auth.AuthStore
import com.ahcyberdefense.suite.ui.components.CyberCard
import com.ahcyberdefense.suite.ui.theme.CyberColors
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(auth: AuthStore) {
    var createMode by rememberSaveable { mutableStateOf(!auth.hasAccount) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val transform = if (show) VisualTransformation.None else PasswordVisualTransformation()
    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Password)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberColors.CyberBlueMuted, CyberColors.ObsidianBg)))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Default.Shield, null, Modifier.size(72.dp), tint = CyberColors.SecurityGreen)
        LanguageButton()
        Text("AH Cyber Defense", style = MaterialTheme.typography.headlineMedium, color = CyberColors.TextPrimary)
        CyberCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = if (createMode) 1 else 0, containerColor = CyberColors.SurfaceDark) {
                    Tab(selected = !createMode, onClick = { createMode = false; error = null }, text = { Text(tr("Login")) })
                    Tab(selected = createMode, onClick = { createMode = true; error = null }, text = { Text(tr("Create Account")) })
                }
                OutlinedTextField(
                    value = username, onValueChange = { username = it },
                    label = { Text(tr("Admin username")) }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text(tr("Password")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = transform, keyboardOptions = keyboard
                )
                if (createMode) {
                    OutlinedTextField(
                        value = confirm, onValueChange = { confirm = it },
                        label = { Text(tr("Confirm password")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = transform, keyboardOptions = keyboard
                    )
                }
                TextButton(onClick = { show = !show }) { Text(if (show) tr("Hide password") else tr("Show password")) }
                error?.let { Text(tr(it), color = CyberColors.SeverityCritical) }
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    onClick = {
                        busy = true
                        scope.launch {
                            error = if (createMode) auth.createAccount(username, password, confirm)
                            else auth.login(username, password)
                            busy = false
                        }
                    }
                ) { Text(if (busy) tr("Please wait...") else if (createMode) tr("CREATE ACCOUNT") else tr("LOGIN")) }
            }
        }
        Text(tr("The account is stored only on this phone."), color = CyberColors.TextSecondary)
    }
}
