package com.hitbosss.presentation.feature.auth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.feature.profile.CompleteProfileScreen
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.leaveMainTo

/**
 * Acceso (crear cuenta o iniciar sesión, entrar, crear cuenta, recuperar contraseña y crear una nueva con el enlace del
 * correo) y la ficha de competición.
 */
fun NavGraphBuilder.authGraph(navController: NavController) {
    /** Tras entrar: el acceso sale de la pila. */
    fun goAuthedTo(route: Any) {
        navController.navigate(route) { popUpTo<Routes.Access> { inclusive = true } }
    }

    composable<Routes.Access> {
        AccessRoute(
            // Un doble toque no apila la pantalla dos veces.
            onSignUp = { navController.navigate(Routes.SignUp) { launchSingleTop = true } },
            onSignIn = { navController.navigate(Routes.SignIn()) { launchSingleTop = true } },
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
            onRecoverPassword = { email ->
                navController.navigate(Routes.RecoverPassword(email)) { launchSingleTop = true }
            },
            onCreateAccount = { navController.openSignUpInsteadOfSignIn() },
        )
    }

    composable<Routes.SignUp> {
        SignUpRoute(
            onBack = { navController.popBackStack() },
            onOpenApp = { goAuthedTo(Routes.RankingTab) },
            onOpenCompleteProfile = { goAuthedTo(Routes.CompleteProfile) },
            onSignIn = { navController.openSignInInsteadOfSignUp() },
        )
    }

    composable<Routes.RecoverPassword> {
        RecoverPasswordRoute(onBack = { navController.popBackStack() })
    }

    composable<Routes.NewPassword> {
        NewPasswordRoute(
            onBack = { navController.popBackStack() },
            onPasswordChanged = { email -> navController.openSignInAfterPasswordChange(email) },
            onRequestNewLink = { navController.openRecoverPasswordForNewLink() },
        )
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

/** LOG-02: «Crear cuenta» del pie sustituye a Iniciar sesión en la pila (atrás vuelve a Acceso). */
internal fun NavController.openSignUpInsteadOfSignIn() {
    navigate(Routes.SignUp) {
        popUpTo<Routes.SignIn> { inclusive = true }
        launchSingleTop = true
    }
}

/** LOG-05: «Iniciar sesión» del pie sustituye a Crear cuenta en la pila (atrás vuelve a Acceso). */
internal fun NavController.openSignInInsteadOfSignUp() {
    navigate(Routes.SignIn()) {
        popUpTo<Routes.SignUp> { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * LOG-08.10: tras cambiar la contraseña, Iniciar sesión con el aviso «Contraseña cambiada» encima, el correo de la cuenta
 * ([email]) escrito y Acceso debajo. Lo de antes sale de la pila (también la app, si el enlace se abrió con la sesión de
 * esa cuenta: ya está cerrada).
 */
internal fun NavController.openSignInAfterPasswordChange(email: String) {
    leaveMainTo(Routes.Access())
    navigate(Routes.SignIn(passwordChanged = true, email = email))
}

/** «Pedir otro enlace» (enlace caducado): «Confirma tu correo» en lugar de «Crea una nueva contraseña». */
internal fun NavController.openRecoverPasswordForNewLink() {
    navigate(Routes.RecoverPassword()) { popUpTo<Routes.NewPassword> { inclusive = true } }
}
