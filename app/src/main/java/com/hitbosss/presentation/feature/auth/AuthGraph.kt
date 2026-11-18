package com.hitbosss.presentation.feature.auth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.feature.profile.CompleteProfileScreen
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Acceso (bienvenida, entrar, crear cuenta, recuperar contraseña) y la ficha de competición. */
fun NavGraphBuilder.authGraph(navController: NavController) {
    /** Tras entrar: el acceso sale de la pila. */
    fun goAuthedTo(route: Any) {
        navController.navigate(route) { popUpTo<Routes.Welcome> { inclusive = true } }
    }

    composable<Routes.Welcome> {
        LegacyScreen(edgeToEdge = true) {
            WelcomeScreen(
                onSignIn = { navController.navigate(Routes.SignIn) },
                onSignUp = { navController.navigate(Routes.SignUp) },
            )
        }
    }

    composable<Routes.SignIn> {
        LegacyScreen {
            SignInScreen(
                onBack = { navController.popBackStack() },
                onRecoverPassword = { navController.navigate(Routes.RecoverPassword) },
                onGoToMain = { goAuthedTo(Routes.RankingTab) },
                onGoToCompleteProfile = { goAuthedTo(Routes.CompleteProfile) },
            )
        }
    }

    composable<Routes.SignUp> {
        LegacyScreen {
            SignUpScreen(
                onBack = { navController.popBackStack() },
                onGoToMain = { goAuthedTo(Routes.RankingTab) },
                onGoToCompleteProfile = { goAuthedTo(Routes.CompleteProfile) },
            )
        }
    }

    composable<Routes.RecoverPassword> {
        LegacyScreen { RecoverPasswordScreen(onBack = { navController.popBackStack() }) }
    }

    composable<Routes.CompleteProfile> {
        LegacyScreen {
            CompleteProfileScreen(
                onRegistered = {
                    navController.navigate(Routes.RankingTab) { popUpTo<Routes.CompleteProfile> { inclusive = true } }
                },
                onCancel = {
                    navController.navigate(Routes.Welcome) { popUpTo<Routes.CompleteProfile> { inclusive = true } }
                },
            )
        }
    }
}
