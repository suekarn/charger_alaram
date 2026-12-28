package com.contoh.alarmbaterai

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.*

class BatteryService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var dismissed = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = check(i)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Alarm Baterai", NotificationManager.IMPORTANCE_HIGH)
                    .apply { setSound(null, null) })
        }
        val n = notification("Memantau baterai", false)
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TEST) {
            dismissed = false
            if (player == null) startAlarm(getSharedPreferences("alarm", MODE_PRIVATE).getInt("target", 100))
        } else if (intent?.action == STOP) {
            dismissed = true
            stopAlarm()
        } else {
            dismissed = false
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { check(it) }
        }
        return START_STICKY
    }

    private fun check(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent = level * 100 / scale
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val target = getSharedPreferences("alarm", MODE_PRIVATE).getInt("target", 100)

        if (plugged && percent >= target) {
            if (!dismissed && player == null) startAlarm(percent)
        } else {
            dismissed = false
            stopAlarm()
        }
        if (player == null) show(notification("Baterai $percent%, target $target%, charger ${if (plugged) "terpasang" else "lepas"}", false))
    }

    private fun startAlarm(percent: Int) {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        // coba nada alarm, lalu nada dering, lalu notifikasi
        player = listOf(RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE,
            RingtoneManager.TYPE_NOTIFICATION).firstNotNullOfOrNull { play(it) }
        @Suppress("DEPRECATION")
        vibrator = (getSystemService(VIBRATOR_SERVICE) as Vibrator).also {
            it.vibrate(longArrayOf(0, 800, 800), 0)
        }
        show(notification("Baterai $percent%, cabut charger", true))
    }

    private fun play(type: Int): MediaPlayer? {
        val uri = RingtoneManager.getDefaultUri(type) ?: return null
        val p = MediaPlayer()
        return try {
            p.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM).build())
            p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            p.setDataSource(this, uri)
            p.isLooping = true
            p.prepare()
            p.start()
            p
        } catch (e: Exception) {
            p.release()
            null
        }
    }

    private fun stopAlarm() {
        if (player == null) return
        player?.release()
        player = null
        vibrator?.cancel()
        show(notification("Memantau baterai", false))
    }

    private fun show(n: Notification) =
        getSystemService(NotificationManager::class.java).notify(1, n)

    private fun notification(text: String, ringing: Boolean): Notification {
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL)
                else @Suppress("DEPRECATION") Notification.Builder(this)
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Alarm Baterai")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(this, 0,
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        if (ringing) {
            val stop = PendingIntent.getService(this, 1,
                Intent(this, BatteryService::class.java).setAction(STOP),
                PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            b.addAction(android.R.drawable.ic_media_pause, "MATIKAN", stop)
        }
        return b.build()
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        player?.release()
        player = null
        vibrator?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "alarm_baterai"
        private const val STOP = "STOP"
        const val TEST = "TEST"
        fun start(c: Context) {
            val i = Intent(c, BatteryService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }
    }
}
