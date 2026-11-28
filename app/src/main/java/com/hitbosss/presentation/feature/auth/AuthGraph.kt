package com.hitbosss.presentation.feature.auth

import androidx.activity.compose.BackHandler
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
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

    composable<Routes.SignIn> { entry ->
        val navigation = navController.signInNavigation(entry)
        // Encima de la app, el atrás del sistema tampoco puede destapar la app sin sesión.
        BackHandler(enabled = navigation.overApp, onBack = navigation::back)
        SignInRoute(
            onBack = navigation::back,
            onOpenApp = navigation::openApp,
            onReturnToApp = navigation::returnToApp,
            onOpenCompleteProfile = navigation::openCompleteProfile,
            onRecoverPassword = { email ->
                navController.navigate(Routes.RecoverPassword(email)) { launchSingleTop = true }
            },
            onCreateAccount = navigation::createAccount,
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
        ProfileSetupRoute(
            // Atrás en el primer paso o sin aceptar los términos (como la 3.x: la ficha se va de la pila).
            onLeave = {
                navController.navigate(Routes.Access()) { popUpTo<Routes.CompleteProfile> { inclusive = true } }
            },
            onRegistered = {
                navController.navigate(Routes.RankingTab) { popUpTo<Routes.CompleteProfile> { inclusive = true } }
            },
        )
    }
}

/** LOG-02: «Crear cuenta» del pie sustituye a Iniciar sesión en la pila (atrás vuelve a Acceso). */
internal fun NavController.openSignUpInsteadOfSignIn() {
    navigate(Routes.SignUp) {
        popUpTo<Routes.SignIn> { inclusive = true }
        launchSingleTop = true
    }
}

/** La navegación de Iniciar sesión según cómo se abrió ([entry]). */
internal fun NavController.signInNavigation(entry: NavBackStackEntry) =
    SignInNavigation(this, overApp = entry.toRoute<Routes.SignIn>().returnUid.isNotEmpty())

/**
 * Adónde lleva cada salida de Iniciar sesión. [overApp]: abierta encima de la app por la sesión caducada (10.3); la app
 * sigue debajo hasta saber con qué cuenta se entra, y salir sin esa cuenta limpia la pila (nunca se vuelve a la app sin
 * sesión ni se deja la de otra cuenta debajo). Si no, como siempre: Acceso debajo.
 */
internal class SignInNavigation(private val nav: NavController, val overApp: Boolean) {
    /** Flecha atrás: a Acceso. */
    fun back() {
        if (overApp) nav.leaveMainTo(Routes.Access()) else nav.popBackStack()
    }

    /** Dentro (otra cuenta, o sin pantalla a la que volver): Ranking con la pila limpia. */
    fun openApp() = enter(Routes.RankingTab)

    /** Dentro con la misma cuenta: de vuelta a donde estaba. */
    fun returnToApp() = nav.returnToAppAfterExpiry()

    fun openCompleteProfile() = enter(Routes.CompleteProfile)

    /** «Crear cuenta» del pie. */
    fun createAccount() {
        if (overApp) nav.openSignUpLeavingApp() else nav.openSignUpInsteadOfSignIn()
    }

    private fun enter(route: Any) {
        if (overApp) nav.leaveMainTo(route) else nav.navigate(route) { popUpTo<Routes.Access> { inclusive = true } }
    }
}

/**
 * 10.4: de vuelta a la pantalla donde estaba cuando caducó la sesión (sigue debajo de Iniciar sesión). Lo que se abrió
 * encima de Iniciar sesión (recuperar contraseña) ya no está: se entra desde Iniciar sesión.
 */
internal fun NavController.returnToAppAfterExpiry() {
    popBackStack<Routes.SignIn>(inclusive = true)
}

/** «Crear cuenta» con la app debajo (sesión caducada): la app sale de la pila y atrás vuelve a Acceso. */
internal fun NavController.openSignUpLeavingApp() {
    leaveMainTo(Routes.Access())
    navigate(Routes.SignUp)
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
