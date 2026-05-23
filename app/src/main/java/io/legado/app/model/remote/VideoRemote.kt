package io.legado.app.model.remote

import io.legado.app.constant.AppConst
import io.legado.app.data.entities.Video
import io.legado.app.data.entities.VideoSource
import io.legado.app.data.entities.rule.VideoEpisodeRule
import io.legado.app.data.entities.rule.VideoInfoRule
import io.legado.app.data.entities.rule.VideoPlayRule
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.model.analyzeRule.AnalyzeRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VideoEpisode(
    val name: String,
    val url: String,
    val isVip: Boolean = false
)

data class VideoPlayInfo(
    val playUrl: String,
    val headers: Map<String, String> = emptyMap()
)

object VideoRemote {

    suspend fun searchVideo(
        source: VideoSource,
        keyword: String
    ): List<Video> = withContext(Dispatchers.IO) {
        if (source.searchUrl.isEmpty()) return@withContext emptyList()
        val analyzeRule = AnalyzeRule()
        val url = source.searchUrl.replace("{keyword}", keyword)
        val body = fetchHtml(url, source.header)
        analyzeRule.setContent(body, url)

        val ruleInfo = source.ruleInfo ?: return@withContext emptyList()
        val videoList = ruleInfo.init?.let { analyzeRule.getElements(it) } ?: return@withContext emptyList()

        videoList.map { element ->
            analyzeRule.setContent(element, url)
            Video(
                name = ruleInfo.name?.let { analyzeRule.getString(it) } ?: "",
                coverUrl = ruleInfo.coverUrl?.let { analyzeRule.getString(it) } ?: "",
                intro = ruleInfo.intro?.let { analyzeRule.getString(it) } ?: "",
                kind = ruleInfo.kind?.let { analyzeRule.getString(it) } ?: "",
                director = ruleInfo.director?.let { analyzeRule.getString(it) },
                actor = ruleInfo.actor?.let { analyzeRule.getString(it) },
                year = ruleInfo.year?.let { analyzeRule.getString(it) },
                area = ruleInfo.area?.let { analyzeRule.getString(it) },
                score = ruleInfo.score?.let { analyzeRule.getString(it) },
                videoSourceUrl = source.videoSourceUrl,
                infoUrl = ruleInfo.episodeUrl?.let { analyzeRule.getString(it) } ?: url
            )
        }
    }

    suspend fun getVideoInfo(
        source: VideoSource,
        infoUrl: String
    ): Video = withContext(Dispatchers.IO) {
        val body = fetchHtml(infoUrl, source.header)
        val analyzeRule = AnalyzeRule()
        analyzeRule.setContent(body, infoUrl)

        val ruleInfo = source.ruleInfo ?: VideoInfoRule()

        Video(
            name = ruleInfo.name?.let { analyzeRule.getString(it) } ?: "",
            coverUrl = ruleInfo.coverUrl?.let { analyzeRule.getString(it) } ?: "",
            intro = ruleInfo.intro?.let { analyzeRule.getString(it) } ?: "",
            kind = ruleInfo.kind?.let { analyzeRule.getString(it) } ?: "",
            director = ruleInfo.director?.let { analyzeRule.getString(it) },
            actor = ruleInfo.actor?.let { analyzeRule.getString(it) },
            year = ruleInfo.year?.let { analyzeRule.getString(it) },
            area = ruleInfo.area?.let { analyzeRule.getString(it) },
            score = ruleInfo.score?.let { analyzeRule.getString(it) },
            videoSourceUrl = source.videoSourceUrl,
            infoUrl = infoUrl
        )
    }

    suspend fun getEpisodes(
        source: VideoSource,
        infoUrl: String
    ): List<VideoEpisode> = withContext(Dispatchers.IO) {
        val ruleEpisode = source.ruleEpisode ?: return@withContext emptyList()
        val body = fetchHtml(infoUrl, source.header)
        val analyzeRule = AnalyzeRule()
        analyzeRule.setContent(body, infoUrl)

        val episodeList = ruleEpisode.episodeList?.let { analyzeRule.getElements(it) }
            ?: return@withContext emptyList()

        episodeList.map { element ->
            analyzeRule.setContent(element, infoUrl)
            VideoEpisode(
                name = ruleEpisode.episodeName?.let { analyzeRule.getString(it) } ?: "",
                url = ruleEpisode.episodeUrl?.let { analyzeRule.getString(it) } ?: "",
                isVip = ruleEpisode.isVip?.let { analyzeRule.getString(it) == "true" } ?: false
            )
        }
    }

    suspend fun getPlayUrl(
        source: VideoSource,
        episodeUrl: String
    ): VideoPlayInfo = withContext(Dispatchers.IO) {
        val rulePlay = source.rulePlay ?: return@withContext VideoPlayInfo(episodeUrl)
        val body = fetchHtml(episodeUrl, source.header)
        val analyzeRule = AnalyzeRule()
        analyzeRule.setContent(body, episodeUrl)

        val playUrl = rulePlay.playUrl?.let { analyzeRule.getString(it) } ?: episodeUrl
        val headerJson = rulePlay.header?.let { analyzeRule.getString(it) } ?: "{}"

        VideoPlayInfo(playUrl = playUrl, headers = try {
            com.google.gson.Gson().fromJson(headerJson, Map::class.java) as? Map<String, String> ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        })
    }

    private suspend fun fetchHtml(url: String, headerJson: String?): String {
        return okHttpClient.newCallResponseBody {
            url(url)
            header(AppConst.UA_NAME, "Mozilla/5.0")
        }.string()
    }
}
