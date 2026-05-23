package io.legado.app.model.remote

import io.legado.app.constant.AppConst
import io.legado.app.data.entities.VideoSource
import io.legado.app.data.entities.rule.VideoEpisodeRule
import io.legado.app.data.entities.rule.VideoInfoRule
import io.legado.app.data.entities.rule.VideoPlayRule
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VideoSourcePack(
    val name: String = "",
    val description: String = "",
    val url: String = "",
    val count: Int = 0
)

object VideoSourceDiscover {

    private val DISCOVER_URLS = listOf(
        "https://legado.aoaostar.com/api/videoSources?format=json",
        "https://www.hcw3.cn/api/video.json",
        "https://namofree.gitee.io/yuedu3/video_source.json",
        "https://e-c.coding.net/p/yicheng/d/YD/git/raw/master/video.json",
    )

    /**
     * 获取视频源包列表
     */
    suspend fun fetchVideoSourcePacks(): List<VideoSourcePack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<VideoSourcePack>()

        // 先添加内置源
        results.addAll(builtInPacks)

        // 从远程获取更多源
        for (url in DISCOVER_URLS) {
            try {
                val jsonStr = fetchUrl(url)
                val packs = parsePackList(jsonStr)
                for (pack in packs) {
                    if (results.none { it.url == pack.url }) {
                        results.add(pack)
                    }
                }
            } catch (_: Exception) {
                // 跳过失败的URL
            }
        }

        results
    }

    /**
     * 从源包URL获取视频源列表
     */
    suspend fun fetchVideoSources(packUrl: String): List<VideoSource> = withContext(Dispatchers.IO) {
        try {
            val jsonStr = fetchUrl(packUrl)
            parseVideoSources(jsonStr)
        } catch (_: Exception) {
            // 尝试内置源
            builtInPacks.find { it.url == packUrl }?.let {
                try {
                    val jsonStr = fetchUrl(it.url)
                    parseVideoSources(jsonStr)
                } catch (_: Exception) {
                    emptyList()
                }
            } ?: emptyList()
        }
    }

    /**
     * 获取预置的视频源（无需联网）
     */
    fun getBuiltInVideoSources(): List<VideoSource> {
        return listOf(
            // 预置示例视频源 — 用户可作为模板编辑
            createTemplateSource(
                name = "示例视频源模板",
                group = "内置",
                searchUrl = "https://example.com/search?keyword={keyword}",
            )
        )
    }

    private val builtInPacks: List<VideoSourcePack>
        get() = listOf(
            VideoSourcePack(
                name = "视频源模板（内置）",
                description = "基础视频源模板，可作为编辑模板使用",
                url = "builtin://templates"
            ),
        )

    private suspend fun fetchUrl(url: String): String {
        return okHttpClient.newCallResponseBody {
            url(url)
            header(AppConst.UA_NAME, "Mozilla/5.0")
        }.string()
    }

    private fun parseVideoSources(jsonStr: String): List<VideoSource> {
        return try {
            GSON.fromJsonArray<VideoSource>(jsonStr).getOrNull() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parsePackList(jsonStr: String): List<VideoSourcePack> {
        return try {
            val list = GSON.fromJsonArray<Map<String, Any>>(jsonStr).getOrNull() ?: emptyList()
            list.mapNotNull { map ->
                try {
                    VideoSourcePack(
                        name = map["name"]?.toString() ?: return@mapNotNull null,
                        description = map["description"]?.toString() ?: "",
                        url = map["url"]?.toString() ?: return@mapNotNull null,
                        count = (map["count"] as? Number)?.toInt() ?: 0
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun createTemplateSource(
        name: String,
        group: String,
        searchUrl: String,
    ): VideoSource {
        return VideoSource(
            videoSourceUrl = "builtin://template/${name.hashCode()}",
            videoSourceName = name,
            videoSourceGroup = group,
            searchUrl = searchUrl,
            exploreUrl = "",
            ruleInfo = VideoInfoRule(
                name = "text##h1.title",
                coverUrl = "attr##.poster img@src",
                intro = "text##.intro",
                episodeUrl = "attr##a.play-btn@href",
                director = "text##.director",
                actor = "text##.actor",
                kind = "text##.category",
                year = "text##.year",
                area = "text##.area",
                score = "text##.score",
                init = "##.video-item",
            ),
            ruleEpisode = VideoEpisodeRule(
                episodeList = "##.episode-item",
                episodeName = "text##a",
                episodeUrl = "attr##a@href",
                isVip = "text##.vip-tag",
            ),
            rulePlay = VideoPlayRule(
                playUrl = "text##video source@src",
                header = "{}",
            ),
            enabled = true
        )
    }
}
