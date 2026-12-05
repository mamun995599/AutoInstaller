package com.example.autoinstaller

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.widget.*
import androidx.work.*

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val p = getSharedPreferences("cfg", Context.MODE_PRIVATE)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 80, 40, 40) }
        fun field(hint: String, key: String, num: Boolean = false): EditText = EditText(this).apply {
            this.hint = hint; setText(p.getString(key, "")); if (num) inputType = InputType.TYPE_CLASS_NUMBER
            root.addView(this)
        }
        fun btn(t: String, on: () -> Unit) = Button(this).apply { text = t; setOnClickListener { on() }; root.addView(this) }

        val repo = field("GitHub repo (owner/name)", "repo")
        val token = field("Token (private repo hole)", "token")
        val port = field("Connect port (optional, auto khuje nibe)", "port", true)

        fun saveAll() = p.edit().putString("repo", repo.text.toString().trim())
            .putString("token", token.text.toString().trim()).putString("port", port.text.toString().trim()).apply()

        btn("1) Pair (code notification-e likhben)") {
            saveAll()
            Notif.ask(this, "Wireless debugging > Pair with code kholen, tarpor ekhane code likhun")
            status.text = "Notification-e code likhun"
        }
        btn("2) Watcher chalu (shob shomoy, ~60 sec)") {
            saveAll()
            p.edit().putBoolean("watch", true).apply()
            startForegroundService(Intent(this, WatchService::class.java))
            val pm = getSystemService(PowerManager::class.java)
            if (!pm.isIgnoringBatteryOptimizations(packageName))
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            status.text = "Watcher chalu"
        }
        btn("Watcher bondho") {
            p.edit().putBoolean("watch", false).apply()
            stopService(Intent(this, WatchService::class.java))
            status.text = "Watcher bondho"
        }
        btn("Ekhoni check koro") {
            saveAll()
            WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<UpdateWorker>().build())
            status.text = "Checking..."
        }
        status = TextView(this).apply { text = p.getString("status", ""); root.addView(this) }

        // --- Build log (fail hole) ---
        var res: BuildLog.Result? = null
        lateinit var logView: TextView
        fun copy(t: String?, label: String) {
            if (t.isNullOrEmpty()) { Toast.makeText(this, "Age 'Build log anun' chapun", Toast.LENGTH_SHORT).show(); return }
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, t))
            Toast.makeText(this, "Copy hoyeche (${t.length} akkhor)", Toast.LENGTH_SHORT).show()
        }
        btn("Build log anun (shesh run fail hole)") {
            saveAll()
            status.text = "Log namacche..."
            Thread {
                val r = BuildLog.fetch(this)
                res = r
                runOnUiThread { status.text = r.info; logView.text = r.errors }
            }.start()
        }
        btn("Copy: error ongsho") { copy(res?.errors, "build errors") }
        btn("Copy: poora log") { copy(res?.full, "build log") }
        logView = TextView(this).apply { setTextIsSelectable(true); textSize = 11f; root.addView(this) }
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
