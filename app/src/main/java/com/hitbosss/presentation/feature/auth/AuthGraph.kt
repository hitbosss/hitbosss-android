package com.hitbosss.presentation.feature.auth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.feature.profile.CompleteProfileScreen
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Acceso (crear cuenta o iniciar sesión, entrar, crear cuenta, recuperar contraseña) y la ficha de competición. */
fun NavGraphBuilder.authGraph(navController: NavController) {
    /** Tras entrar: el acceso sale de la pila. */
    fun goAuthedTo(route: Any) {
        navController.navigate(route) { popUpTo<Routes.Access> { inclusive = true } }
    }

    composable<Routes.Access> {
        AccessRoute(
            // Un doble toque no apila la pantalla dos veces.
            onSignUp = { navController.navigate(Routes.SignUp) { launchSingleTop = true } },
            onSignIn = { navController.navigate(Routes.SignIn) { launchSingleTop = true } },
            // Como desde el splash: la actualización obligatoria queda sola en la pila (atrás cierra la app).
            onForceUpdate = {
                navController.navigate(Routes.ForceUpdate) { popUpTo<Routes.Access> { inclusive = true } }
            },
        )
    }

    composable<Routes.SignIn> {
        SignInRoute(
            onBack = { navController.popBackStack() },
            onOpenApp = { goAuthedTo(Routes.RankingTab) },
            onOpenCompleteProfile = { goAuthedTo(Routes.CompleteProfile) },
            onRecoverPassword = { navController.navigate(Routes.RecoverPassword) { launchSingleTop = true } },
            // LOG-02: «Crear cuenta» sustituye a Iniciar sesión en la pila (atrás vuelve a Acceso).
            onCreateAccount = {
                navController.navigate(Routes.SignUp) {
                    popUpTo<Routes.SignIn> { inclusive = true }
                    launchSingleTop = true
                }
            },
        )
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
                    navController.navigate(Routes.Access()) { popUpTo<Routes.CompleteProfile> { inclusive = true } }
                },
            )
        }
    }
}
