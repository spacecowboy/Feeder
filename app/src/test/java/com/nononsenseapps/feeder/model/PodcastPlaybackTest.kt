package com.nononsenseapps.feeder.model

import android.app.Application
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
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
class PodcastPlaybackTest {
    private val application = mockk<Application>(relaxed = true)
    private val service = mockk<PodcastPlaybackService>(relaxed = true)
    private val player = mockk<Player>(relaxed = true)

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        mockkStatic(ContextCompat::class, Uri::class)
        every { ContextCompat.startForegroundService(application, any()) } returns mockk()
        every { Uri.parse(any()) } returns mockk<Uri> { every { lastPathSegment } returns "episode.mp3" }
        every { application.getString(any()) } returns "Playback failed"
        var loadedItem: MediaItem? = null
        every { player.currentMediaItem } answers { loadedItem }
        every { player.setMediaItem(any(), any<Long>()) } answers { loadedItem = firstArg() }
        every { player.clearMediaItems() } answers { loadedItem = null }
        every { player.playbackState } returns Player.STATE_READY
        every { player.playWhenReady } returns true
        every { player.duration } returns 180_000
        every { player.currentPosition } returns 30_000
        every { player.playerError } returns null
        every { player.isCurrentMediaItemSeekable } returns true
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `service consumed only the latest request and stop cancelled pending preparation`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("https://example.com/a.mp3")
            holder.playLink("https://example.com/b.mp3")
            holder.attach(service, player)
            holder.prepare()
            verify(exactly = 1) { player.setMediaItem(match { it.mediaId.endsWith("b.mp3") }, 0L) }
            holder.prepare()
            verify(exactly = 1) { player.setMediaItem(any(), any<Long>()) }
            holder.playLink("https://example.com/c.mp3")
            holder.stop()
            holder.prepare()
            assertFalse(holder.playerState.value.isVisible)
            verify(exactly = 1) { player.setMediaItem(any(), any<Long>()) }
            verify { service.stopSelf() }
        }

    @Test
    fun `native media controls updated UI and retry prepared the existing player`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("https://example.com/a.mp3")
            holder.attach(service, player)
            holder.prepare()
            runCurrent()
            assertTrue(holder.playerState.value.isPlaying)
            assertEquals(30_000, holder.playerState.value.positionMillis)
            every { player.playWhenReady } returns false
            advanceTimeBy(500)
            runCurrent()
            assertFalse(holder.playerState.value.isPlaying)
            every { player.playerError } returns PlaybackException("network", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
            every { player.currentPosition } returns 0
            advanceTimeBy(500)
            runCurrent()
            assertNotNull(holder.playerState.value.errorMessage)
            assertEquals(30_000, holder.playerState.value.positionMillis)
            every { player.playbackState } returns Player.STATE_IDLE
            holder.play()
            verify(exactly = 2) { player.prepare() }
        }

    @Test
    fun `stale service destruction did not detach replacement player`() =
        runTest {
            val holder = PodcastPlayerStateHolder(application, backgroundScope)
            holder.playLink("https://example.com/a.mp3")
            val oldService = mockk<PodcastPlaybackService>(relaxed = true)
            holder.attach(oldService, mockk(relaxed = true))
            holder.attach(service, player)
            holder.prepare()
            holder.detach(oldService)
            holder.pause()
            verify { player.pause() }
        }
}
