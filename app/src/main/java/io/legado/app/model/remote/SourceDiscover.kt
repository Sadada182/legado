package io.legado.app.model.remote

import io.legado.app.constant.AppConst
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SourcePack(
    val name: String,
    val description: String = "",
    val url: String,
    val count: Int = 0
)

object SourceDiscover {

    // 已验证可用的书源集合
    private val SOURCE_PACKS = listOf(
        SourcePack(
            name = "AoaoStar XIU2精品书源（推荐）",
            description = "XIU2精选30条高质量书源，长期维护，可用率高",
            url = "https://legado.aoaostar.com/sources/71e56d4f.json"
        ),
        SourcePack(
            name = "AoaoStar 三舞313书源合集",
            description = "1554条书源，酷安@三舞313维护",
            url = "https://legado.aoaostar.com/sources/2a1f129b.json"
        ),
        SourcePack(
            name = "XIU2 书源站",
            description = "yuedu.xiu2.xyz 书源合集",
            url = "https://yuedu.xiu2.xyz/shuyuan"
        ),
        SourcePack(
            name = "一程书源合集",
            description = "精选书源，coding.net托管",
            url = "https://e-c.coding.net/p/yicheng/d/YD/git/raw/master/sy.json"
        ),
        SourcePack(
            name = "破冰书源合集",
            description = "1000+书源，coding.net托管",
            url = "https://pbpobing.coding.net/p/yueduyuan/d/sy/git/raw/master/3.0shuyuan.json"
        ),
    )

    suspend fun fetchSourcePacks(): List<SourcePack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<SourcePack>()

        for (pack in SOURCE_PACKS) {
            try {
                val jsonStr = fetchUrl(pack.url)
                val sources = parseSourcesFromJson(jsonStr)
                if (sources.isNotEmpty()) {
                    results.add(pack.copy(count = sources.size))
                } else {
                    results.add(pack)
                }
            } catch (e: Exception) {
                // 仍然显示源包，只是count为0
                results.add(pack)
            }
        }

        results
    }

    suspend fun fetchSourcesFromPack(packUrl: String): List<BookSourcePack> = withContext(Dispatchers.IO) {
        val jsonStr = fetchUrl(packUrl)
        parseSourcesFromJson(jsonStr)
    }

    private suspend fun fetchUrl(url: String): String {
        return okHttpClient.newCallResponseBody {
            url(url)
            header(AppConst.UA_NAME, "Mozilla/5.0")
        }.string()
    }

    private fun parseSourcesFromJson(jsonStr: String): List<BookSourcePack> {
        return try {
            val list = GSON.fromJsonArray<Map<String, Any>>(jsonStr).getOrNull() ?: emptyList()
            list.mapNotNull { map ->
                try {
                    BookSourcePack(
                        name = map["bookSourceName"]?.toString() ?: map["name"]?.toString() ?: "",
                        url = map["bookSourceUrl"]?.toString() ?: map["url"]?.toString() ?: "",
                        group = map["bookSourceGroup"]?.toString() ?: map["group"]?.toString() ?: "",
                        lastUpdateTime = (map["lastUpdateTime"] as? Number)?.toLong() ?: 0L
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class BookSourcePack(
    val name: String = "",
    val url: String = "",
    val group: String = "",
    val lastUpdateTime: Long = 0L
)
