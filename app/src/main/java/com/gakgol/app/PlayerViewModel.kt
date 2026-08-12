package com.gakgol.app

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.gakgol.app.data.Track

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    var controller by mutableStateOf<MediaController?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var currentTitle by mutableStateOf<String?>(null)
        private set
    var currentUri by mutableStateOf<String?>(null)
        private set
    var currentLevel by mutableStateOf(1)
        private set

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    updateFrom(mediaItem)
                }
            })
            updateFrom(c.currentMediaItem)
            isPlaying = c.isPlaying
        }, ContextCompat.getMainExecutor(app))
    }

    private fun updateFrom(item: MediaItem?) {
        currentUri = item?.mediaId
        currentTitle = item?.mediaMetadata?.title?.toString()
        currentLevel = Library.tracks.value.firstOrNull { it.uri == currentUri }?.level ?: 1
    }

    fun playTrack(t: Track) {
        val c = controller ?: return
        c.setMediaItem(Library.toMediaItem(t)); c.prepare(); c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.currentMediaItem == null) {
                val n = Library.pickNext(null) ?: return
                c.setMediaItem(Library.toMediaItem(n)); c.prepare()
            }
            c.play()
        }
    }

    fun next() {
        val c = controller ?: return
        val n = Library.pickNext(currentUri) ?: return
        c.setMediaItem(Library.toMediaItem(n)); c.prepare(); c.play()
    }

    fun rate(action: String) {
        val u = currentUri ?: return
        Library.rate(u, action)
        next()
    }

    fun archiveCurrent() {
        val u = currentUri ?: return
        Library.setArchived(u, true)
        next()
    }

    override fun onCleared() {
        controller?.release()
        controller = null
    }
}
