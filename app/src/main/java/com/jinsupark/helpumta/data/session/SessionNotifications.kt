package com.jinsupark.helpumta.data.session

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.jinsupark.helpumta.MainActivity
import com.jinsupark.helpumta.R

/**
 * 진행 중 알림과 휴식 알림을 만든다. RestTimerService(주입 없음)와 SessionNotifierImpl이 같이 쓴다.
 * 시간 표시는 크로노미터에 맡긴다 — 시스템이 알아서 갱신해서 앱이 1초마다 알림을 다시 올릴 필요가 없다.
 */
internal object SessionNotifications {

    private const val CHANNEL_SESSION = "workout_session"
    private const val CHANNEL_REST_DONE = "rest_done"

    const val ONGOING_ID = 2001
    const val REST_ID = 2002
    private const val REST_DONE_ID = 2003

    // NavGraph의 세션 화면 딥링크와 같아야 한다
    private const val SESSION_URI = "helpumta://session"
    private const val CONTENT_REQUEST_CODE = 2001

    private const val REST_DONE_TIMEOUT_MILLIS = 60_000L

    fun ongoing(context: Context, title: String, startedAt: Long, status: String?): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_orange))
            .setContentTitle("운동 중 · $title")
            .setContentText(status ?: "눌러서 진행 화면으로 돌아가기")
            .setWhen(startedAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent(context))
            .build()
    }

    fun rest(context: Context, title: String, endsAt: Long): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_orange))
            .setContentTitle("휴식 중 · $title")
            .setContentText("끝나면 진동으로 알려줘요")
            .setWhen(endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent(context))
            .build()
    }

    fun showRestDone(context: Context, title: String) {
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_REST_DONE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_orange))
            .setContentTitle("휴식 끝")
            .setContentText("$title · 다음 세트를 시작해요")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(REST_DONE_TIMEOUT_MILLIS)
            .setContentIntent(contentIntent(context))
            .build()
        notify(context, REST_DONE_ID, notification)
    }

    fun showOngoing(context: Context, title: String, startedAt: Long, status: String?) {
        notify(context, ONGOING_ID, ongoing(context, title, startedAt, status))
    }

    fun cancelOngoing(context: Context) {
        NotificationManagerCompat.from(context).cancel(ONGOING_ID)
    }

    // 알림 권한이 없으면 조용히 넘어간다 — 진행 자체는 앱 안에서 계속된다
    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, notification: Notification) {
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, SESSION_URI.toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_SESSION, "운동 진행", NotificationManager.IMPORTANCE_LOW).apply {
                description = "운동 중 경과 시간과 휴식 남은 시간을 보여줍니다"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_REST_DONE, "휴식 끝 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "휴식 시간이 끝나면 알려줍니다"
                // 진동은 서비스가 직접 울린다 — 채널 진동까지 켜면 두 번 울린다
                enableVibration(false)
            }
        )
    }
}
