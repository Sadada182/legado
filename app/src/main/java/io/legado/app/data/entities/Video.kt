package io.legado.app.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "videos",
    indices = [Index(value = ["name", "videoSourceUrl"], unique = true)]
)
data class Video(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,

    @ColumnInfo(defaultValue = "")
    var name: String = "",

    @ColumnInfo(defaultValue = "")
    var coverUrl: String = "",

    @ColumnInfo(defaultValue = "")
    var intro: String = "",

    @ColumnInfo(defaultValue = "")
    var kind: String = "",

    var director: String? = null,
    var actor: String? = null,
    var year: String? = null,
    var area: String? = null,
    var score: String? = null,

    @ColumnInfo(defaultValue = "0")
    var rating: Float = 0f,

    @ColumnInfo(defaultValue = "")
    var videoSourceUrl: String = "",

    @ColumnInfo(defaultValue = "")
    var infoUrl: String = "",

    @ColumnInfo(defaultValue = "0")
    var durEpisodeIndex: Int = 0,

    @ColumnInfo(defaultValue = "")
    var durEpisodeName: String = "",

    @ColumnInfo(defaultValue = "0")
    var durEpisodePos: Long = 0,

    @ColumnInfo(defaultValue = "0")
    var totalEpisodeCount: Int = 0,

    @ColumnInfo(defaultValue = "0")
    var lastWatchTime: Long = System.currentTimeMillis(),

    @ColumnInfo(defaultValue = "0")
    var lastUpdateTime: Long = System.currentTimeMillis(),

    @ColumnInfo(defaultValue = "1")
    var canUpdate: Boolean = true,

    @ColumnInfo(defaultValue = "0")
    var order: Int = 0
)
