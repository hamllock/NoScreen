package com.marcvales.noscreen.watch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import com.marcvales.noscreen.MainActivity
import com.marcvales.noscreen.R

enum class Problem(
    @param:StringRes val title: Int,
    @param:StringRes val text: Int,
    val fix: (Context) -> Intent,
) {
    WATCH_OFF(
        title = R.string.problem_watch_title,
        text = R.string.problem_watch_text,
        fix = { Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
    ),
    DECISION_FAILED(
        title = R.string.problem_failed_title,
        text = R.string.problem_failed_text,
        fix = { Intent(it, MainActivity::class.java) },
    ),
}

class ProblemNotifier(
    private val context: Context,
) {
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun show(problem: Problem) {
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.problem_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        notifications.notify(problem.ordinal, notificationFor(problem))
    }

    fun clear(problem: Problem) = notifications.cancel(problem.ordinal)

    private fun notificationFor(problem: Problem): Notification {
        val fix =
            PendingIntent.getActivity(
                context,
                problem.ordinal,
                problem.fix(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return Notification
            .Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(problem.title))
            .setContentText(context.getString(problem.text))
            .setStyle(Notification.BigTextStyle().bigText(context.getString(problem.text)))
            .setContentIntent(fix)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private companion object {
        const val CHANNEL = "problems"
    }
}
