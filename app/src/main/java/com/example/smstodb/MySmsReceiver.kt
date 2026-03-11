package com.example.smstodb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * SMS 수신 브로드캐스트를 처리하는 리시버.
 *
 * 등록된 전화번호로부터 SMS가 수신되면 해당 메시지를 파싱하여
 * API 서버로 전송한다.
 */
class MySmsReceiver : BroadcastReceiver() {

    companion object {
        /** OkHttpClient 싱글턴 인스턴스 (타임아웃 15초) */
        private val httpClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        /** API 전송용 스레드풀 (최대 2개 스레드) */
        private val executor: ExecutorService = Executors.newFixedThreadPool(2)
    }

    /**
     * SMS 수신 브로드캐스트를 받았을 때 호출된다.
     *
     * SMS_RECEIVED 인텐트를 수신하면 PDU를 파싱하여 발신자 번호와 메시지 내용을 추출하고,
     * 등록된 번호인 경우 [sendToDatabase]를 호출하여 API 서버로 전송한다.
     * goAsync()를 사용하여 BroadcastReceiver 수명을 연장한다 (~30초).
     *
     * @param context 브로드캐스트 컨텍스트
     * @param intent 수신된 SMS 인텐트
     */
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val bundle = intent.extras ?: return
        val pdus = bundle.get("pdus") as Array<Any>? ?: return
        val format = bundle.getString("format")

        // 멀티파트 SMS의 모든 PDU 메시지를 합쳐서 하나의 완성된 메시지로 조합
        val fullMessage = StringBuilder()
        var sender: String? = null
        for (pdu in pdus) {
            val message = SmsMessage.createFromPdu(pdu as ByteArray, format)
            if (sender == null) {
                sender = message.originatingAddress
            }
            fullMessage.append(message.messageBody)
        }

        val content = fullMessage.toString()
        Log.d("SMS_Check", "보낸이: $sender, 내용: $content")

        // Activity 컨텍스트 유출 방지를 위해 applicationContext 사용
        val appContext = context.applicationContext
        if (SmsPreferences.isRegisteredNumber(appContext, sender)) {
            // goAsync()로 BroadcastReceiver 수명 연장 (~30초)
            val pendingResult = goAsync()
            sendToDatabase(appContext, sender, content, pendingResult)
        }
    }

    /**
     * SMS 메시지 데이터를 API 서버로 전송한다.
     *
     * ExecutorService 스레드풀에서 OkHttp 싱글턴 클라이언트를 사용하여 POST 요청을 보낸다.
     * 전송 완료 후 pendingResult.finish()로 BroadcastReceiver 리소스를 해제한다.
     *
     * @param context 애플리케이션 컨텍스트
     * @param sender 발신자 전화번호
     * @param content SMS 메시지 본문
     * @param pendingResult goAsync()에서 반환된 PendingResult (리소스 해제용)
     */
    private fun sendToDatabase(
        context: Context,
        sender: String?,
        content: String,
        pendingResult: PendingResult
    ) {
        val apiUrl = SmsPreferences.getApiUrl(context)
        Log.d("SMS_Check", "API 전송 시도: url=$apiUrl, sender=$sender, content=$content")

        executor.execute {
            try {
                val json = JSONObject().apply {
                    put("phoneNumber", sender ?: "")
                    put("message", content)
                }
                val body = json.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(apiUrl)
                    .post(body)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Log.d("SMS_Check", "API 전송 성공: ${response.code}")
                    } else {
                        Log.e("SMS_Check", "API 전송 실패: ${response.code} ${response.body?.string()}")
                    }
                }
            } catch (e: IOException) {
                Log.e("SMS_Check", "API 전송 에러: ${e.message}")
            } finally {
                // BroadcastReceiver 리소스 해제 보장
                pendingResult.finish()
            }
        }
    }
}
