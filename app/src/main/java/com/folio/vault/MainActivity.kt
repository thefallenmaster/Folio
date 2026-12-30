package com.folio.vault

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.vault.data.local.ThemeMode
import com.folio.vault.ui.navigation.FolioAppShell
import com.folio.vault.ui.screens.BiometricLockScreen
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.viewmodel.FolioViewModelFactory
import com.folio.vault.ui.viewmodel.VaultSharedViewModel

class MainActivity : FragmentActivity() {

    private val sharedViewModel: VaultSharedViewModel by viewModels { FolioViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FolioApplication

        setContent {
            val settings by sharedViewModel.appSettings.collectAsStateWithLifecycle()
            val isUnlocked by sharedViewModel.isUnlocked.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep system status/navigation bars (home button area) strictly synced with app theme
            LaunchedEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            LaunchedEffect(settings.hideInAppSwitcher) {
                if (settings.hideInAppSwitcher) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            FolioTheme(themeMode = settings.themeMode) {
                if (settings.appLockEnabled && !isUnlocked && canAuthenticateDevice()) {
                    BiometricLockScreen(
                        onRequestUnlock = { launchBiometricPrompt() }
                    )
                } else {
                    FolioAppShell(
                        repository = app.container.repository,
                        sharedViewModel = sharedViewModel
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            sharedViewModel.lockIfEnabled()
        }
    }

    private fun canAuthenticateDevice(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun launchBiometricPrompt() {
        if (!canAuthenticateDevice()) {
            sharedViewModel.markUnlocked()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    sharedViewModel.markUnlocked()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Folio")
            .setSubtitle("Verify your identity to open your private vault")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(promptInfo)
    }
}
