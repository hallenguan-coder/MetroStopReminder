package com.example.metrostopreminder

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlin.math.sqrt

class RideMonitorService : Service(), SensorEventListener {
    private lateinit var sm: SensorManager
    private var target = 3
    private var counted = 0
    private var movingSince = 0L
    private var stillSince = 0L
    private var isMoving = false
    private var lastUiUpdate = 0L
    private val samples = ArrayDeque<Float>()
    private val channelId = "metro_monitor"

    override fun onCreate() {
        super.onCreate()
        createChannel()
        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor != null) sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        startForeground(1, notification("监听中：等待列车运行"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        target = intent?.getIntExtra("target", 3) ?: 3
        counted = 0; isMoving = false; movingSince = 0; stillSince = 0; samples.clear()
        update("监听中：目标 $target 站，已计 $counted 站")
        return START_NOT_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        val v = event.values
        val magnitude = sqrt(v[0]*v[0] + v[1]*v[1] + v[2]*v[2])
        // 线性加速度传感器接近 0；若回退到加速度计，去除重力基线。
        val activity = if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) magnitude else kotlin.math.abs(magnitude - SensorManager.GRAVITY_EARTH)
        samples.addLast(activity)
        while (samples.size > 30) samples.removeFirst()
        if (samples.size < 12) return
        val rms = sqrt(samples.map { it * it }.average()).toFloat()
        val moving = rms > 0.16f
        if (moving) {
            stillSince = 0L
            if (movingSince == 0L) movingSince = now
            if (!isMoving && now - movingSince >= 7000L) {
                isMoving = true
                update("检测到列车运行：已计 $counted / $target 站")
            }
        } else {
            movingSince = 0L
            if (stillSince == 0L) stillSince = now
            if (isMoving && now - stillSince >= 12000L) {
                counted++
                isMoving = false
                stillSince = 0L
                if (counted >= target) {
                    alertArrival()
                    stopSelf()
                } else update("识别到一次停稳：已计 $counted / $target 站")
            }
        }
        if (now - lastUiUpdate > 5000L) { lastUiUpdate = now; update("监听中：已计 $counted / $target 站") }
    }

    private fun alertArrival() {
        val nm = getSystemService(NotificationManager::class.java)
        val n = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("到站提醒")
            .setContentText("已到达你设定的第 $target 站，请准备下车 / 换乘")
            .setPriority(NotificationCompat.PRIORITY_MAX).setAutoCancel(true).build()
        nm.notify(2, n)
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else @Suppress("DEPRECATION") (getSystemService(VIBRATOR_SERVICE) as Vibrator)
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 250, 700, 250, 1000), -1)) else @Suppress("DEPRECATION") vibrator.vibrate(1500)
    }

    private fun notification(message: String) = NotificationCompat.Builder(this, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("地铁计站正在运行")
        .setContentText(message).setOngoing(true).setPriority(NotificationCompat.PRIORITY_LOW).build()

    private fun update(message: String) {
        getSystemService(NotificationManager::class.java).notify(1, notification(message))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "地铁到站提醒", NotificationManager.IMPORTANCE_HIGH)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onDestroy() { sm.unregisterListener(this); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
