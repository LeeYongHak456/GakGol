package com.gakgol.app

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.room.Room
import com.gakgol.app.data.AppDatabase
import com.gakgol.app.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 단일 저장소. 서비스(백그라운드 자동재생)와 UI 양쪽에서 같은 상태를 공유한다.
 * 빈도 = Leitner 5단계 가중 셔플 (1단계가 5단계의 약 24배 자주 재생).
 */
object Library {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase

    val weights = mapOf(1 to 24, 2 to 12, 3 to 5, 4 to 2, 5 to 1)

    lateinit var tracks: StateFlow<List<Track>>
        private set

    fun init(context: Context) {
        if (::db.isInitialized) return
        db = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "gakgol.db"
        ).build()
        tracks = db.trackDao().observeAll()
            .stateIn(scope, SharingStarted.Eagerly, emptyList())
    }

    private val audioExt = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac", "opus")

    /** 사용자가 고른 폴더(트리 URI)에서 오디오 파일을 모아 리스트에 추가. 기존 단계는 보존. */
    fun addFromFolder(context: Context, treeUri: Uri, onDone: (Int) -> Unit) {
        scope.launch {
            val root = DocumentFile.fromTreeUri(context.applicationContext, treeUri)
            var added = 0
            val now = System.currentTimeMillis()
            root?.listFiles()?.forEach { f ->
                val name = f.name ?: return@forEach
                val ext = name.substringAfterLast('.', "").lowercase()
                val isAudio = (f.type?.startsWith("audio") == true) || ext in audioExt
                if (f.isFile && isAudio) {
                    val title = name.substringBeforeLast('.')
                    db.trackDao().insertIgnore(
                        Track(uri = f.uri.toString(), title = title, added = now)
                    )
                    added++
                }
            }
            onDone(added)
        }
    }

    fun rate(uri: String, action: String) {
        scope.launch {
            val t = db.trackDao().get(uri) ?: return@launch
            val newLevel = when (action) {
                "more" -> (t.level - 1).coerceAtLeast(1)
                "got" -> (t.level + 1).coerceAtMost(5)
                else -> t.level
            }
            if (newLevel != t.level) db.trackDao().setLevel(uri, newLevel)
            db.trackDao().recordPlay(uri, System.currentTimeMillis())
        }
    }

    fun setLevel(uri: String, level: Int) {
        scope.launch { db.trackDao().setLevel(uri, level.coerceIn(1, 5)) }
    }

    fun setArchived(uri: String, archived: Boolean) {
        scope.launch { db.trackDao().setArchived(uri, archived) }
    }

    fun recordPlay(uri: String) {
        scope.launch { db.trackDao().recordPlay(uri, System.currentTimeMillis()) }
    }

    fun remove(uri: String) {
        scope.launch { db.trackDao().delete(uri) }
    }

    /** 가중 랜덤으로 다음 트랙 선택. 보관함 제외, 가능하면 직전 곡 회피. */
    fun pickNext(excludeUri: String?): Track? {
        val pool = tracks.value.filter { !it.archived }
        if (pool.isEmpty()) return null
        val candidates = if (pool.size > 1 && excludeUri != null)
            pool.filter { it.uri != excludeUri } else pool
        val list = candidates.ifEmpty { pool }
        val total = list.sumOf { weights[it.level] ?: 1 }
        var r = (Math.random() * total)
        for (t in list) {
            r -= (weights[t.level] ?: 1)
            if (r <= 0) return t
        }
        return list.last()
    }

    fun toMediaItem(t: Track): MediaItem =
        MediaItem.Builder()
            .setUri(Uri.parse(t.uri))
            .setMediaId(t.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist("각골 · 단계 ${t.level}/5")
                    .build()
            )
            .build()
}
