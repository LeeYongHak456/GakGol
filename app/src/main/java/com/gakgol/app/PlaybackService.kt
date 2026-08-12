package com.gakgol.app

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * 백그라운드/잠금화면/차량 블루투스 재생을 담당.
 * 한 곡이 끝나면(STATE_ENDED) 빈도 가중으로 다음 곡을 자동 재생한다.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    val current = player.currentMediaItem?.mediaId
                    if (current != null) Library.recordPlay(current)
                    val next = Library.pickNext(current)
                    if (next != null) {
                        player.setMediaItem(Library.toMediaItem(next))
                        player.prepare()
                        player.play()
                    }
                }
            }
        })
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
