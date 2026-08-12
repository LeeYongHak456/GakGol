package com.gakgol.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey val uri: String,
    val title: String,
    val level: Int = 1,          // 1 = 가장 자주 ... 5 = 마스터(가끔)
    val playCount: Int = 0,
    val lastPlayed: Long = 0L,
    val archived: Boolean = false,
    val added: Long = 0L
)
