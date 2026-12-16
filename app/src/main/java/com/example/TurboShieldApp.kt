package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import android.util.Log
import com.tim.basevpn.vpn.api.VpnApplicationsFilter
import com.tim.basevpn.vpn.api.VpnLogger
import com.tim.basevpn.vpn.api.VpnNotificationFactory
import com.tim.basevpn.vpn.api.VpnNotificationManager
import com.tim.basevpn.vpn.api.VpnNotificationState
import com.tim.basevpn.vpn.api.VpnStopCommand
import com.tim.basevpn.vpn.api.VpnWarmBindingPolicy
import com.tim.basevpn.vpn.api.initializeVpnLibrary
import com.tim.openvpn.OpenVpnProtocol
import java.io.File

class TurboShieldApp : Application() {

    override fun onCreate() {
        super.onCreate()

        initializeVpnLibrary(
            descriptor = OpenVpnProtocol.descriptor,
            onMainProcess = {
                // Main-process-only setup handled lazily by repositories
            },
            vpnLogger = ZaasVpnLogger("TurboShield", VpnLogger.Level.INFO),
            notificationFactory = TurboVpnNotificationFactory(this),
            applicationsFilter = VpnApplicationsFilter.Disallowed {
                readBypassPackages(applicationContext)
            },
            warmBindingPolicy = VpnWarmBindingPolicy.Enabled()
        )
    }

    companion object {
        const val BYPASS_FILE_NAME = "bypass_packages.txt"

        fun readBypassPackages(context: Context): Set<String> {
            return runCatching {
                val file = File(context.filesDir, BYPASS_FILE_NAME)
                if (!file.exists()) return emptySet()
                file.readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }.getOrDefault(emptySet())
        }

        fun writeBypassPackages(context: Context, packages: Set<String>) {
            runCatching {
                val file = File(context.filesDir, BYPASS_FILE_NAME)
                file.writeText(packages.joinToString("\n"))
            }
        }
    }
}

private class TurboVpnNotificationFactory(
    private val appContext: Context
) : VpnNotificationFactory {

    override fun create(service: Service, stopCommand: VpnStopCommand): VpnNotificationManager {
        return TurboVpnNotificationManager(service, appContext, stopCommand)
    }
}

private class TurboVpnNotificationManager(
    private val service: Service,
    private val appContext: Context,
    private val stopCommand: VpnStopCommand
) : VpnNotificationManager {

    private val systemManager =
        service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var currentState: VpnNotificationState = VpnNotificationState.CONNECTING
    private var receiverRegistered = false

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_DISCONNECT_VPN) {
                stopCommand.stop()
            }
        }
    }

    override fun startNotification() {
        ensureChannel()
        registerStopReceiver()
        val notification = buildNotification(VpnNotificationState.CONNECTING)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                service,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
            )
        } else {
            service.startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun updateNotification(notification: Notification) {
        ensureChannel()
        systemManager.notify(NOTIFICATION_ID, notification)
    }

    override fun updateNotificationForState(state: VpnNotificationState) {
        currentState = state
        ensureChannel()
        systemManager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    override fun stopNotification() {
        unregisterStopReceiver()
        ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
        systemManager.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.vpn_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = appContext.getString(R.string.vpn_channel_description)
                setShowBadge(false)
            }
            systemManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: VpnNotificationState): Notification {
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            appContext,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = Intent(ACTION_DISCONNECT_VPN).apply {
            setPackage(appContext.packageName)
        }
        val disconnectPendingIntent = PendingIntent.getBroadcast(
            appContext,
            101,
            disconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, body) = when (state) {
            VpnNotificationState.IDLE -> "ZAAS VPN Ready" to "Tunnel is idle"
            VpnNotificationState.CONNECTING ->
                appContext.getString(R.string.vpn_notif_title_connecting) to "Establishing encrypted OpenVPN tunnel"
            VpnNotificationState.CONNECTED ->
                appContext.getString(R.string.vpn_notif_title_connected) to "Your device traffic is encrypted and routed"
            VpnNotificationState.DISCONNECTING -> "Disconnecting…" to "Closing encrypted VPN tunnel"
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(state == VpnNotificationState.CONNECTED || state == VpnNotificationState.CONNECTING)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)

        if (state == VpnNotificationState.CONNECTED || state == VpnNotificationState.CONNECTING) {
            builder.addAction(
                0,
                appContext.getString(R.string.vpn_notif_disconnect),
                disconnectPendingIntent
            )
        }
        return builder.build()
    }

    private fun registerStopReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(ACTION_DISCONNECT_VPN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            service.registerReceiver(stopReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            service.registerReceiver(stopReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterStopReceiver() {
        if (!receiverRegistered) return
        runCatching { service.unregisterReceiver(stopReceiver) }
        receiverRegistered = false
    }

    companion object {
        private const val CHANNEL_ID = "turboshield_vpn_status"
        private const val NOTIFICATION_ID = 4401
        private const val ACTION_DISCONNECT_VPN = "com.aistudio.turboshield.ACTION_DISCONNECT_VPN"
    }
}

internal class ZaasVpnLogger(
    private val globalTag: String = "TurboShield",
    private val minLevel: VpnLogger.Level = VpnLogger.Level.INFO
) : VpnLogger {

    override fun log(
        level: VpnLogger.Level,
        tag: String,
        message: String,
        error: Throwable?
    ) {
        val isTransientIpcWarmupRetry =
            level == VpnLogger.Level.ERROR &&
                tag == "IpcClient" &&
                message.contains("Failed to connect to") &&
                message.contains("retrying in") &&
                isEarlyRetryAttempt(message)

        val effectiveLevel = if (isTransientIpcWarmupRetry) VpnLogger.Level.DEBUG else level
        if (effectiveLevel < minLevel) return

        val formatted = "[$tag] $message"
        when (effectiveLevel) {
            VpnLogger.Level.VERBOSE -> Log.v(globalTag, formatted, error)
            VpnLogger.Level.DEBUG -> Log.d(globalTag, formatted, error)
            VpnLogger.Level.INFO -> Log.i(globalTag, formatted, error)
            VpnLogger.Level.WARNING -> Log.w(globalTag, formatted, error)
            VpnLogger.Level.ERROR -> Log.e(globalTag, formatted, error)
        }
    }

    private fun isEarlyRetryAttempt(message: String): Boolean {
        val match = ATTEMPT_REGEX.find(message) ?: return false
        val attempt = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return false
        return attempt <= 8
    }

    private companion object {
        private val ATTEMPT_REGEX = Regex("""attempt=(\d+)""")
    }
}
