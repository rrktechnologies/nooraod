package com.atollixglobal.nooraod

import android.accessibilityservice.AccessibilityService
import android.app.*
import android.content.*
import android.os.*
import android.service.dreams.DreamService
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.accessibility.AccessibilityEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

object NotificationHub {
    var items by mutableStateOf<List<Pair<String, String>>>(emptyList())
    var lastPackage by mutableStateOf("")
}

class NoorNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh(); sbn?.packageName?.let { NotificationHub.lastPackage = it }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()
    override fun onListenerConnected() = refresh()
    private fun refresh() {
        try {
            NotificationHub.items = activeNotifications
                .filter { !it.isOngoing }
                .take(6)
                .map { sbn ->
                    val title = sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: sbn.packageName
                    val text = sbn.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
                    title to text
                }
        } catch (_: Exception) { }
    }
}

object LockHelper {
    var service: NoorAccessibilityService? = null
    fun lockNow(): Boolean = service?.lockScreen() ?: false
}

class NoorAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() { LockHelper.service = this }
    override fun onDestroy() { if (LockHelper.service == this) LockHelper.service = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Never reads screen content. */ }
    override fun onInterrupt() { }
    fun lockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) else false
}

class AodService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        val channelId = "noor_aod"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Noor AOD", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Noor AOD is on")
            .setContentText("Always-on clock is running. Tap to open settings.")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        startForeground(1, notif)
        // Watch for screen-off to show AOD when user enabled auto-start.
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        registerReceiver(screenOffReceiver, filter)
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch {
                val s = SettingsStore(context).flow.first()
                if (s.autoStartOnLock && withinSchedule(s) && batteryOk(context, s)) {
                    context.startActivity(
                        Intent(context, AodActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(screenOffReceiver) } catch (_: Exception) { }
        scope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
}

fun withinSchedule(s: NoorSettings): Boolean {
    if (!s.scheduleEnabled) return true
    val h = LocalDateTime.now().hour
    return if (s.scheduleStartHour <= s.scheduleEndHour)
        h in s.scheduleStartHour until s.scheduleEndHour
    else h >= s.scheduleStartHour || h < s.scheduleEndHour
}

fun batteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) level * 100 / scale else -1
}

fun isCharging(context: Context): Boolean {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    return status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
}

fun batteryOk(context: Context, s: NoorSettings): Boolean {
    if (!s.batteryGuard || isCharging(context)) return true
    val pct = batteryPercent(context)
    return pct < 0 || pct > s.batteryCutoff
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Service is started from the app / tile; boot only keeps the option ready.
    }
}

class NoorTileService : TileService() {
    override fun onClick() {
        super.onClick()
        startActivityAndCollapse(
            Intent(this, AodActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() }
    }
}

class NoorDreamService : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        val store = SettingsStore(this)
        val view = ComposeView(this)
        view.setContent {
            val settings by store.flow.collectAsState(initial = NoorSettings())
            var now by remember { mutableStateOf(LocalDateTime.now()) }
            LaunchedEffect(Unit) {
                while (true) { now = LocalDateTime.now(); delay(1000) }
            }
            Box(
                Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ClockFaceView(settings.faceId, now, settings)
                    Spacer(Modifier.height(16.dp))
                    Text(dateText(now, settings.language), color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                }
            }
        }
        setContentView(view)
    }
}
