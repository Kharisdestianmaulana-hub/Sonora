package com.sonora.music.data.remote.innertube

import com.sonora.music.data.local.SecureSessionStore
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SonoraNewPipeDownloader @Inject constructor(
    private val sessionStore: SecureSessionStore,
) : Downloader() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder()
            .url(request.url())

        val bodyBytes = request.dataToSend()
        if (bodyBytes != null) {
            builder.method(request.httpMethod(), bodyBytes.toRequestBody(null))
        } else if (request.httpMethod().equals("POST", ignoreCase = true)) {
            builder.post(ByteArray(0).toRequestBody(null))
        } else {
            builder.method(request.httpMethod(), null)
        }

        request.headers().forEach { (key, values) ->
            values.forEach { value ->
                builder.addHeader(key, value)
            }
        }
        if (request.headers()["User-Agent"].isNullOrEmpty()) {
            builder.header("User-Agent", InnerTubeConfig.WEB_USER_AGENT)
        }

        // Attach Google cookie if user is logged in to YouTube Music
        if (request.url().contains("youtube.com")) {
            sessionStore.getGoogleCookie()?.let { cookie ->
                builder.header("Cookie", cookie)
            }
        }

        client.newCall(builder.build()).execute().use { res ->
            if (res.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", request.url())
            }
            val bodyString = res.body?.string().orEmpty()
            return Response(
                res.code,
                res.message,
                res.headers.toMultimap(),
                bodyString,
                res.request.url.toString(),
            )
        }
    }
}
