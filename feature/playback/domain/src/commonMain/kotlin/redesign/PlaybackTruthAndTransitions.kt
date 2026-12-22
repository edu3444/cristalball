package exhale.redesign.playback

import kotlin.math.abs

/**
 * Fase 3 — Modo de reproducción honesto.
 */
enum class PlaybackProcessingMode {
    /** Sin procesado añadido; permite salida bit-perfect cuando el hardware lo soporta. */
    ORIGINAL,

    /** Con ecualización, normalización o efectos elegidos por el usuario. */
    PERSONALIZED
}

/**
 * Tres capas separadas de información real de audio:
 * 1) Metadatos del archivo, 2) Datos técnicos, 3) Análisis medido.
 */
data class AudioFileMetadata(
    val title: String?,
    val artist: String?,
    val album: String?
)

data class AudioTechnicalInfo(
    val format: String,
    val sampleRateHz: Int,
    val bitDepth: Int?,
    val channels: Int
)

data class AudioMeasuredAnalysis(
    /** Sonoridad integrada en LUFS (medida estándar de volumen percibido). */
    val integratedLufs: Double?,
    /** Pico verdadero en dBTP; valores <= -1.0 evitan saturación digital. */
    val truePeakDbTp: Double?,
    val bpm: Double?,
    val musicalKey: String?,
    /** Confianza entre 0.0 y 1.0; baja en directos, intros sin percusión o tempos variables. */
    val beatDetectionConfidence: Double = 1.0,
    /** Energía normalizada entre 0.0 y 1.0. */
    val energy: Double? = null,
    val hasLeadVocalAtIntro: Boolean = false,
    val hasLeadVocalAtOutro: Boolean = false
)

/**
 * Modelo del panel «Qué está sonando en realidad».
 */
data class NowPlayingTruthInfo(
    val sourceLabel: String,
    val metadata: AudioFileMetadata,
    val technical: AudioTechnicalInfo,
    val measured: AudioMeasuredAnalysis?,
    val processingMode: PlaybackProcessingMode,
    val activeProcessingSteps: List<String>,
    val isBitPerfectCapable: Boolean,
    val effectiveOutputDevice: String?
) {
    /** Una conversión de formato nunca recupera la calidad perdida. */
    val qualityDisclaimer: String
        get() = "Una conversión de formato no recupera información de audio perdida."
}

/**
 * Fase 4 — Estrategias de transición por pareja de canciones.
 */
enum class TransitionStrategy {
    /** Paso limpio sin solapar voces ni deformar el ritmo. */
    CLEAN_CUT,
    /** Fundido gradual sencillo. */
    CROSSFADE,
    /** Enlace aprovechando partes instrumentales. */
    INSTRUMENTAL_BRIDGE,
    /** Sincronización por frases musicales. */
    PHRASE_SYNC,
    /** Ajuste moderado de tempo (nunca para forzar encajes incompatibles). */
    MODERATE_TEMPO_MATCH,
    /** Efectos discretos (filtro, eco o reverberación suave). */
    SUBTLE_EFFECT
}

data class TransitionPlan(
    val strategy: TransitionStrategy,
    val recommendedDurationSeconds: Int,
    val isCompatibleDirectMix: Boolean,
    val suggestsBridgeTracks: Boolean,
    val suggestedBridgeCount: Int,
    val unreliableAnalysisWarning: String?,
    val explanation: String
)

/**
 * Planificador de transiciones honesto.
 * Regla estricta: prohibido superponer dos voces principales o deformar una interpretación.
 */
object TransitionPlanner {

    fun plan(
        outgoing: AudioMeasuredAnalysis?,
        incoming: AudioMeasuredAnalysis?,
        isFullAlbumPlayback: Boolean = false
    ): TransitionPlan {
        if (isFullAlbumPlayback) {
            return TransitionPlan(
                strategy = TransitionStrategy.CLEAN_CUT,
                recommendedDurationSeconds = 0,
                isCompatibleDirectMix = true,
                suggestsBridgeTracks = false,
                suggestedBridgeCount = 0,
                unreliableAnalysisWarning = null,
                explanation = "Reproducción de álbum completo: se respetan las transiciones originales."
            )
        }

        if (outgoing == null || incoming == null) {
            return TransitionPlan(
                strategy = TransitionStrategy.CROSSFADE,
                recommendedDurationSeconds = 2,
                isCompatibleDirectMix = false,
                suggestsBridgeTracks = false,
                suggestedBridgeCount = 0,
                unreliableAnalysisWarning = "Falta análisis de audio; puedes ajustar la transición manualmente.",
                explanation = "Fundido breve por seguridad al no contar con análisis completo."
            )
        }

        val lowConfidence =
            outgoing.beatDetectionConfidence < 0.6 || incoming.beatDetectionConfidence < 0.6
        val warning = if (lowConfidence) {
            "La detección de ritmo es poco fiable (posible directo o tempo variable). Se recomienda revisión manual."
        } else {
            null
        }

        // Prohibido superponer dos voces principales
        if (outgoing.hasLeadVocalAtOutro && incoming.hasLeadVocalAtIntro) {
            return TransitionPlan(
                strategy = TransitionStrategy.CLEAN_CUT,
                recommendedDurationSeconds = 1,
                isCompatibleDirectMix = false,
                suggestsBridgeTracks = true,
                suggestedBridgeCount = 1,
                unreliableAnalysisWarning = warning,
                explanation = "Paso limpio: ambas pistas tienen voz principal en el cruce y no deben superponerse."
            )
        }

        val outBpm = outgoing.bpm
        val inBpm = incoming.bpm
        if (outBpm != null && inBpm != null) {
            val bpmDiff = abs(outBpm - inBpm)
            if (bpmDiff > 18.0) {
                // Caso Adele -> Maluma: no forzar la mezcla
                return TransitionPlan(
                    strategy = TransitionStrategy.CLEAN_CUT,
                    recommendedDurationSeconds = 2,
                    isCompatibleDirectMix = false,
                    suggestsBridgeTracks = true,
                    suggestedBridgeCount = if (bpmDiff > 30.0) 3 else 2,
                    unreliableAnalysisWarning = warning,
                    explanation = "Tempos muy distintos (${outBpm.toInt()} vs ${inBpm.toInt()} BPM): conviene una transición breve o 1–3 canciones puente."
                )
            }
            if (bpmDiff <= 6.0 && !lowConfidence) {
                return TransitionPlan(
                    strategy = TransitionStrategy.PHRASE_SYNC,
                    recommendedDurationSeconds = 8,
                    isCompatibleDirectMix = true,
                    suggestsBridgeTracks = false,
                    suggestedBridgeCount = 0,
                    unreliableAnalysisWarning = null,
                    explanation = "Ritmos cercanos (${outBpm.toInt()} y ${inBpm.toInt()} BPM): sincronización por frases musicales."
                )
            }
            if (bpmDiff <= 18.0 && !lowConfidence) {
                return TransitionPlan(
                    strategy = TransitionStrategy.MODERATE_TEMPO_MATCH,
                    recommendedDurationSeconds = 6,
                    isCompatibleDirectMix = true,
                    suggestsBridgeTracks = false,
                    suggestedBridgeCount = 0,
                    unreliableAnalysisWarning = null,
                    explanation = "Ajuste moderado de tempo sin deformar la interpretación."
                )
            }
        }

        return TransitionPlan(
            strategy = TransitionStrategy.INSTRUMENTAL_BRIDGE,
            recommendedDurationSeconds = 4,
            isCompatibleDirectMix = true,
            suggestsBridgeTracks = false,
            suggestedBridgeCount = 0,
            unreliableAnalysisWarning = warning,
            explanation = "Enlace instrumental suave para mantener el flujo entre ambas canciones."
        )
    }
}
