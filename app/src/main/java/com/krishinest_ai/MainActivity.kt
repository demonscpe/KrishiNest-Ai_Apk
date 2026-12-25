package com.krishinest_ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.krishinest_ai.data.Dest
import com.krishinest_ai.data.SessionStore
import com.krishinest_ai.notifications.DeepLinkRouter
import com.krishinest_ai.notifications.NotificationChannels
import com.krishinest_ai.ui.auth.FarmerRegisterScreen
import com.krishinest_ai.ui.auth.LoginScreen
import com.krishinest_ai.ui.auth.NurseryRegisterScreen
import com.krishinest_ai.ui.auth.NurserySubmittedScreen
import com.krishinest_ai.ui.auth.RoleSelectScreen
import com.krishinest_ai.ui.guest.GuestMarketplaceScreen
import com.krishinest_ai.ui.farmer.FarmerShell
import com.krishinest_ai.ui.home.UnsupportedRoleScreen
import com.krishinest_ai.ui.nursery.NurseryShell
import com.krishinest_ai.ui.onboarding.OnboardingScreen
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.session.SessionViewModel
import com.krishinest_ai.ui.session.isRtlLanguage
import com.krishinest_ai.ui.session.localizedContext
import com.krishinest_ai.ui.splash.SplashScreen
import com.krishinest_ai.ui.theme.KrishiNest_AiTheme
import com.krishinest_ai.ui.welcome.WelcomeScreen

class MainActivity : FragmentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val savedLang = runCatching { SessionStore(newBase).preferredLanguage }.getOrDefault("en")
        super.attachBaseContext(newBase.localizedContext(savedLang))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinkRouter.dispatchFromIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        NotificationChannels.ensureCreated(this)
        DeepLinkRouter.dispatchFromIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )

        setContent {
            val vm: SessionViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val isOnline by vm.isOnline.collectAsState()

            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { _ -> }

            LaunchedEffect(state.hasStoredSession) {
                if (state.hasStoredSession && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            }

            val baseContext = LocalContext.current
            val localizedCtx = remember(baseContext, state.language) {
                baseContext.localizedContext(state.language)
            }
            val layoutDirection = if (isRtlLanguage(state.language)) LayoutDirection.Rtl else LayoutDirection.Ltr
            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.themeMode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
                onDispose {}
            }

            CompositionLocalProvider(
                LocalContext provides localizedCtx,
                LocalResources provides localizedCtx.resources,
                LocalConfiguration provides localizedCtx.resources.configuration,
                LocalLayoutDirection provides layoutDirection,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
            ) {
                KrishiNest_AiTheme(darkTheme = isDark) {
                    val navController = rememberNavController()

                    fun navigateToDest(dest: Dest) {
                        val route = when (dest) {
                            Dest.Onboarding -> "onboarding"
                            Dest.Welcome -> "welcome"
                            Dest.FarmerHome -> "farmer_home"
                            Dest.NurseryHome -> "nursery_home"
                            Dest.Unsupported -> "unsupported"
                        }
                        navController.navigate(route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }

                    fun triggerBiometric() {
                        if (!BiometricHelper.canAuthenticate(this@MainActivity)) {
                            vm.markBiometricUnlocked()
                            return
                        }
                        BiometricHelper.authenticate(
                            activity = this@MainActivity,
                            title = localizedCtx.getString(R.string.biometric_title),
                            subtitle = localizedCtx.getString(R.string.biometric_subtitle),
                            negativeButtonText = localizedCtx.getString(R.string.biometric_use_password),
                            onSuccess = { vm.markBiometricUnlocked() },
                            onError = { /* Keep locked until user retries or signs out */ },
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "splash",
                        enterTransition = {
                            fadeIn(tween(260)) + slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                tween(280),
                            )
                        },
                        exitTransition = {
                            fadeOut(tween(220)) + slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                tween(280),
                            )
                        },
                        popEnterTransition = {
                            fadeIn(tween(260)) + slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                tween(280),
                            )
                        },
                        popExitTransition = {
                            fadeOut(tween(220)) + slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                tween(280),
                            )
                        },
                    ) {
                        composable(
                            route = "splash",
                            enterTransition = { fadeIn(tween(150)) },
                            exitTransition = { fadeOut(tween(300)) },
                        ) {
                            SplashScreen(
                                resolveDestination = { vm.resolveStartDestination() },
                                onDone = { dest -> navigateToDest(dest) },
                            )
                        }

                        composable("onboarding") {
                            OnboardingScreen(
                                currentLanguage = state.language,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onFinish = {
                                    vm.completeOnboarding()
                                    navController.navigate("welcome") {
                                        popUpTo("onboarding") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }

                        composable("welcome") {
                            WelcomeScreen(
                                currentLanguage = state.language,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onLogin = {
                                    vm.clearMessages()
                                    navController.navigate("login")
                                },
                                onCreateAccount = {
                                    vm.clearMessages()
                                    navController.navigate("role_select")
                                },
                            )
                        }

                        composable("login") {
                            LoginScreen(
                                loading = state.isLoading,
                                isOnline = isOnline,
                                isDark = isDark,
                                errorMessage = state.errorMessage,
                                infoMessage = state.infoMessage,
                                showBiometricButton = state.hasStoredSession &&
                                    state.biometricEnabled &&
                                    BiometricHelper.canAuthenticate(this@MainActivity),
                                onBack = { navController.popBackStack() },
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onLogin = { email, password ->
                                    vm.login(email, password) { dest -> navigateToDest(dest) }
                                },
                                onForgotPassword = { email ->
                                    vm.sendPasswordReset(email) { }
                                },
                                onCreateAccount = {
                                    vm.clearMessages()
                                    navController.navigate("role_select")
                                },
                                onBiometricUnlock = {
                                    BiometricHelper.authenticate(
                                        activity = this@MainActivity,
                                        title = localizedCtx.getString(R.string.biometric_title),
                                        subtitle = localizedCtx.getString(R.string.biometric_subtitle),
                                        negativeButtonText = localizedCtx.getString(R.string.biometric_use_password),
                                        onSuccess = {
                                            vm.markBiometricUnlocked()
                                            val role = state.role
                                            navigateToDest(
                                                when (role) {
                                                    "farmer" -> Dest.FarmerHome
                                                    "nursery" -> Dest.NurseryHome
                                                    else -> Dest.Welcome
                                                },
                                            )
                                        },
                                        onError = { },
                                    )
                                },
                                onClearError = vm::clearMessages,
                            )
                        }

                        composable("role_select") {
                            RoleSelectScreen(
                                isDark = isDark,
                                onBack = { navController.popBackStack() },
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onContinue = { role ->
                                    vm.clearMessages()
                                    if (role == "nursery") {
                                        navController.navigate("register_nursery")
                                    } else {
                                        navController.navigate("register_farmer")
                                    }
                                },
                            )
                        }

                        composable("register_farmer") {
                            FarmerRegisterScreen(
                                loading = state.isLoading,
                                isOnline = isOnline,
                                isDark = isDark,
                                errorMessage = state.errorMessage,
                                errorCode = state.errorCode,
                                onBack = { navController.popBackStack() },
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onSignInInstead = {
                                    vm.clearMessages()
                                    navController.navigate("login") {
                                        popUpTo("welcome") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onSubmit = { name, phone, email, password ->
                                    vm.registerFarmer(name, phone, email, password) {
                                        navigateToDest(Dest.FarmerHome)
                                    }
                                },
                                onClearError = vm::clearMessages,
                            )
                        }

                        composable("register_nursery") {
                            NurseryRegisterScreen(
                                loading = state.isLoading,
                                isOnline = isOnline,
                                errorMessage = state.errorMessage,
                                errorCode = state.errorCode,
                                onBack = { navController.popBackStack() },
                                onSignInInstead = {
                                    vm.clearMessages()
                                    navController.navigate("login") {
                                        popUpTo("welcome") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                },
                                onSubmit = { name, email, password, details ->
                                    vm.registerNursery(name, email, password, details) {
                                        navController.navigate("nursery_submitted") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onClearError = vm::clearMessages,
                            )
                        }

                        composable("nursery_submitted") {
                            NurserySubmittedScreen(
                                onContinue = { navigateToDest(Dest.NurseryHome) },
                            )
                        }

                        composable("marketplace") {
                            GuestMarketplaceScreen(
                                isOnline = isOnline,
                                isLoading = state.listingsLoading,
                                errorMessage = state.listingsError,
                                listings = state.listings,
                                nurseries = state.nurseries,
                                onLoad = vm::loadMarketplace,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable("farmer_home") {
                            FarmerShell(
                                sessionState = state,
                                isOnline = isOnline,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onToggleBiometric = vm::setBiometricEnabled,
                                onTriggerBiometricUnlock = ::triggerBiometric,
                                onDismissSuccessBanner = vm::dismissSuccessBanner,
                                onSignOut = {
                                    vm.logout()
                                    navigateToDest(Dest.Welcome)
                                },
                            )
                        }

                        composable("nursery_home") {
                            NurseryShell(
                                sessionState = state,
                                isOnline = isOnline,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onToggleBiometric = vm::setBiometricEnabled,
                                onTriggerBiometricUnlock = ::triggerBiometric,
                                onDismissSuccessBanner = vm::dismissSuccessBanner,
                                onSignOut = {
                                    vm.logout()
                                    navigateToDest(Dest.Welcome)
                                },
                            )
                        }

                        composable("unsupported") {
                            UnsupportedRoleScreen(
                                role = state.role.orEmpty(),
                                onSignOut = {
                                    vm.logout()
                                    navigateToDest(Dest.Welcome)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
