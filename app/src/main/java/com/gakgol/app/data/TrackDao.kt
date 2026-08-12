package com.gakgol.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY archived ASC, level ASC, title ASC")
    fun observeAll(): Flow<List<Track>>

    // 이미 있는 트랙이면 단계/재생수를 보존하기 위해 무시
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(track: Track)

    @Query("UPDATE tracks SET level = :level WHERE uri = :uri")
    suspend fun setLevel(uri: String, level: Int)

    @Query("UPDATE tracks SET archived = :archived WHERE uri = :uri")
    suspend fun setArchived(uri: String, archived: Boolean)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayed = :ts WHERE uri = :uri")
    suspend fun recordPlay(uri: String, ts: Long)

    @Query("SELECT * FROM tracks WHERE uri = :uri LIMIT 1")
    suspend fun get(uri: String): Track?

    @Query("DELETE FROM tracks WHERE uri = :uri")
    suspend fun delete(uri: String)
}
