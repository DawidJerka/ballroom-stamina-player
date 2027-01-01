package com.dawidjerka.staminaplayer.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.dawidjerka.staminaplayer.MainActivity
import com.dawidjerka.staminaplayer.R
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.labelRes
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

@AndroidEntryPoint
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService(), MusicPlayerFactory {
    @Inject lateinit var training: TrainingController

    private val scope = MainScope()
    private var mediaSession: MediaSession? = null
    private var observing = false
    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var openApp: PendingIntent

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.training_channel), NotificationManager.IMPORTANCE_LOW)
        )
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Stamina:Training")
            .apply { setReferenceCounted(false) }
        openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action != null) return START_NOT_STICKY

        // Promote before preparing audio. Intro and breaks deliberately have no playing media.
        showForeground(null)
        training.attach(scope, this)
        if (!observing) {
            observing = true
            scope.launch {
                training.uiState.distinctUntilChangedBy { state ->
                    if (state is TrainingUiState.Running) state.copy(remainingSeconds = 0) else state
                }.collect { state ->
                    when (state) {
                        TrainingUiState.Starting -> Unit
                        is TrainingUiState.Running -> {
                            if (state.paused) releaseWakeLock()
                            else wakeLock.acquire((state.remainingSeconds + 10L) * 1000)
                            showForeground(state)
                        }
                        TrainingUiState.Idle, TrainingUiState.Finished -> {
                            releaseWakeLock()
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun create(playlist: Map<Dance, String>): MusicPlayer {
        val audio = ExoMusicPlayer(applicationContext, playlist)
        // Route system transport controls through the timer, never directly to the audio track.
        val controls = object : ForwardingPlayer(audio.player) {
            override fun play() = training.resume()
            override fun pause() = training.pause()
            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady) play() else pause()
            }
            override fun stop() = training.stop()
            override fun getAvailableCommands(): Player.Commands = Player.Commands.Builder()
                .addAll(Player.COMMAND_PLAY_PAUSE, Player.COMMAND_STOP, Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_GET_METADATA, Player.COMMAND_GET_TIMELINE)
                .build()
            override fun isCommandAvailable(command: Int) = availableCommands.contains(command)
        }
        val session = MediaSession.Builder(this, controls).setSessionActivity(openApp).build()
        mediaSession = session
        addSession(session)
        return object : MusicPlayer by audio {
            override fun release() {
                removeSession(session)
                mediaSession = null
                session.release()
                audio.release()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    // The session's silent phases must not demote the foreground service.
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) = Unit

    private fun showForeground(state: TrainingUiState.Running?) {
        val title = when (val phase = state?.phase) {
            is TrainingPhase.Dancing -> phase.config.dance.labelRes()
            is TrainingPhase.Break -> R.string.break_title
            else -> R.string.get_ready
        }
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(title))
            .setContentText(getString(if (state?.paused == true) R.string.paused else R.string.training_active))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        mediaSession?.let { notification.setStyle(Notification.MediaStyle().setMediaSession(it.platformToken)) }
        val type = when {
            Build.VERSION.SDK_INT >= 34 && !training.hasAudio -> ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            Build.VERSION.SDK_INT >= 29 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else -> 0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification.build(), type)
    }

    private fun releaseWakeLock() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        training.stop()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        training.detach(scope)
        releaseWakeLock()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "training"
        const val NOTIFICATION_ID = 101
    }
}
