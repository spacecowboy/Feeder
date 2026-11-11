package com.nononsenseapps.feeder.model

import android.app.Application
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PodcastPlayerStateHolderTest {
    private val application = mockk<Application>()
    private val preferences = mockk<SharedPreferences>()
    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val saved = mutableMapOf<String, Int>()
    private val overlay = mockk<SharedPreferences>()
    private val overlayEditor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val overlayValues = mutableMapOf<String, Any>()
    private val service = mockk<PodcastPlaybackService>(relaxed = true)
    private val listener = slot<Player.Listener>()
    private var position = 0L
    private var playbackState = Player.STATE_READY
    private var error: PlaybackException? = null

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkStatic(ContextCompat::class, Uri::class)
        every { ContextCompat.startForegroundService(application, any()) } returns mockk()
        every { Uri.parse(any()) } returns mockk<Uri> { every { lastPathSegment } returns "episode.mp3" }
        every { application.getSharedPreferences("podcast_positions", 0) } returns preferences
        every { application.getString(any()) } returns "Playback failed"
        every { preferences.getInt(any(), any()) } answers { saved[firstArg()] ?: secondArg() }
        every { application.getSharedPreferences("podcast_overlay", 0) } returns overlay
        every { overlay.getString(any(), any()) } answers { overlayValues[firstArg()] as String? ?: secondArg() }
        every { overlay.getInt(any(), any()) } answers { overlayValues[firstArg()] as Int? ?: secondArg() }
        every { overlay.edit() } returns overlayEditor
        every { overlayEditor.putString(any(), any()) } answers {
            overlayValues[firstArg()] = secondArg<String>()
            overlayEditor
        }
        every { overlayEditor.putInt(any(), any()) } answers {
            overlayValues[firstArg()] = secondArg<Int>()
            overlayEditor
        }
        every { overlayEditor.remove(any()) } answers {
            overlayValues.remove(firstArg())
            overlayEditor
        }
        every { preferences.edit() } returns editor
        every { editor.putInt(any(), any()) } answers {
            saved[firstArg()] = secondArg()
            editor
        }
    }

    private fun attach(holder: PodcastPlayerStateHolder): Player {
        val player = mockk<Player>(relaxed = true)
        every { player.addListener(capture(listener)) } answers { }
        var loadedItem: MediaItem? = null
        every { player.currentMediaItem } answers { loadedItem }
        every { player.clearMediaItems() } answers { loadedItem = null }
        every { player.duration } returns 180_000
        every { player.currentPosition } answers { position }
        every { player.playbackState } answers { playbackState }
        every { player.playWhenReady } returns true
        every { player.isCurrentMediaItemSeekable } returns true
        every { player.playerError } answers { error }
        every { player.setMediaItem(any(), any<Long>()) } answers {
            loadedItem = firstArg()
            position = secondArg()
        }
        every { player.seekTo(any<Long>()) } answers { position = firstArg() }
        every { player.prepare() } answers {
            playbackState = Player.STATE_READY
            error = null
        }
        holder.attach(service, player)
        holder.prepare()
        return player
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `restart restored a checkpointed visible episode without autoplay`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            assertFalse(holder.playerState.value.isVisible)
            holder.playLink("episode-a")
            attach(holder)
            position = 42_000
            advanceTimeBy(5_000)
            runCurrent()

            val restarted = PodcastPlayerStateHolder(application, backgroundScope)
            assertTrue(restarted.playerState.value.isVisible)
            assertFalse(restarted.playerState.value.isPlaying)
            assertEquals("episode-a", restarted.playerState.value.audioUrl)
            assertEquals(42_000, restarted.playerState.value.positionMillis)
            verify(exactly = 1) { ContextCompat.startForegroundService(application, any()) }
            val emptyPlayer = mockk<Player>(relaxed = true)
            restarted.attach(service, emptyPlayer)
            restarted.play()
            restarted.prepare()
            verify { emptyPlayer.setMediaItem(any(), 42_000L) }
        }

    @Test
    fun `switching cleared the old restore marker until the new episode had a checkpoint`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("visible_episode")
            attach(holder)
            position = 20_000
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(20_000, PodcastPlayerStateHolder(application, backgroundScope).playerState.value.positionMillis)

            holder.playLink("episode-b")
            assertFalse(PodcastPlayerStateHolder(application, backgroundScope).playerState.value.isVisible)
            holder.playLink("visible_episode")
            assertEquals("visible_episode", PodcastPlayerStateHolder(application, backgroundScope).playerState.value.audioUrl)
        }

    @Test
    fun `network error retained position and retry sought there before preparing`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            val player = attach(holder)
            runCurrent()
            holder.seekTo(65_000)
            error = PlaybackException("network", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
            position = 0
            playbackState = Player.STATE_IDLE
            listener.captured.onEvents(player, mockk())
            assertNotNull(holder.playerState.value.errorMessage)
            assertEquals(65_000, saved["episode-a"])
            holder.play()
            verify { player.seekTo(65_000L) }
            assertEquals(65_000L, position)
            holder.pause()
            assertEquals(65_000, saved["episode-a"])
        }

    @Test
    fun `switching episodes and stale callbacks preserved independent positions`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            val oldPlayer = attach(holder)
            val oldListener = listener.captured
            runCurrent()
            holder.seekTo(12_000)
            holder.playLink("episode-b")
            attach(holder)
            oldListener.onEvents(oldPlayer, mockk())
            runCurrent()
            assertEquals("episode-b", holder.playerState.value.audioUrl)
            assertEquals(0, holder.playerState.value.positionMillis)
            holder.seekTo(24_000)
            holder.playLink("episode-a")
            assertEquals(12_000, holder.playerState.value.positionMillis)
            assertEquals(24_000, saved["episode-b"])
        }

    @Test
    fun `failed switch did not checkpoint the old media item under the new episode`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            val player = attach(holder)
            runCurrent()
            position = 50_000
            every { ContextCompat.startForegroundService(application, any()) } throws IllegalStateException()
            holder.playLink("episode-b")
            listener.captured.onEvents(player, mockk())
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(50_000, saved["episode-a"])
            assertFalse(saved.containsKey("episode-b"))
            assertEquals(0, holder.playerState.value.positionMillis)

            every { ContextCompat.startForegroundService(application, any()) } returns mockk()
            holder.play()
            verify(exactly = 3) { ContextCompat.startForegroundService(application, any()) }
            verify(exactly = 1) { player.play() }
            holder.prepare()
            verify { player.setMediaItem(match { it.mediaId == "episode-b" }, 0L) }
        }

    @Test
    fun `stop dismissed controls without forgetting episode position`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            attach(holder)
            position = 35_000
            holder.stop()
            verifyOrder {
                editor.putInt("episode-a", 35_000)
                editor.commit()
                overlayEditor.remove("visible_episode")
                overlayEditor.commit()
            }
            assertFalse(holder.playerState.value.isVisible)
            val restarted = PodcastPlayerStateHolder(application, backgroundScope)
            assertFalse(restarted.playerState.value.isVisible)
            restarted.playLink("episode-a")
            assertEquals(35_000, restarted.playerState.value.positionMillis)
        }

    @Test
    fun `hiding and showing controls did not change playback`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            val player = attach(holder)
            position = 21_000
            listener.captured.onEvents(player, mockk())
            holder.hideControls()
            assertFalse(holder.playerState.value.isVisible)
            val immediateRestart = PodcastPlayerStateHolder(application, backgroundScope)
            assertTrue(immediateRestart.playerState.value.isVisible)
            assertEquals(21_000, immediateRestart.playerState.value.positionMillis)
            position = 42_000
            advanceTimeBy(5_000)
            runCurrent()
            assertEquals(42_000, saved["episode-a"])
            val restarted = PodcastPlayerStateHolder(application, backgroundScope)
            assertTrue(restarted.playerState.value.isVisible)
            assertFalse(restarted.playerState.value.isPlaying)
            assertEquals(42_000, restarted.playerState.value.positionMillis)
            assertTrue(holder.playerState.value.isPlaying)
            verify(exactly = 0) { player.pause() }
            verify(exactly = 0) { player.stop() }

            every { player.playWhenReady } returns false
            holder.pause()
            holder.showControls()
            assertTrue(holder.playerState.value.isVisible)
            assertTrue(PodcastPlayerStateHolder(application, backgroundScope).playerState.value.isVisible)
            assertFalse(holder.playerState.value.isPlaying)
            verify(exactly = 1) { player.play() }

            holder.hideControls()
            holder.stop()
            holder.showControls()
            assertFalse(holder.playerState.value.isVisible)
        }

    @Test
    fun `completed episodes restarted from zero`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("episode-a")
            val player = attach(holder)
            playbackState = Player.STATE_ENDED
            position = 180_000
            listener.captured.onEvents(player, mockk())
            holder.stop()
            holder.playLink("episode-a")
            assertEquals(0, holder.playerState.value.positionMillis)
        }
}
