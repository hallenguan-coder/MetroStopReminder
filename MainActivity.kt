package com.example.metrostopreminder

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private lateinit var countInput: EditText
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }
        root.addView(TextView(this).apply { text = "地铁到站提醒"; textSize = 26f })
        root.addView(TextView(this).apply { text = "设置从现在开始还要经过几站，到站后自动提醒。"; textSize = 15f; setPadding(0, 16, 0, 24) })
        root.addView(TextView(this).apply { text = "目标站数"; textSize = 16f })
        countInput = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText("3"); textSize = 22f; hint = "例如：3" }
        root.addView(countInput)
        val start = Button(this).apply { text = "开始计站" }
        val stop = Button(this).apply { text = "停止" }
        status = TextView(this).apply { text = "尚未开始。建议将手机放在相对稳定的位置。"; textSize = 15f; setPadding(0, 24, 0, 0) }
        root.addView(start); root.addView(stop); root.addView(status)
        root.addView(TextView(this).apply {
            text = "使用说明：开始后，系统监听手机运动状态。检测到运行后再停稳，计为经过一站。到达目标后发出震动和通知。手机放置方式、车辆晃动及区间临停可能影响识别，请留意站内广播和屏幕提示。"
            textSize = 13f; setPadding(0, 28, 0, 0)
        })
        setContentView(root)
        start.setOnClickListener {
            val n = countInput.text.toString().toIntOrNull()
            if (n == null || n !in 1..30) { Toast.makeText(this, "请输入 1–30 之间的站数", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
            }
            val i = Intent(this, RideMonitorService::class.java).putExtra("target", n)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            status.text = "正在监听：目标 $n 站。请保持服务通知存在。"
        }
        stop.setOnClickListener {
            stopService(Intent(this, RideMonitorService::class.java)); status.text = "已停止计站。"
        }
    }
}
