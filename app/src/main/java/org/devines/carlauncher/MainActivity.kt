package org.devines.carlauncher

import android.content.ComponentName
import android.content.Context
import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    companion object {
        private const val PREFS = "launcher_prefs"
        private const val REQUEST_BT_PERM = 1001

        private val SLOT_KEYS = listOf(
            "pkg_slot_5",
            "pkg_slot_6",
            "pkg_slot_1",
            "pkg_slot_2",
            "pkg_slot_3",
            "pkg_slot_4"
        )
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var bluetoothObserver: BluetoothObserver
    private lateinit var bluetoothLabel: TextView
    private lateinit var wifiIcon: ImageView
    private lateinit var bannerSetDefault: TextView

    private fun activityKey(prefKey: String): String {
        return "act_$prefKey"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }

        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        bannerSetDefault = findViewById(R.id.bannerSetDefault)
        wifiIcon = findViewById(R.id.wifiIcon)
        bluetoothLabel = findViewById(R.id.bluetoothLabel)

        bannerSetDefault.setOnClickListener {
            openSetDefaultLauncherScreen()
        }

        setupMazdaShortcutGeometry()
        setupAppSlots()

        // Сенсорная зона управления громкостью
        setupVolumeKnob()

        // Наблюдатель Bluetooth
        bluetoothObserver = BluetoothObserver(this) { name ->
            runOnUiThread {
                if (name != null) {
                    bluetoothLabel.text = name
                    bluetoothLabel.visibility = View.VISIBLE
                } else {
                    bluetoothLabel.visibility = View.GONE
                }
            }
        }

        startBluetoothObserver()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    /*
     * Расположение шести сенсорных зон
     * поверх физических кнопок 1–6.
     */
    private fun setupMazdaShortcutGeometry() {
        val root = findViewById<View>(R.id.root)
        val row = findViewById<LinearLayout>(R.id.customSlots)

        root.post {
            val w = root.width
            val h = root.height

            val lp = FrameLayout.LayoutParams(
                (w * 0.535f).toInt(),
                (h * 0.135f).toInt()
            )

            lp.leftMargin = (w * 0.232f).toInt()
            lp.topMargin = (h * 0.642f).toInt()

            row.layoutParams = lp
            row.bringToFront()
            bannerSetDefault.bringToFront()
        }
    }

    /*
     * Временная диагностическая зона громкости.
     * Красный круг должен быть виден поверх изображения.
     */
    private fun setupVolumeKnob() {
        val root = findViewById<FrameLayout>(R.id.root)

        root.post {
            val w = root.width
            val h = root.height

            val size = minOf(
                (w * 0.15f).toInt(),
                (h * 0.25f).toInt()
            )

            val knob = VolumeKnobView(this)

            val lp = FrameLayout.LayoutParams(size, size)

            lp.leftMargin = (w * 0.12f - size / 2f).toInt()
            lp.topMargin = (h * 0.72f - size / 2f).toInt()

            root.addView(knob, lp)

            knob.visibility = View.VISIBLE
            knob.alpha = 1f
            knob.elevation = dp(100).toFloat()
            knob.bringToFront()

            root.invalidate()

            Toast.makeText(
                this,
                "Сенсорная зона создана: ${size}x${size}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // SIX CUSTOM APP SLOTS

    private fun setupAppSlots() {
        val slots = listOf(
            Triple(R.id.tileApp1, R.id.iconApp1, R.id.labelApp1),
            Triple(R.id.tileApp2, R.id.iconApp2, R.id.labelApp2),
            Triple(R.id.tileApp3, R.id.iconApp3, R.id.labelApp3),
            Triple(R.id.tileApp4, R.id.iconApp4, R.id.labelApp4),
            Triple(R.id.tileApp5, R.id.iconApp5, R.id.labelApp5),
            Triple(R.id.tileApp6, R.id.iconApp6, R.id.labelApp6)
        )

        slots.forEachIndexed { index, ids ->
            bindAppSlot(
                ids.first,
                ids.second,
                ids.third,
                SLOT_KEYS[index]
            )
        }
    }

    private fun bindAppSlot(
        tileId: Int,
        iconId: Int,
        labelId: Int,
        prefKey: String
    ) {
        val tile = findViewById<LinearLayout>(tileId)
        val icon = findViewById<ImageView>(iconId)
        val label = findViewById<TextView>(labelId)

        label.visibility = View.GONE
        icon.layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
        icon.setPadding(dp(2), dp(2), dp(2), dp(2))
        icon.background = null

        fun bind() {
            val pkg = prefs.getString(prefKey, null)
            val activity = prefs.getString(activityKey(prefKey), null)

            if (pkg == null) {
                icon.setImageDrawable(null)
                icon.contentDescription = "Назначить приложение"
                return
            }

            try {
                if (activity != null) {
                    val component = ComponentName(pkg, activity)
                    val appIcon = packageManager.getActivityIcon(component)

                    @Suppress("DEPRECATION")
                    val info = packageManager.getActivityInfo(component, 0)

                    icon.setImageDrawable(appIcon)
                    icon.contentDescription = info.loadLabel(packageManager)
                } else {
                    val appIcon = packageManager.getApplicationIcon(pkg)

                    @Suppress("DEPRECATION")
                    val info = packageManager.getApplicationInfo(pkg, 0)

                    icon.setImageDrawable(appIcon)
                    icon.contentDescription =
                        packageManager.getApplicationLabel(info)
                }

            } catch (e: Exception) {
                prefs.edit()
                    .remove(prefKey)
                    .remove(activityKey(prefKey))
                    .apply()

                icon.setImageDrawable(null)
                icon.contentDescription = "Назначить приложение"
            }
        }

        tile.setOnClickListener {
            if (prefs.getString(prefKey, null) == null) {
                showAppPicker(prefKey) { bind() }
            } else {
                launchSavedApp(prefKey)
            }
        }

        tile.setOnLongClickListener {
            showAppPicker(prefKey) { bind() }
            true
        }

        bind()
    }

    // APP PICKER

    private fun showAppPicker(
        prefKey: String,
        onPicked: () -> Unit
    ) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val apps = queryLaunchableApps(packageManager, intent)
            .filter {
                it.activityInfo.packageName != packageName
            }
            .map {
                AppInfo(
                    packageName = it.activityInfo.packageName,
                    activityName = it.activityInfo.name,
                    label = it.loadLabel(packageManager).toString(),
                    icon = it.loadIcon(packageManager)
                )
            }
            .sortedBy { it.label.lowercase() }

        if (apps.isEmpty()) {
            Toast.makeText(
                this,
                "Приложения не найдены",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Выбери приложение")
            .setItems(apps.map { it.label }.toTypedArray()) { _, index ->
                val selected = apps[index]

                prefs.edit()
                    .putString(prefKey, selected.packageName)
                    .putString(
                        activityKey(prefKey),
                        selected.activityName
                    )
                    .apply()

                onPicked()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // LAUNCH SAVED APP

    private fun launchSavedApp(prefKey: String) {
        val pkg = prefs.getString(prefKey, null)

        if (pkg == null) {
            showAppPicker(prefKey) {}
            return
        }

        val activity = prefs.getString(activityKey(prefKey), null)

        try {
            val intent = if (activity != null) {
                Intent().setComponent(ComponentName(pkg, activity))
            } else {
                packageManager.getLaunchIntentForPackage(pkg)
            }

            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this,
                    "Приложение недоступно",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Не удалось запустить приложение",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // BLUETOOTH OBSERVER

    private fun startBluetoothObserver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                bluetoothObserver.start()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                    REQUEST_BT_PERM
                )
            }
        } else {
            bluetoothObserver.start()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (
            requestCode == REQUEST_BT_PERM &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            bluetoothObserver.start()
        }
    }

    // WIFI INDICATOR

    private fun updateWifiIndicator() {
        val debug = DebugStore.load(this)

        val realWifi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val cm = getSystemService(ConnectivityManager::class.java)
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } else {
            @Suppress("DEPRECATION")
            val cm = getSystemService(
                Context.CONNECTIVITY_SERVICE
            ) as ConnectivityManager

            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.type == ConnectivityManager.TYPE_WIFI &&
                    cm.activeNetworkInfo?.isConnected == true
        }

        wifiIcon.visibility =
            if (debug.fakeWifi || realWifi) View.VISIBLE else View.GONE

        if (debug.fakeBt && bluetoothLabel.visibility == View.GONE) {
            bluetoothLabel.text = "Bluetooth"
            bluetoothLabel.visibility = View.VISIBLE
        } else if (
            !debug.fakeBt &&
            bluetoothLabel.text == "Bluetooth"
        ) {
            bluetoothLabel.visibility = View.GONE
        }
    }

    // LIFECYCLE

    override fun onResume() {
        super.onResume()
        hideSystemUI()

        bannerSetDefault.visibility =
            if (isDefaultLauncher()) View.GONE else View.VISIBLE

        updateWifiIndicator()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (hasFocus) {
            hideSystemUI()
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::bluetoothObserver.isInitialized) {
            bluetoothObserver.stop()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        // Launcher must not exit
    }
}
