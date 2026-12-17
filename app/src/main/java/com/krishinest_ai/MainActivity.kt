package com.krishinest_ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.krishinest_ai.ui.auth.LoginScreen
import com.krishinest_ai.ui.splash.SplashScreen
import com.krishinest_ai.ui.theme.KrishiNest_AiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )

        setContent {
            KrishiNest_AiTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "splash") {
                    composable("splash") {
                        SplashScreen(
                            onFinished = {
                                navController.navigate("login") {
                                    popUpTo("splash") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                    composable("login") {
                        var message by rememberSaveable { mutableStateOf<String?>(null) }
                        val authNotConfigured = stringResource(R.string.auth_not_configured)
                        val forgotNotConfigured = stringResource(R.string.forgot_not_configured)
                        val registrationNotConfigured = stringResource(R.string.registration_not_configured)
                        val googleNotConfigured = stringResource(R.string.google_not_configured)
                        LoginScreen(
                            errorMessage = message,
                            onLogin = { _, _ -> message = authNotConfigured },
                            onRegister = { _, _, _, _ -> message = registrationNotConfigured },
                            onGoogleSignIn = { message = googleNotConfigured },
                            onForgotPassword = { message = forgotNotConfigured },
                        )
                    }
                }
            }
        }
    }
}
