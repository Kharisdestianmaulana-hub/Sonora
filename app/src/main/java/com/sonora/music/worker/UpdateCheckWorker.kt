package com.sonora.music.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sonora.music.MainActivity
import com.sonora.music.R
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.remote.update.AppUpdateManager
import com.sonora.music.data.remote.update.AppUpdateRelease
import com.sonora.music.data.remote.update.UpdateCheckResult
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

class UpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface UpdateWorkerEntryPoint {
        fun settingsDataStore(): SettingsDataStore
        fun appUpdateManager(): AppUpdateManager
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            UpdateWorkerEntryPoint::class.java,
        )
        val settingsDataStore = entryPoint.settingsDataStore()
        val updateManager = entryPoint.appUpdateManager()

        val settings = settingsDataStore.settingsFlow.first()
        if (!settings.autoUpdateCheckEnabled) {
            return Result.success()
        }

        val checkResult = updateManager.checkForUpdate(settings.updateChannel, force = true)
        if (checkResult is UpdateCheckResult.Available) {
            val release = checkResult.release
            if (release.tagName != settings.lastNotifiedUpdateTag) {
                showUpdateNotification(release)
                settingsDataStore.setLastNotifiedUpdateTag(release.tagName)
            }
        }
        return Result.success()
    }

    private fun showUpdateNotification(release: AppUpdateRelease) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pembaruan Sonora",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Notifikasi saat versi baru aplikasi Sonora tersedia"
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelLabel = if (release.isBeta) "Beta" else release.kind.label
        val title = "Sonora ${release.tagName} ($channelLabel) tersedia"
        val body = release.notes
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("^[#*-]+\\s*"), "")
            ?.take(120)
            ?: "Ketuk untuk mengunduh dan memasang pembaruan langsung."

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "sonora_updates"
        const val NOTIFICATION_ID = 3091
        const val EXTRA_OPEN_UPDATE_DIALOG = "sonora_open_update_dialog"
    }
}
