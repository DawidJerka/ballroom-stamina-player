package com.dawidjerka.staminaplayer.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.dawidjerka.staminaplayer.model.Dance

class ExoMusicPlayer(context: Context, playlist: Map<Dance, String>) : MusicPlayer {
    private val tracks = playlist.values.distinct()
    private val positions = playlist.mapValues { tracks.indexOf(it.value) }
    internal val player = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(AudioAttributes.DEFAULT, true)
        .setHandleAudioBecomingNoisy(true)
        .build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
            setMediaItems(tracks.map { MediaItem.fromUri(it) })
        }

    private var listener: Player.Listener? = null

    override fun prepare(onError: () -> Unit, onInterrupted: () -> Unit) {
        listener?.let(player::removeListener)
        val callbacks = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = onError()

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                        reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)) {
                    onInterrupted()
                }
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                if (playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                    onInterrupted()
                }
            }
        }
        listener = callbacks
        player.addListener(callbacks)
        player.prepare()
    }

    override fun rewind(dance: Dance, tempo: Float) {
        player.playbackParameters = PlaybackParameters(tempo, 1f)
        player.seekTo(positions.getValue(dance), 0L)
    }

    override fun play() = player.play()
    override fun pause() = player.pause()

    override fun stop() {
        player.pause()
        player.stop()
    }

    override fun release() {
        listener?.let(player::removeListener)
        listener = null
        player.release()
    }
}
