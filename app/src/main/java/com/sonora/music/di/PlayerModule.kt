package com.sonora.music.di

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.sonora.music.data.local.NetworkMonitor
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.data.remote.innertube.InnerTubeConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlayerModule {

    private const val DEFAULT_CACHE_SIZE_BYTES = 500L * 1024L * 1024L // 500 MB

    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideSimpleCache(@ApplicationContext context: Context): SimpleCache {
        val cacheDir = File(context.cacheDir, "sonora_audio_cache")
        val evictor = LeastRecentlyUsedCacheEvictor(DEFAULT_CACHE_SIZE_BYTES)
        val databaseProvider = StandaloneDatabaseProvider(context)
        return SimpleCache(cacheDir, evictor, databaseProvider)
    }

    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideResolvingDataSourceFactory(
        @ApplicationContext context: Context,
        cache: SimpleCache,
        okHttpClient: OkHttpClient,
        innerTubeClient: InnerTubeClient,
        dao: SonoraDao,
        networkMonitor: NetworkMonitor,
        settingsDataStore: SettingsDataStore,
    ): DataSource.Factory {
        val upstreamFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(InnerTubeConfig.IOS_USER_AGENT)

        val defaultDataSourceFactory = DefaultDataSource.Factory(context, upstreamFactory)

        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(defaultDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return ResolvingDataSource.Factory(cacheDataSourceFactory) { dataSpec ->
            if (dataSpec.uri.scheme == "sonora") {
                val videoId = dataSpec.uri.lastPathSegment
                    ?: error("Missing videoId in sonora URI: ${dataSpec.uri}")
                val localPath = runBlocking { dao.getSongById(videoId)?.localFilePath }
                val localUri = when {
                    localPath.isNullOrBlank() -> null
                    localPath.startsWith("content://") -> Uri.parse(localPath)
                    else -> File(localPath).takeIf { it.exists() }?.let(Uri::fromFile)
                }
                if (localUri != null) {
                    dataSpec.buildUpon()
                        .setUri(localUri)
                        .build()
                } else {
                    val streamInfo = runBlocking {
                        val mode = settingsDataStore.settingsFlow.first().playbackNetworkMode
                        val dataSaver = networkMonitor.shouldUseDataSaverBitrate(mode)
                        innerTubeClient.resolveAudioStream(videoId, preferDataSaver = dataSaver)
                    }
                    dataSpec.buildUpon()
                        .setUri(Uri.parse(streamInfo.url))
                        .setKey(videoId) // Cache by stable videoId instead of expiring signed URL
                        .build()
                }
            } else {
                dataSpec
            }
        }
    }
}
