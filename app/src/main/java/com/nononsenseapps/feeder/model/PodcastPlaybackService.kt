package com.nononsenseapps.feeder.model

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.nononsenseapps.feeder.FeederApplication
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.ui.MainActivity
import org.kodein.di.direct
import org.kodein.di.instance

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PodcastPlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val holder: PodcastPlayerStateHolder by lazy { (application as FeederApplication).di.direct.instance() }

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider
                .Builder(this)
                .setNotificationId(NOTIFICATION_ID)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.play_audio)
                .build()
                .apply { setSmallIcon(R.drawable.ic_stat_f) },
        )
        val player =
            ExoPlayer
                .Builder(this)
                .setSeekBackIncrementMs(10_000)
                .setSeekForwardIncrementMs(10_000)
                .setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                        .build(),
                    true,
                ).setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
        val activity = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session =
            MediaSession
                .Builder(
                    this,
                    object : ForwardingPlayer(player) {
                        override fun stop() = holder.stop()
                    },
                ).setSessionActivity(activity)
                .setCallback(
                    object : MediaSession.Callback {
                        override fun onConnect(
                            session: MediaSession,
                            controller: MediaSession.ControllerInfo,
                        ): MediaSession.ConnectionResult {
                            if (!controller.isTrusted) return MediaSession.ConnectionResult.reject()
                            return MediaSession.ConnectionResult
                                .AcceptedResultBuilder(session)
                                .setAvailablePlayerCommands(
                                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                                        .buildUpon()
                                        .remove(Player.COMMAND_SET_MEDIA_ITEM)
                                        .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
                                        .build(),
                                ).build()
                        }
                    },
                ).build()
        holder.attach(this, player)
        addSession(checkNotNull(session))
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (intent?.action == ACTION_PREPARE) {
            // Acknowledge every foreground start, including a request cancelled by Stop.
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL_ID, getString(R.string.play_audio), NotificationManager.IMPORTANCE_LOW))
            startForeground(
                NOTIFICATION_ID,
                NotificationCompat
                    .Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_f)
                    .setContentTitle(getString(R.string.play_audio))
                    .setContentIntent(session?.sessionActivity)
                    .build(),
            )
            holder.prepare()
        }
        super.onStartCommand(intent, flags, startId)
        return START_NOT_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        holder.detach(this)
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PREPARE = "com.nononsenseapps.feeder.PODCAST_PREPARE"
        private const val CHANNEL_ID = "podcast-playback"
        private const val NOTIFICATION_ID = 2402
    }
}
