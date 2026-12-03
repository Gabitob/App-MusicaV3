package com.example.appmusicav3.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsExposePreferencesTimerRescanEqualizerAndClassicTheme() {
        val savedDuration = mutableStateOf<Pair<Int, Boolean>?>(null)
        val keepScreenOn = mutableStateOf(false)
        val selectedTimer = mutableStateOf(30)
        val timerRemaining = mutableStateOf(0L)
        val startedTimer = mutableStateOf(0)
        val cancelledTimer = mutableStateOf(false)
        val rescans = mutableStateOf(0)
        val equalizerRequests = mutableStateOf(0)
        val dismissed = mutableStateOf(false)

        composeRule.setContent {
            MaterialTheme {
                SettingsDialog(
                    minimumDurationSeconds = 30,
                    isMinimumDurationEnabled = true,
                    keepScreenOn = keepScreenOn.value,
                    sleepTimerDurationMinutes = selectedTimer.value,
                    sleepTimerRemainingMs = timerRemaining.value,
                    onMinimumDurationChange = { seconds, enabled -> savedDuration.value = seconds to enabled },
                    onKeepScreenOnChange = { keepScreenOn.value = it },
                    onSleepTimerDurationChange = { selectedTimer.value = it },
                    onStartSleepTimer = {
                        startedTimer.value = it
                        timerRemaining.value = it * 60_000L
                    },
                    onCancelSleepTimer = {
                        cancelledTimer.value = true
                        timerRemaining.value = 0L
                    },
                    onRescanLibrary = { rescans.value += 1 },
                    onOpenEqualizer = { equalizerRequests.value += 1 },
                    onDismiss = { dismissed.value = true }
                )
            }
        }

        composeRule.onNodeWithTag("duration-filter-toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("duration-filter-toggle").assertIsOff()
        composeRule.onNodeWithText("45").performScrollTo().performClick()
        composeRule.onNodeWithText("Iniciar sleep timer").performScrollTo().performClick()
        composeRule.onNodeWithText("Timer ativo: 45:00 restantes").performScrollTo()
        composeRule.onNodeWithText("Cancelar sleep timer").performScrollTo().performClick()
        composeRule.onNodeWithTag("keep-screen-on-toggle").performScrollTo().performClick()
        composeRule.onNodeWithText("Reescanear Biblioteca").performScrollTo().performClick()
        composeRule.onNodeWithText("Equalizador do sistema").performScrollTo().performClick()
        composeRule.onNodeWithText("Sem anúncios").assertDoesNotExist()
        composeRule.onNodeWithText("Remover anúncios").assertDoesNotExist()
        composeRule.onNodeWithText("Restaurar compra").assertDoesNotExist()
        composeRule.onNodeWithText("Clássico MOTTA · Ativo").performScrollTo()
        composeRule.onNodeWithText("Novos temas em breve").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Salvar").performClick()

        composeRule.runOnIdle {
            assertEquals(30 to false, savedDuration.value)
            assertTrue(keepScreenOn.value)
            assertEquals(45, selectedTimer.value)
            assertEquals(45, startedTimer.value)
            assertTrue(cancelledTimer.value)
            assertEquals(1, rescans.value)
            assertEquals(1, equalizerRequests.value)
            assertTrue(dismissed.value)
        }
    }
}