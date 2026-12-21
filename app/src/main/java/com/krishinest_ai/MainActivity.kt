package com.krishinest_ai

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.krishinest_ai.data.Dest
import com.krishinest_ai.ui.auth.FarmerRegisterScreen
import com.krishinest_ai.ui.auth.LoginScreen
import com.krishinest_ai.ui.auth.NurseryRegisterScreen
import com.krishinest_ai.ui.auth.NurserySubmittedScreen
import com.krishinest_ai.ui.auth.RoleSelectScreen
import com.krishinest_ai.ui.guest.GuestMarketplaceScreen
import com.krishinest_ai.ui.home.RoleHomeScreen
import com.krishinest_ai.ui.home.UnsupportedRoleScreen
import com.krishinest_ai.ui.onboarding.OnboardingScreen
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.session.SessionViewModel
import com.krishinest_ai.ui.session.localizedContext
import com.krishinest_ai.ui.splash.SplashScreen
import com.krishinest_ai.ui.theme.KrishiNest_AiTheme
import com.krishinest_ai.ui.welcome.WelcomeScreen

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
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

            val baseContext = LocalContext.current
            val localizedCtx = remember(baseContext, state.language) {
                baseContext.localizedContext(state.language)
            }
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

            CompositionLocalProvider(LocalContext provides localizedCtx) {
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
                                onContinueAsGuest = {
                                    navController.navigate("marketplace_guest")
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

                        composable("marketplace_guest") {
                            GuestMarketplaceScreen(
                                isOnline = isOnline,
                                isLoading = state.listingsLoading,
                                errorMessage = state.listingsError,
                                listings = state.listings,
                                nurseries = state.nurseries,
                                isGuest = !state.hasStoredSession,
                                onLoad = vm::loadMarketplace,
                                onBack = { navController.popBackStack() },
                                onSignInClick = {
                                    vm.clearMessages()
                                    navController.navigate("login")
                                },
                            )
                        }

                        composable("farmer_home") {
                            RoleHomeScreen(
                                isNursery = false,
                                email = state.email,
                                displayName = state.displayName,
                                profile = state.profile,
                                profileRefreshing = state.profileRefreshing,
                                successBannerKind = state.successBannerKind,
                                nurseryPendingReview = false,
                                biometricEnabled = state.biometricEnabled,
                                requiresBiometricUnlock = state.requiresBiometricUnlock,
                                currentLanguage = state.language,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onToggleBiometric = vm::setBiometricEnabled,
                                onTriggerBiometricUnlock = ::triggerBiometric,
                                onRefreshProfile = vm::refreshProfile,
                                onDismissSuccessBanner = vm::dismissSuccessBanner,
                                onBrowseMarketplace = { navController.navigate("marketplace_guest") },
                                onSignOut = {
                                    vm.logout()
                                    navigateToDest(Dest.Welcome)
                                },
                            )
                        }

                        composable("nursery_home") {
                            RoleHomeScreen(
                                isNursery = true,
                                email = state.email,
                                displayName = state.displayName,
                                profile = state.profile,
                                profileRefreshing = state.profileRefreshing,
                                successBannerKind = state.successBannerKind,
                                nurseryPendingReview = state.nurseryPendingReview,
                                biometricEnabled = state.biometricEnabled,
                                requiresBiometricUnlock = state.requiresBiometricUnlock,
                                currentLanguage = state.language,
                                isDark = isDark,
                                onSelectLanguage = vm::setLanguage,
                                onToggleTheme = { vm.toggleDarkMode(isDark) },
                                onToggleBiometric = vm::setBiometricEnabled,
                                onTriggerBiometricUnlock = ::triggerBiometric,
                                onRefreshProfile = vm::refreshProfile,
                                onDismissSuccessBanner = vm::dismissSuccessBanner,
                                onBrowseMarketplace = { navController.navigate("marketplace_guest") },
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
