package com.sonora.music.data.remote.innertube

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal object InnerTubeConfig {
    const val BASE_URL = "https://music.youtube.com/youtubei/v1"
    const val YOUTUBE_PLAYER_URL = "https://www.youtube.com/youtubei/v1/player"

    const val WEB_REMIX_CLIENT_NAME = "WEB_REMIX"
    const val WEB_REMIX_CLIENT_ID = "67"
    const val WEB_REMIX_CLIENT_VERSION = "1.20250101.01.00"
    const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    const val ANDROID_VR_CLIENT_NAME = "ANDROID_VR"
    const val ANDROID_VR_CLIENT_ID = "28"
    const val ANDROID_VR_CLIENT_VERSION = "1.56.21"
    const val ANDROID_VR_USER_AGENT =
        "com.google.android.apps.youtube.vr.oculus/1.56.21 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    const val IOS_CLIENT_NAME = "IOS"
    const val IOS_CLIENT_ID = "5"
    const val IOS_CLIENT_VERSION = "19.29.1"
    const val IOS_USER_AGENT =
        "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"

    fun webRemixContext(gl: String = "US", hl: String = "en"): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", WEB_REMIX_CLIENT_NAME)
            put("clientVersion", WEB_REMIX_CLIENT_VERSION)
            put("hl", hl)
            put("gl", gl)
        }
    }

    fun iosContext(): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", IOS_CLIENT_NAME)
            put("clientVersion", IOS_CLIENT_VERSION)
            put("deviceMake", "Apple")
            put("deviceModel", "iPhone16,2")
            put("osName", "iPhone")
            put("osVersion", "17.5.1.21F90")
            put("hl", "en")
            put("gl", "US")
        }
    }

    fun androidVrContext(): JsonObject = buildJsonObject {
        putJsonObject("client") {
            put("clientName", ANDROID_VR_CLIENT_NAME)
            put("clientVersion", ANDROID_VR_CLIENT_VERSION)
            put("deviceMake", "Oculus")
            put("deviceModel", "Quest 3")
            put("androidSdkVersion", 32)
            put("osName", "Android")
            put("osVersion", "12L")
            put("hl", "en")
            put("gl", "US")
        }
    }
}
