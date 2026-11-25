package com.hitbosss.domain.model

/**
 * Recorridos de bienvenida (coach-marks, login.md TUT; B16): cada uno sale **una vez** en este móvil, la primera vez que
 * se llega a su pantalla con sesión, y se puede saltar. Lo que enseña cada paso lo pone la presentación.
 */
enum class Tutorial {
    /** TUT-01: al entrar en el Ranking. */
    Ranking,

    /** TUT-02: al abrir tu Perfil. */
    Profile,

    /** TUT-03: al abrir Ver Hit. */
    Hit,
}
