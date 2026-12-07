package com.jinsupark.helpumta.data.session

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionNotifierImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SessionNotifier {

    override fun showOngoing(session: WorkoutSession, status: String?) {
        SessionNotifications.showOngoing(context, session.title, session.startedAt, status)
    }

    // 사용자가 앱 화면에서 누를 때만 불린다 — 백그라운드에서는 포그라운드 서비스를 시작할 수 없다.
    // 새 휴식은 항상 새 서비스로 시작한다 (이전 휴식의 시간 제한을 이어받지 않게)
    override fun startRest(session: WorkoutSession, endsAt: Long) {
        cancelRest()
        runCatching {
            ContextCompat.startForegroundService(
                context,
                RestTimerService.intent(context, session.title, endsAt)
            )
        }
    }

    override fun cancelRest() {
        context.stopService(Intent(context, RestTimerService::class.java))
    }

    override fun clear() {
        cancelRest()
        SessionNotifications.cancelOngoing(context)
    }
}
