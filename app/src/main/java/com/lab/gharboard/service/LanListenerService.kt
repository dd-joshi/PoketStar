package com.lab.gharboard.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.R
import com.lab.gharboard.data.SyncHost
import com.lab.gharboard.sync.SyncServer
import com.lab.gharboard.ui.ui
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

class LanListenerService : Service() {
    private var server: SyncServer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as GharBoardApp
        startForeground(1, buildNotification(this))
        val srv = SyncServer { payload -> SyncHost.handle(app.kidsRepo, payload) }
        srv.deviceName = app.deviceName
        server = srv
        Thread { try { srv.start() } catch (_: Exception) { } }.start()
    }

    override fun onDestroy() {
        try { server?.stop() } catch (_: Exception) { }
        server = null
        super.onDestroy()
    }

    companion object {
      fun refreshLanguage(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.activeNotifications.any { it.id == 1 }) nm.notify(1, buildNotification(context))
        }
      }

      private fun buildNotification(context: Context): Notification {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("sync", ui(R.string.listener_channel), NotificationManager.IMPORTANCE_LOW))
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, "sync") else Notification.Builder(context)
        return b.setContentTitle(ui(R.string.app_name))
            .setContentText(ui(R.string.listener_body))
            .setSmallIcon(R.drawable.ic_notification_star)
            .setOngoing(true)
            .build()
      }
    }
}
