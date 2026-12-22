package exhale.redesign.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TransitionPlannerTest {

    @Test
    fun fullAlbumPlaybackKeepsOriginalTransitions() {
        val outTrack = AudioMeasuredAnalysis(
            integratedLufs = -14.0,
            truePeakDbTp = -1.2,
            bpm = 120.0,
            musicalKey = "C minor"
        )
        val inTrack = outTrack.copy(bpm = 122.0)

        val plan = TransitionPlanner.plan(outTrack, inTrack, isFullAlbumPlayback = true)
        assertEquals(TransitionStrategy.CLEAN_CUT, plan.strategy)
        assertEquals(0, plan.recommendedDurationSeconds)
        assertFalse(plan.suggestsBridgeTracks)
    }

    @Test
    fun overlappingLeadVocalsNeverMixDirectly() {
        val outTrack = AudioMeasuredAnalysis(
            integratedLufs = -12.0,
            truePeakDbTp = -1.0,
            bpm = 100.0,
            musicalKey = "A minor",
            hasLeadVocalAtOutro = true
        )
        val inTrack = AudioMeasuredAnalysis(
            integratedLufs = -12.5,
            truePeakDbTp = -1.0,
            bpm = 102.0,
            musicalKey = "A minor",
            hasLeadVocalAtIntro = true
        )

        val plan = TransitionPlanner.plan(outTrack, inTrack)
        assertEquals(TransitionStrategy.CLEAN_CUT, plan.strategy)
        assertFalse(plan.isCompatibleDirectMix)
        assertTrue(plan.suggestsBridgeTracks)
    }

    @Test
    fun incompatibleTemposSuggestBridgeTracksInsteadOfForcing() {
        // Caso ilustrativo Adele (balada lenta) -> Maluma (ritmo urbano rápido)
        val slowBallad = AudioMeasuredAnalysis(
            integratedLufs = -13.5,
            truePeakDbTp = -1.1,
            bpm = 68.0,
            musicalKey = "G minor"
        )
        val upbeatTrack = AudioMeasuredAnalysis(
            integratedLufs = -9.5,
            truePeakDbTp = -1.0,
            bpm = 102.0,
            musicalKey = "C# minor"
        )

        val plan = TransitionPlanner.plan(slowBallad, upbeatTrack)
        assertEquals(TransitionStrategy.CLEAN_CUT, plan.strategy)
        assertFalse(plan.isCompatibleDirectMix)
        assertTrue(plan.suggestsBridgeTracks)
        assertTrue(plan.suggestedBridgeCount in 1..3)
    }

    @Test
    fun lowBeatConfidenceShowsManualWarning() {
        val liveRecording = AudioMeasuredAnalysis(
            integratedLufs = -15.0,
            truePeakDbTp = -1.5,
            bpm = 96.0,
            musicalKey = null,
            beatDetectionConfidence = 0.35
        )
        val nextTrack = AudioMeasuredAnalysis(
            integratedLufs = -14.0,
            truePeakDbTp = -1.2,
            bpm = 98.0,
            musicalKey = "D major",
            beatDetectionConfidence = 0.9
        )

        val plan = TransitionPlanner.plan(liveRecording, nextTrack)
        assertNotNull(plan.unreliableAnalysisWarning)
    }
}
