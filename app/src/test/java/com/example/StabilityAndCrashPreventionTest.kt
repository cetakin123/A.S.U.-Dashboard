package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.AndeeRuntime
import com.example.core.OrbCharacter
import com.example.core.OrbMood
import com.example.core.ScreenControlOverlayState
import com.example.data.SettingsBackupCodec
import com.example.ui.components.MiniCyberVisorBadge
import com.example.ui.theme.AndeeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StabilityAndCrashPreventionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `mini cyber visor badge renders safely at zero dp and low ram mode across active moods`() {
        composeRule.setContent {
            AndeeTheme(darkTheme = true) {
                MiniCyberVisorBadge(
                    character = OrbCharacter.CLASSIC_CYAN,
                    mood = OrbMood.EXECUTING,
                    isListening = true,
                    isSpeaking = true,
                    voiceRms = 0.8f,
                    size = 0.dp,
                    lowRamMode = true
                )
                MiniCyberVisorBadge(
                    character = OrbCharacter.FROST_CORE,
                    mood = OrbMood.THINKING,
                    isListening = false,
                    isSpeaking = false,
                    voiceRms = 0f,
                    size = 48.dp,
                    lowRamMode = false
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `screen control overlay recording skill state preserves step counts cleanly`() {
        val state = ScreenControlOverlayState.RecordingSkill(
            agentName = "A.S.U",
            recordedCount = 4,
            latestStepText = "Ketuk 'Maps'",
            targetApp = "Maps"
        )
        assertEquals(4, state.recordedCount)
        assertTrue(state.latestStepText.contains("Maps"))
    }

    @Test
    fun `runtime initialization and settings backup codec handle invalid input without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AndeeRuntime.ensureInitialized(context)

        val badJsonResult = SettingsBackupCodec.decodeFromJson("{not valid json")
        assertTrue(badJsonResult.isFailure)
    }
}
