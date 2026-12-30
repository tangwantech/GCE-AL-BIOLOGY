package com.example.gcealbiology

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.gcealbiology.repository.RemoteDatabaseManager
import org.json.JSONObject

class AppReminderService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val checkInterval = 0 * 60 * 1000L // Check every 1 minute (for testing)
    private var reminderThresholdMillis: Long = 0 * 60 * 1000L // 3 minutes threshold (for testing)
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate() {
        super.onCreate()
        sharedPreferences = getSharedPreferences(MCQConstants.APP_USAGE_PREFS, Context.MODE_PRIVATE)
        startForegroundService()
        checkAppUsage()
        Toast.makeText(this, "App reminder service started", Toast.LENGTH_LONG).show()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            val minutes = it.getLongExtra(EXTRA_N_MINUTES, -1L)
//            Log.d("Reminder", minutes.toString())
            if (minutes > 0) {
                reminderThresholdMillis = minutes * 60 * 1000L
            } else {
                val hours = it.getLongExtra(EXTRA_N_HOURS, -1L)
                if (hours > 0) {
                    reminderThresholdMillis = hours * 60 * 60 * 1000L
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun checkAppUsage() {
        handler.postDelayed({
            checkAndFetchNotification(reminderThresholdMillis)
            checkAppUsage() // Schedule next check
        }, checkInterval)
    }

    fun checkAndFetchNotification(thresholdMillis: Long = reminderThresholdMillis) {
        val lastUsedTime = sharedPreferences.getLong(MCQConstants.LAST_USED, 0L)
        val currentTime = System.currentTimeMillis()

        if (lastUsedTime != 0L && (currentTime - lastUsedTime) >= thresholdMillis) {
            if (ConnectivityTester.isNetworkAvailable(this)) {
                val params = hashMapOf<String, String>()
                val deviceId = UtilityFunctions().getDeviceId(this)
                params[MCQConstants.MOBILE_ID] = deviceId

                RemoteDatabaseManager.getNotificationFromRemoteDatabase(params, object : RemoteDatabaseManager.OnQueryNotificationListener {
                    override fun onQueryNotificationSuccessful(result: String) {
                        var title = getString(R.string.app_usage_reminder)
                        var message = getString(R.string.app_usage_reminder_message)

                        try {
                            val json = JSONObject(result)
                            if (json.has("title")) title = json.getString("title")
                            if (json.has("message")) message = json.getString("message")
                            else if (json.has("body")) message = json.getString("body")
                            else if (json.has("notification")) message = json.getString("notification")
                        } catch (e: Exception) {
                            if (result.isNotBlank()) {
                                message = result
                            }
                        }

                        sendNotification(title, message)
                        broadcastNotificationToUser(title, message)
                    }

                    override fun onError(error: String?) {
                        Log.e("AppReminderService", "Failed to fetch notification from server: $error")
                        sendNotification(getString(R.string.app_usage_reminder), getString(R.string.app_usage_reminder_message))
                    }
                })
            }
        }
    }

    private fun broadcastNotificationToUser(title: String, message: String) {
        val intent = Intent(NOTIFICATION_BROADCAST_ACTION).apply {
            putExtra("title", title)
            putExtra("message", message)
        }
        sendBroadcast(intent)
    }

    private fun sendNotification(title: String = getString(R.string.app_usage_reminder), message: String = getString(R.string.app_usage_reminder_message)) {
        val channelId = "gceolmcqs_reminder_channel"
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "GCE OL MCQS Reminder",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(MCQConstants.APP_PACKAGE_NAME)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.app_logo)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }

    private fun startForegroundService() {
        val channelId = "appA_service_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "App Service",
                NotificationManager.IMPORTANCE_MIN
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("GCE OL Biology")
            .setContentText("Service running")
            .setSmallIcon(R.drawable.app_logo)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(2, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(2, notification)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    companion object {
        const val EXTRA_N_MINUTES = "n_minutes"
        const val EXTRA_N_HOURS = "n_hours"
        const val NOTIFICATION_BROADCAST_ACTION = "com.example.gceolmcqs.NOTIFICATION_BROADCAST"

        fun recordAppLaunch(context: Context, reminderDelayMillis: Long = 72 * 60 * 60 * 1000L) {
            val sharedPreferences = context.getSharedPreferences(MCQConstants.APP_USAGE_PREFS, Context.MODE_PRIVATE)
            sharedPreferences.edit().putLong(MCQConstants.LAST_USED, System.currentTimeMillis()).apply()
            AppReminderReceiver.scheduleReminder(context, reminderDelayMillis)
        }

        fun checkAndNotifyIfInactive(context: Context, nHours: Long) {
            val sharedPreferences = context.getSharedPreferences(MCQConstants.APP_USAGE_PREFS, Context.MODE_PRIVATE)
            val lastUsedTime = sharedPreferences.getLong(MCQConstants.LAST_USED, 0L)
            val currentTime = System.currentTimeMillis()
            val reminderThresholdMillis = nHours * 60 * 60 * 1000L

            if (lastUsedTime != 0L && (currentTime - lastUsedTime) >= reminderThresholdMillis) {
                if (ConnectivityTester.isNetworkAvailable(context)) {
                    val params = hashMapOf<String, String>()
                    params[MCQConstants.MOBILE_ID] = UtilityFunctions().getDeviceId(context)

                    RemoteDatabaseManager.getNotificationFromRemoteDatabase(params, object : RemoteDatabaseManager.OnQueryNotificationListener {
                        override fun onQueryNotificationSuccessful(result: String) {
                            var title = context.getString(R.string.app_usage_reminder)
                            var message = context.getString(R.string.app_usage_reminder_message)

                            try {
                                val json = JSONObject(result)
                                if (json.has("title")) title = json.getString("title")
                                if (json.has("message")) message = json.getString("message")
                                else if (json.has("body")) message = json.getString("body")
                                else if (json.has("notification")) message = json.getString("notification")
                            } catch (e: Exception) {
                                if (result.isNotBlank()) {
                                    message = result
                                }
                            }

                            val broadcastIntent = Intent(NOTIFICATION_BROADCAST_ACTION).apply {
                                putExtra("title", title)
                                putExtra("message", message)
                            }
                            context.sendBroadcast(broadcastIntent)

                            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            val channelId = "gceolmcqs_reminder_channel"
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val channel = NotificationChannel(
                                    channelId, "GCE OL MCQS Reminder",
                                    NotificationManager.IMPORTANCE_HIGH
                                )
                                notificationManager.createNotificationChannel(channel)
                            }

                            val launchIntent = context.packageManager.getLaunchIntentForPackage(MCQConstants.APP_PACKAGE_NAME)
                            val pendingIntent = PendingIntent.getActivity(
                                context, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )

                            val notification = NotificationCompat.Builder(context, channelId)
                                .setContentTitle(title)
                                .setContentText(message)
                                .setSmallIcon(R.drawable.app_logo)
                                .setContentIntent(pendingIntent)
                                .setAutoCancel(true)
                                .build()

                            notificationManager.notify(1, notification)
                        }

                        override fun onError(error: String?) {
                            Log.e("AppReminderService", "Failed to fetch notification from server: $error")
                        }
                    })
                }
            }
        }
    }
}


