package io.legado.app.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import io.legado.app.data.entities.rule.VideoEpisodeRule
import io.legado.app.data.entities.rule.VideoInfoRule
import io.legado.app.data.entities.rule.VideoPlayRule
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

@TypeConverters(VideoSource.Converters::class)
@Entity(
    tableName = "video_sources",
    indices = [Index(value = ["videoSourceUrl"], unique = true)]
)
data class VideoSource(
    @PrimaryKey
    @ColumnInfo(defaultValue = "")
    var videoSourceUrl: String = "",

    @ColumnInfo(defaultValue = "")
    var videoSourceName: String = "",

    @ColumnInfo(defaultValue = "")
    var videoSourceGroup: String = "",

    @ColumnInfo(defaultValue = "0")
    var videoSourceType: Int = 0, // 0=m3u8, 1=mp4, 2=direct

    @ColumnInfo(defaultValue = "")
    var searchUrl: String = "",

    @ColumnInfo(defaultValue = "")
    var exploreUrl: String = "",

    var ruleInfo: VideoInfoRule? = null,
    var ruleEpisode: VideoEpisodeRule? = null,
    var rulePlay: VideoPlayRule? = null,

    var header: String? = null,
    var loginUrl: String? = null,
    var loginUi: String? = null,
    var loginCheckJs: String? = null,
    var jsLib: String? = null,

    @ColumnInfo(defaultValue = "1")
    var enabled: Boolean = true,

    @ColumnInfo(defaultValue = "0")
    var lastUpdateTime: Long = System.currentTimeMillis(),

    @ColumnInfo(defaultValue = "0")
    var customOrder: Int = 0
) {

    class Converters {
        @TypeConverter
        fun videoInfoRuleToString(rule: VideoInfoRule?): String = GSON.toJson(rule)

        @TypeConverter
        fun stringToVideoInfoRule(json: String?) =
            GSON.fromJsonObject<VideoInfoRule>(json).getOrNull()

        @TypeConverter
        fun videoEpisodeRuleToString(rule: VideoEpisodeRule?): String = GSON.toJson(rule)

        @TypeConverter
        fun stringToVideoEpisodeRule(json: String?) =
            GSON.fromJsonObject<VideoEpisodeRule>(json).getOrNull()

        @TypeConverter
        fun videoPlayRuleToString(rule: VideoPlayRule?): String = GSON.toJson(rule)

        @TypeConverter
        fun stringToVideoPlayRule(json: String?) =
            GSON.fromJsonObject<VideoPlayRule>(json).getOrNull()
    }
}
