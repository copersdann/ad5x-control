package com.zmod.ad5x.control

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import android.support.v4.media.session.MediaSessionCompat
import com.zmod.ad5x.control.AD5XApp
import com.zmod.ad5x.control.data.OrcaDetail
import com.zmod.ad5x.control.data.PrinterState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Foreground service: rich status notification (custom view + standard progress + media controls). */
class PrintMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val container get() = (application as AD5XApp).container
    private var ws: com.zmod.ad5x.control.data.PrinterWebSocket? = null
    private var state = PrinterState()
    private var detail: OrcaDetail? = null
    private var mediaSession: MediaSessionCompat? = null
    private var lastEvent: String? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
        mediaSession = MediaSessionCompat(this, "AD5XMonitor").apply { isActive = true }
        updatePlaybackState()
        startForeground(NOTIFICATION_ID, buildNotification())
        startWebSocket()
        startPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun startWebSocket() {
        ws = container.webSocket(
            scope = scope,
            currentState = { state },
            onStatus = { newState ->
                state = newState
                updatePlaybackState()
                postNotification()
            },
            onConnection = { },
        )
        ws?.connect()
    }

    private fun startPolling() {
        scope.launch {
            while (isActive) {
                try {
                    detail = container.dashboard(
                        emptyList(), includeFiles = false, includeMoon = false
                    ).orca
                    postNotification()
                    val status = detail?.status ?: state.state
                    if (status in setOf("completed", "error") && status != lastEvent) {
                        val title = if (status == "completed") "Печать завершена" else "Ошибка печати"
                        notifyEvent(title, detail?.printFileName ?: state.filename)
                        lastEvent = status
                    } else if (status !in setOf("completed", "error")) {
                        lastEvent = null
                    }
                } catch (_: Exception) {
                }
                delay(10_000L)
            }
        }
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_STATUS, "AD5X статус", NotificationManager.IMPORTANCE_LOW)
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_EVENT, "AD5X события", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(this, PrintActionReceiver::class.java).putExtra("action", action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getBroadcast(this, action.hashCode(), intent, flags)
    }

    private fun openIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("nav", "dashboard")
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getActivity(this, 200, intent, flags)
    }

    private fun updatePlaybackState() {
        val actions = android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY or
            android.support.v4.media.session.PlaybackStateCompat.ACTION_PAUSE or
            android.support.v4.media.session.PlaybackStateCompat.ACTION_STOP
        mediaSession?.setPlaybackState(
            android.support.v4.media.session.PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(
                    if (state.state == "printing")
                        android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING
                    else
                        android.support.v4.media.session.PlaybackStateCompat.STATE_PAUSED,
                    0L, 1f
                )
                .build()
        )
        mediaSession?.setMetadata(
            android.support.v4.media.MediaMetadataCompat.Builder()
                .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE,
                    detail?.printFileName?.ifBlank { state.filename } ?: "AD5X")
                .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ARTIST, state.state)
                .build()
        )
    }

    private fun buildNotification(): android.app.Notification {
        val views = RemoteViews(packageName, R.layout.notification_ad5x)
        val status = detail?.status?.ifBlank { state.state } ?: state.state
        val file = detail?.printFileName?.ifBlank { state.filename } ?: state.filename
        val progress = ((detail?.printProgress ?: state.progress) * 100).toInt().coerceIn(0, 100)
        val nozzle = (detail?.rightTemp ?: state.nozzle).toInt()
        val bed = (detail?.platTemp ?: state.bed).toInt()
        val layer = detail?.printLayer ?: state.layer
        val total = detail?.targetPrintLayer ?: state.totalLayer
        val eta = if (state.progress > 0.01 && state.printDuration > 0) {
            ((state.printDuration / state.progress) * (1 - state.progress) / 60).toInt()
        } else 0

        views.setTextViewText(R.id.notif_status, "AD5X · ${status.uppercase()}")
        views.setTextViewText(R.id.notif_file, file.ifBlank { "—" })
        views.setProgressBar(R.id.notif_progress, 100, progress, false)
        views.setTextViewText(R.id.notif_details, "$progress% · $layer/$total · $nozzle°/$bed° · ~${eta} мин")
        views.setOnClickPendingIntent(R.id.notif_pause, actionIntent("pause"))
        views.setOnClickPendingIntent(R.id.notif_resume, actionIntent("resume"))
        views.setOnClickPendingIntent(R.id.notif_cancel, actionIntent("cancel"))
        views.setOnClickPendingIntent(R.id.notif_open, openIntent())

        val builder = NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AD5X · ${status.uppercase()}")
            .setContentText("$file · $progress%")
            .setContentIntent(openIntent())
            .setOngoing(true)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setProgress(100, progress, false)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .addAction(android.R.drawable.ic_media_pause, "Пауза", actionIntent("pause"))
            .addAction(android.R.drawable.ic_media_play, "Продолжить", actionIntent("resume"))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Отмена", actionIntent("cancel"))

        return builder.build()
    }

    private fun postNotification() {
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {
        }
    }

    private fun notifyEvent(title: String, text: String) {
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID + 1,
            NotificationCompat.Builder(this, CHANNEL_EVENT)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openIntent())
                .setAutoCancel(true)
                .build()
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ws?.disconnect()
        mediaSession?.isActive = false
        mediaSession?.release()
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL_STATUS = "ad5x_status"
        const val CHANNEL_EVENT = "ad5x_events"
        const val NOTIFICATION_ID = 1001
    }
}

fun startMonitor(context: Context) {
    val intent = Intent(context, PrintMonitorService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
    else context.startService(intent)
}

fun stopMonitor(context: Context) = context.stopService(Intent(context, PrintMonitorService::class.java))
