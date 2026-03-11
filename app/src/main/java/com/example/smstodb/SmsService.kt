package com.example.smstodb

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat

class SmsService : Service() {

    companion object {
        const val CHANNEL_ID = "sms_service_channel"
        const val NOTIFICATION_ID = 1

        /** 서비스 실행 상태 플래그 (deprecated getRunningServices 대체) */
        var isRunning: Boolean = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SMS 감시 중")
            .setContentText("등록된 전화번호의 SMS를 감시하고 있습니다.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * 최근 앱 목록에서 밀어서 종료했을 때 서비스 재시작 예약.
     * 재시작 딜레이 3초, 예외 발생 시에도 안전하게 처리.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.d("SmsService", "앱이 최근 앱에서 제거됨. 서비스 재시작 예약.")
        try {
            val restartIntent = Intent(applicationContext, SmsService::class.java)
            val pendingIntent = PendingIntent.getService(
                applicationContext, 1, restartIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 3000,
                pendingIntent
            )
        } catch (e: Exception) {
            Log.e("SmsService", "서비스 재시작 예약 실패: ${e.message}")
        }
        super.onTaskRemoved(rootIntent)
    }

    /**
     * 서비스가 시스템에 의해 종료되었을 때 자동 재시작 (START_STICKY)
     */
    override fun onDestroy() {
        Log.d("SmsService", "서비스 onDestroy 호출됨.")
        isRunning = false
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SMS 감시 서비스",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "SMS 수신 감시를 위한 포그라운드 서비스 알림"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
