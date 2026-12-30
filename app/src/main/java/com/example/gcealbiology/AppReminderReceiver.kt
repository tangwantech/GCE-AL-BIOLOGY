package com.example.gcealbiology

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.gcealbiology.repository.RemoteDatabaseManager
import org.json.JSONObject

class AppReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (isAppInForeground(context)) {
            Log.d("AppReminderReceiver", "App is currently in foreground. Skipping notification.")
            return
        }

        val sharedPreferences = context.getSharedPreferences(MCQConstants.APP_USAGE_PREFS, Context.MODE_PRIVATE)
        val lastUsedTime = sharedPreferences.getLong(MCQConstants.LAST_USED, 0L)
        val currentTime = System.currentTimeMillis()
        val reminderThresholdMillis = intent.getLongExtra(EXTRA_THRESHOLD_MILLIS, 3 * 60 * 1000L)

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

                        sendNotification(context, title, message)
                        broadcastNotificationToUser(context, title, message)
                    }

                    override fun onError(error: String?) {
                        Log.e("AppReminderReceiver", "Failed to fetch notification from server: $error")
                        sendNotification(context, context.getString(R.string.app_usage_reminder), context.getString(R.string.app_usage_reminder_message))
                    }
                })
            } else {
                sendNotification(context, context.getString(R.string.app_usage_reminder), context.getString(R.string.app_usage_reminder_message))
            }

            // Re-schedule the alarm for the next interval if user has still not launched the app
            scheduleReminder(context, reminderThresholdMillis)
        }
    }

    private fun broadcastNotificationToUser(context: Context, title: String, message: String) {
        val intent = Intent(NOTIFICATION_BROADCAST_ACTION).apply {
            putExtra("title", title)
            putExtra("message", message)
        }
        context.sendBroadcast(intent)
    }

    private fun sendNotification(context: Context, title: String, message: String) {
        val channelId = "gceolmcqs_reminder_channel"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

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

    private fun isAppInForeground(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            ?: return false
        val appProcesses = activityManager.runningAppProcesses ?: return false
        val packageName = context.packageName
        for (appProcess in appProcesses) {
            if (appProcess.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                && appProcess.processName == packageName) {
                return true
            }
        }
        return false
    }

    companion object {
        const val EXTRA_THRESHOLD_MILLIS = "extra_threshold_millis"
        const val NOTIFICATION_BROADCAST_ACTION = "com.example.gceolmcqs.NOTIFICATION_BROADCAST"
        private const val ALARM_REQUEST_CODE = 1001

        fun scheduleReminder(context: Context, delayMillis: Long = 3 * 60 * 1000L) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, AppReminderReceiver::class.java).apply {
                putExtra(EXTRA_THRESHOLD_MILLIS, delayMillis)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val triggerAtMillis = System.currentTimeMillis() + delayMillis

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } catch (e: Exception) {
                Log.e("AppReminderReceiver", "Error setting alarm: ${e.localizedMessage}")
                try {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } catch (ex: Exception) {
                    Log.e("AppReminderReceiver", "Error setting fallback alarm: ${ex.localizedMessage}")
                }
            }
        }

        fun cancelReminder(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AppReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
