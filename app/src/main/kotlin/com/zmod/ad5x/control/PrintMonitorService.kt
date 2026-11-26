package com.zmod.ad5x.control

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.app.Service
import android.content.Context
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.zmod.ad5x.control.AD5XApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Native foreground service: watches ORCA_FF status and notifies on completion/errors. */
class PrintMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastState: String? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, baseNotification("Мониторинг принтера", "Служба запущена").build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            val c = (application as AD5XApp).container
            while (isActive) {
                try {
                    val detail = c.dashboard(emptyList()).orca
                    val state = detail?.status ?: "unknown"
                    if (state != lastState) {
                        if (state == "completed" && lastState != null) {
                            notify("Печать завершена", detail?.printFileName ?: "")
                        } else if (state == "error" && lastState != null) {
                            notify("Ошибка печати", detail?.errorCode ?: detail?.printFileName ?: "")
                        }
                        lastState = state
                    }
                } catch (_: Exception) {
                }
                delay(10_000L)
            }
        }
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "AD5X мониторинг", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(this, PrintActionReceiver::class.java).putExtra("action", action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getBroadcast(this, action.hashCode(), intent, flags)
    }

    private fun baseNotification(title: String, text: String): NotificationCompat.Builder =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_media_pause, "Пауза", actionIntent("pause"))
            .addAction(android.R.drawable.ic_media_play, "Продолжить", actionIntent("resume"))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Отмена", actionIntent("cancel"))

    private fun notify(title: String, text: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID + 1, baseNotification(title, text).setOngoing(false).build())
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL_ID = "ad5x_monitor"
        const val NOTIFICATION_ID = 1001
    }
}

fun startMonitor(context: Context) {
    val intent = Intent(context, PrintMonitorService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
    else context.startService(intent)
}

fun stopMonitor(context: Context) = context.stopService(Intent(context, PrintMonitorService::class.java))
