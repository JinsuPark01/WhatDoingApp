package com.jinsupark.helpumta.data.session

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat

/**
 * 휴식 타이머. 앱이 백그라운드거나 화면이 꺼져도 끝나는 순간 진동을 울리려고 포그라운드 서비스로 돈다.
 * health 타입은 신체 활동 같은 런타임 권한이 필요해서, 권한이 필요 없는 shortService(약 3분 제한)를 쓴다.
 * 그래서 휴식 선택지도 3분보다 짧게만 둔다 (SessionPolicy.REST_SECONDS).
 */
class RestTimerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var title: String = ""
    private val finish = Runnable { onRestFinished() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
        val endsAt = intent?.getLongExtra(EXTRA_ENDS_AT, 0L) ?: 0L

        // startForegroundService로 시작했으면 무조건 먼저 포그라운드로 올려야 한다 — 안 하면 앱이 죽는다
        ServiceCompat.startForeground(
            this,
            SessionNotifications.REST_ID,
            SessionNotifications.rest(this, title, endsAt),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
            } else {
                0
            }
        )

        handler.removeCallbacks(finish)
        val remaining = endsAt - System.currentTimeMillis()
        if (remaining <= 0) onRestFinished() else handler.postDelayed(finish, remaining)

        return START_NOT_STICKY
    }

    // shortService 시간 제한에 걸리면 시스템이 부른다. 여기서 멈추지 않으면 ANR이 난다
    override fun onTimeout(startId: Int) {
        stopRest()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopRest()
    }

    override fun onDestroy() {
        handler.removeCallbacks(finish)
        super.onDestroy()
    }

    private fun onRestFinished() {
        vibrate()
        SessionNotifications.showRestDone(this, title)
        stopRest()
    }

    private fun stopRest() {
        handler.removeCallbacks(finish)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // 알림 권한을 꺼둔 사람도 휴식이 끝난 걸 알 수 있게 알림과 별개로 직접 울린다
    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(VIBRATION_PATTERN, -1)
        }
    }

    companion object {
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ENDS_AT = "ends_at"
        private val VIBRATION_PATTERN = longArrayOf(0, 400, 200, 400)

        fun intent(context: Context, title: String, endsAt: Long): Intent =
            Intent(context, RestTimerService::class.java)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_ENDS_AT, endsAt)
    }
}
