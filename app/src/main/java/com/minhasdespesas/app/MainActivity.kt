package com.minhasdespesas.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhasdespesas.app.navigation.AppNavigation
import com.minhasdespesas.app.ui.screens.SplashScreen
import com.minhasdespesas.app.ui.theme.MinhasDespesasTheme
import com.minhasdespesas.app.ui.viewmodel.AppViewModelFactory
import com.minhasdespesas.app.util.BiometricHelper
import kotlinx.coroutines.flow.first

class MainActivity : FragmentActivity() {

    private var showSplashState = mutableStateOf(true)

    override fun onRestart() {
        super.onRestart()
        showSplashState.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MinhasDespesasApp
        val factory = AppViewModelFactory(app.container)

        setContent {
            val darkTheme by app.container.settingsDataStore.darkTheme
                .collectAsStateWithLifecycle(initialValue = false)

            MinhasDespesasTheme(darkTheme = darkTheme) {
                var showSplash by showSplashState
                var isUnlocked by remember { mutableStateOf(false) }
                var checkedBiometric by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(showSplash) {
                    if (!showSplash && !checkedBiometric) {
                        val bioEnabled = app.container.settingsDataStore.biometricEnabled.first()
                        if (!bioEnabled || !BiometricHelper.isBiometricAvailable(this@MainActivity)) {
                            isUnlocked = true
                            checkedBiometric = true
                        } else {
                            checkedBiometric = true
                            BiometricHelper.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { isUnlocked = true },
                                onError = { msg -> authError = msg }
                            )
                        }
                    }
                }

                AnimatedContent(targetState = showSplash, label = "splash_transition") { splash ->
                    if (splash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else if (!checkedBiometric) {
                        Surface(modifier = Modifier.fillMaxSize()) {}
                    } else if (isUnlocked) {
                        AppNavigation(factory = factory)
                    } else {
                        BiometricLockScreen(
                            errorMessage = authError,
                            onRetry = {
                                authError = null
                                BiometricHelper.authenticate(
                                    activity = this@MainActivity,
                                    onSuccess = { isUnlocked = true },
                                    onError = { msg -> authError = msg }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricLockScreen(
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Minhas Despesas Bloqueado",
                style = MaterialTheme.typography.titleLarge
            )
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text("Desbloquear com Biometria")
            }
        }
    }
}
