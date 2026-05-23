package io.legado.app.help.tts

import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InputStream

object EdgeTTS {

    data class Voice(
        val name: String,
        val shortName: String,
        val locale: String,
        val gender: String
    )

    val voices = listOf(
        Voice("Microsoft Xiaoxiao - Chinese (Mandarin) Female", "zh-CN-XiaoxiaoNeural", "zh-CN", "Female"),
        Voice("Microsoft Yunxi - Chinese (Mandarin) Male", "zh-CN-YunxiNeural", "zh-CN", "Male"),
        Voice("Microsoft Xiaoyi - Chinese (Cantonese) Female", "zh-HK-HiuGaaiNeural", "zh-HK", "Female"),
        Voice("Microsoft Xiaobei - Chinese (Northeast) Female", "zh-CN-liaoning-XiaobeiNeural", "zh-CN", "Female"),
        Voice("Microsoft Xiaoni - Chinese (Shaanxi) Female", "zh-CN-shaanxi-XiaoniNeural", "zh-CN", "Female"),
        Voice("Aria - English (US) Female", "en-US-AriaNeural", "en-US", "Female"),
        Voice("Guy - English (US) Male", "en-US-GuyNeural", "en-US", "Male"),
        Voice("Microsoft Yunxia - Chinese (Mandarin) Male", "zh-CN-YunxiaNeural", "zh-CN", "Male"),
        Voice("Nanami - Japanese Female", "ja-JP-NanamiNeural", "ja-JP", "Female"),
        Voice("Keita - Japanese Male", "ja-JP-KeitaNeural", "ja-JP", "Male"),
    )

    private const val EDGE_TTS_URL =
        "https://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
            "?TrustedClientToken=6A5AA1D4EAFF4E9FB37E23D68491D6F4"

    suspend fun synthesize(
        text: String,
        voiceName: String = "zh-CN-XiaoxiaoNeural",
        rate: String = "+0%",
        pitch: String = "+0Hz"
    ): InputStream = withContext(Dispatchers.IO) {
        val ssml =
            """<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='${voiceName.take(5)}'>
                <voice name='$voiceName'>
                    <prosody rate='$rate' pitch='$pitch'>${text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")}</prosody>
                </voice>
            </speak>""".trimIndent()

        val requestBody = ssml.toRequestBody("application/ssml+xml".toMediaType())

        val request = Request.Builder()
            .url(EDGE_TTS_URL)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .header("Content-Type", "application/ssml+xml")
            .header("X-Microsoft-OutputFormat", "audio-24khz-48kbitrate-mono-mp3")
            .post(requestBody)
            .build()

        val response = okHttpClient.newCall(request).execute()
        response.body?.byteStream() ?: throw Exception("Edge TTS returned empty response")
    }

    suspend fun synthesizeToBytes(
        text: String,
        voiceName: String = "zh-CN-XiaoxiaoNeural",
        rate: String = "+0%",
        pitch: String = "+0Hz"
    ): ByteArray = withContext(Dispatchers.IO) {
        synthesize(text, voiceName, rate, pitch).use { it.readBytes() }
    }
}
