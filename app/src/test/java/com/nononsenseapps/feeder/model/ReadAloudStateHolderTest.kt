package com.nononsenseapps.feeder.model

import android.content.Context
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.spyk
import io.mockk.unmockkAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReadAloudStateHolderTest {
    private val context = mockk<Context>()
    private val service = mockk<ReadAloudService>(relaxed = true)
    private val listener = slot<Player.Listener>()
    private val detectLanguageUsed = mutableListOf<Boolean>()
    private var detectLanguageSetting = true

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkStatic(ContextCompat::class)
        every { ContextCompat.startForegroundService(any(), any()) } just Runs
        every { context.getString(any()) } returns "Playback failed"
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun holder(scope: CoroutineScope): TTSStateHolder {
        val holder = spyk(TTSStateHolder(context, scope) { detectLanguageSetting })
        every { holder.tts(any(), capture(detectLanguageUsed), any(), any(), any(), any()) } answers { callOriginal() }
        val player = mockk<ExoPlayer>(relaxed = true)
        every { player.addListener(capture(listener)) } just Runs
        holder.attach(service, player)
        return holder
    }

    private fun failPlayback() {
        listener.captured.onPlayerError(PlaybackException("Unable to play", null, PlaybackException.ERROR_CODE_DECODING_FAILED))
    }

    @Test
    fun `resuming after an error used the current Detect language setting`() =
        runTest {
            val holder = holder(backgroundScope)
            holder.tts(listOf(AnnotatedString("Ein Artikel auf Deutsch.")), useDetectLanguage = detectLanguageSetting, articleId = 1)
            runCurrent()
            failPlayback()

            detectLanguageSetting = false
            assertTrue(holder.resumeIfPausedOn(1))
            runCurrent()
            failPlayback()

            detectLanguageSetting = true
            assertTrue(holder.resumeIfPausedOn(1))
            runCurrent()

            assertEquals(listOf(true, false, true), detectLanguageUsed)
        }

    @Test
    fun `setting the language used the current Detect language setting`() =
        runTest {
            detectLanguageSetting = false
            val holder = holder(backgroundScope)
            holder.tts(listOf(AnnotatedString("Ein Artikel auf Deutsch.")), useDetectLanguage = detectLanguageSetting, articleId = 1)
            runCurrent()

            detectLanguageSetting = true
            holder.setLanguage(AppSetting)
            runCurrent()

            detectLanguageSetting = false
            holder.setLanguage(ForcedLocale(Locale.GERMAN))
            runCurrent()

            assertEquals(listOf(false, true, false), detectLanguageUsed)
        }
}
