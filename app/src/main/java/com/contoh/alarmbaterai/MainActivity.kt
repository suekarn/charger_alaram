package com.contoh.alarmbaterai

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.widget.ScrollView
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private var gauge: GaugeView? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            gauge?.level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale
            gauge?.charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        }
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStop() {
        unregisterReceiver(receiver)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("alarm", Context.MODE_PRIVATE)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val target = prefs.getInt("target", 100)

        val gauge = GaugeView(this).apply { this.target = target }
        this.gauge = gauge
        val label = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            text = "🔔 Bunyikan alarm di $target%"
        }
        val slider = SeekBar(this).apply {
            max = 80                      // 20% sampai 100%
            progress = target - 20
            setPadding(pad, pad, pad, pad)
            progressTintList = ColorStateList.valueOf(Color.parseColor("#2EE59D"))
            thumbTintList = ColorStateList.valueOf(Color.parseColor("#FFC83D"))
        }
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, value: Int, fromUser: Boolean) {
                label.text = "🔔 Bunyikan alarm di ${value + 20}%"
                gauge.target = value + 20
            }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {
                prefs.edit().putInt("target", s.progress + 20).apply()
                if (prefs.getBoolean("enabled", false)) BatteryService.start(this@MainActivity)
            }
        })
        val toggle = Switch(this).apply {
            text = "Aktifkan alarm"
            textSize = 18f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("enabled", false)
            setOnCheckedChangeListener { _, on ->
                prefs.edit().putBoolean("enabled", on).apply()
                if (on) BatteryService.start(this@MainActivity)
                else stopService(Intent(this@MainActivity, BatteryService::class.java))
            }
        }

        val test = android.widget.Button(this).apply {
            text = "Tes alarm (hentikan lewat notifikasi)"
            setOnClickListener {
                val i = Intent(this@MainActivity, BatteryService::class.java).setAction(BatteryService.TEST)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            }
        }

        val title = TextView(this).apply {
            text = "Alarm Baterai"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1D2C4F"))
                cornerRadius = pad.toFloat()
            }
            addView(label)
            addView(slider)
            addView(toggle)
            addView(test)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(title)
            addView(gauge, LinearLayout.LayoutParams(-1, pad * 12).apply { setMargins(0, pad, 0, pad) })
            addView(card)
        }
        window.statusBarColor = Color.parseColor("#14213D")
        window.navigationBarColor = Color.parseColor("#14213D")
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#14213D"))
            isFillViewport = true
            addView(root)
        })

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        if (toggle.isChecked) BatteryService.start(this)
    }
}
