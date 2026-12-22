package exhale.redesign.designsystem

/**
 * Fase 1 & 2 — Modos de experiencia sin perder funciones al cambiar.
 */
enum class ExperienceMode {
    /** Lo esencial para escuchar y organizar cómodamente con una mano. */
    SIMPLE,

    /** Todo el control: análisis detallado, EQ paramétrico y editor de transiciones. */
    ADVANCED
}

/**
 * Temas visuales del rediseño.
 */
enum class ExhaleThemeMode {
    LIGHT,
    DARK,
    AMOLED
}

/**
 * Secciones personalizables de la pantalla Inicio (ocultables y reordenables).
 */
enum class HomeSectionId {
    CONTINUE_LISTENING,
    QUICK_MIXES,
    TRAVEL_MODE_SHORTCUT,
    RECENT_LIBRARIES,
    DISCOVER_SAMPLES,
    LISTENING_STATS
}

/**
 * Preferencias de diseño, accesibilidad y rendimiento visual.
 */
data class ExhaleVisualPreferences(
    val experienceMode: ExperienceMode = ExperienceMode.SIMPLE,
    val themeMode: ExhaleThemeMode = ExhaleThemeMode.AMOLED,
    /** Transparencia regulable entre 0f (opaco) y 1f (máxima transparencia). */
    val glassTransparency: Float = 0.35f,
    /** Permite reducir o desactivar por completo las animaciones. */
    val animationsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    /** Orden visible de las secciones en Inicio. */
    val visibleHomeSections: List<HomeSectionId> = listOf(
        HomeSectionId.CONTINUE_LISTENING,
        HomeSectionId.QUICK_MIXES,
        HomeSectionId.TRAVEL_MODE_SHORTCUT,
        HomeSectionId.RECENT_LIBRARIES
    ),
    /** Etiqueta para mantener transparencia si una pantalla muestra datos simulados. */
    val useDemoDataNotice: Boolean = true
) {
    val backgroundHex: Long
        get() = when (themeMode) {
            ExhaleThemeMode.LIGHT -> 0xFFF8F9FA
            ExhaleThemeMode.DARK -> 0xFF101413
            ExhaleThemeMode.AMOLED -> 0xFF000000
        }
}
