package com.mukhammadsodikh.uz.qalam

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.i18n.Words
import com.mukhammadsodikh.uz.qalam.feature.splash.Flight
import com.mukhammadsodikh.uz.qalam.feature.splash.SplashHandoff
import com.mukhammadsodikh.uz.qalam.presentation.navigation.Sumori
import com.mukhammadsodikh.uz.qalam.presentation.navigation.prepareStartup
import com.mukhammadsodikh.uz.qalam.presentation.state.AppViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val app get() = application as SumoriApp
    val book by viewModels<AppViewModel> {
        val services = app
        viewModelFactory {
            initializer {
                AppViewModel(services.repository, services.exchangeRates, services.inboxProvider) {
                    services.prepareStartup(it)
                }
            }
        }
    }
    private var auth = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) open(intent)
        val cold = !app.launched && savedInstanceState == null && book.pendingAction.isEmpty()
        app.launched = true
        val launch =
            if (cold && android.animation.ValueAnimator.areAnimatorsEnabled()) SplashHandoff()
            else null
        if (launch != null) splash.setOnExitAnimationListener { launch.attach(it) }
        setContent {
            Box {
                if (book.loaded || book.error || launch == null) Sumori(book)
                if (launch != null) Flight(book, launch)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (book.loaded) app.io.launch { app.refreshAlerts() }
    }

    private fun open(intent: Intent) {
        book.pendingAction = intent.getStringExtra("open").orEmpty()
        book.pendingDelivery = intent.getStringExtra("delivery").orEmpty()
        book.session++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !auth && !book.handoff) {
            if (book.p.lock || book.decoded.isNotEmpty()) book.unlocked = false
        }
    }

    fun verify(t: Words, onSuccess: () -> Unit) {
        val flags =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (
            BiometricManager.from(this).canAuthenticate(flags) != BiometricManager.BIOMETRIC_SUCCESS
        ) {
            book.notice = "lockError"
            return
        }
        auth = true
        val prompt =
            BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        auth = false
                        onSuccess()
                    }

                    override fun onAuthenticationError(code: Int, message: CharSequence) {
                        auth = false
                    }
                },
            )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(AppConfig.name(this))
                .setSubtitle(t("unlock"))
                .setAllowedAuthenticators(flags)
                .build()
        )
    }

    fun canRequestNotifications() =
        android.os.Build.VERSION.SDK_INT >= 33 &&
            (!getPreferences(MODE_PRIVATE).getBoolean("asked_notifications", false) ||
                shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS))

    fun notifyPermission() {
        if (
            android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED && canRequestNotifications()
        ) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("asked_notifications", true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 991)
        }
    }
}
