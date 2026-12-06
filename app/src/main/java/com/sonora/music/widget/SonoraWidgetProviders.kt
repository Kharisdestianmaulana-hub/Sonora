package com.sonora.music.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SonoraCompactWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var widgetUpdater: SonoraWidgetUpdater

    @Inject
    lateinit var playerConnection: PlayerConnection

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                widgetUpdater.updateAllWidgets(
                    playbackState = playerConnection.state.value,
                    positionMs = playerConnection.positionMs.value,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@AndroidEntryPoint
class SonoraExpandedWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var widgetUpdater: SonoraWidgetUpdater

    @Inject
    lateinit var playerConnection: PlayerConnection

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                widgetUpdater.updateAllWidgets(
                    playbackState = playerConnection.state.value,
                    positionMs = playerConnection.positionMs.value,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@AndroidEntryPoint
class SonoraQuickMixWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var widgetUpdater: SonoraWidgetUpdater

    @Inject
    lateinit var playerConnection: PlayerConnection

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                widgetUpdater.updateAllWidgets(
                    playbackState = playerConnection.state.value,
                    positionMs = playerConnection.positionMs.value,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
