package com.example.smstodb

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * 등록된 전화번호와 코멘트를 함께 보관하는 데이터 클래스.
 *
 * @property number 전화번호 (정규화된 형태로 저장)
 * @property comment 전화번호에 대한 코멘트 (예: 이름, 메모 등)
 */
data class PhoneEntry(val number: String, val comment: String)

/**
 * SMS 수신 필터링에 사용되는 전화번호 목록과 앱 설정을 관리하는 싱글턴 객체.
 *
 * SharedPreferences에 JSON 형식으로 전화번호 엔트리를 저장하며,
 * 기존 StringSet 방식의 데이터가 있을 경우 자동으로 마이그레이션한다.
 */
object SmsPreferences {
    private const val PREF_NAME = "sms_to_db_prefs"
    private const val KEY_PHONE_NUMBERS = "phone_numbers"
    private const val KEY_PHONE_ENTRIES = "phone_entries"
    private const val KEY_BASE_URL = "base_url"
    private const val DEFAULT_BASE_URL = "https://www.bleaf.life"
    const val API_PATH = "/api/v1/card/transactions"

    /**
     * API 전체 URL을 반환한다. (baseUrl + 엔드포인트 경로)
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @return 전체 API URL 문자열
     */
    fun getApiUrl(context: Context): String {
        return getBaseUrl(context).trimEnd('/') + API_PATH
    }

    /**
     * 저장된 base URL을 반환한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @return 저장된 base URL. 없으면 기본값 반환
     */
    fun getBaseUrl(context: Context): String {
        return getPrefs(context).getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
    }

    /**
     * base URL을 저장한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @param baseUrl 저장할 base URL
     */
    fun saveBaseUrl(context: Context, baseUrl: String) {
        getPrefs(context).edit().putString(KEY_BASE_URL, baseUrl.trimEnd('/')).apply()
    }

    /**
     * SharedPreferences 인스턴스를 반환한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @return [SharedPreferences] 인스턴스
     */
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    /**
     * 저장된 전화번호 엔트리 목록을 반환한다.
     *
     * JSON 형식 데이터가 없으면 기존 StringSet 데이터를 마이그레이션하여 반환한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @return 저장된 [PhoneEntry] 목록. 데이터가 없으면 빈 리스트
     */
    fun getPhoneEntries(context: Context): List<PhoneEntry> {
        val json = getPrefs(context).getString(KEY_PHONE_ENTRIES, null)
        if (json != null) {
            return parseEntries(json)
        }
        // 기존 StringSet 데이터 마이그레이션
        val oldSet = getPrefs(context).getStringSet(KEY_PHONE_NUMBERS, null)
        if (oldSet != null) {
            val entries = oldSet.map { PhoneEntry(it, "") }
            saveEntries(context, entries)
            getPrefs(context).edit().remove(KEY_PHONE_NUMBERS).apply()
            return entries
        }
        return emptyList()
    }

    /**
     * 새 전화번호를 코멘트와 함께 등록한다.
     *
     * 전화번호는 정규화(하이픈, 공백 제거, +82→0 변환)되어 저장된다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @param number 등록할 전화번호
     * @param comment 전화번호에 대한 코멘트 (기본값: 빈 문자열)
     */
    fun addPhoneNumber(context: Context, number: String, comment: String = "") {
        val entries = getPhoneEntries(context).toMutableList()
        entries.add(PhoneEntry(normalizeNumber(number), comment))
        saveEntries(context, entries)
    }

    /**
     * 지정된 전화번호를 목록에서 삭제한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @param number 삭제할 전화번호 (정규화된 형태와 일치해야 함)
     */
    fun removePhoneNumber(context: Context, number: String) {
        val entries = getPhoneEntries(context).toMutableList()
        entries.removeAll { it.number == number }
        saveEntries(context, entries)
    }

    /**
     * 발신자 번호가 등록된 전화번호 목록에 포함되어 있는지 확인한다.
     *
     * 비교 시 양쪽 번호를 정규화하여 비교한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @param sender 확인할 발신자 번호 (null이면 false 반환)
     * @return 등록된 번호이면 true, 아니면 false
     */
    fun isRegisteredNumber(context: Context, sender: String?): Boolean {
        if (sender == null) return false
        val normalized = normalizeNumber(sender)
        return getPhoneEntries(context).any { normalizeNumber(it.number) == normalized }
    }

    /**
     * 전화번호 엔트리 목록을 JSON 문자열로 변환하여 SharedPreferences에 저장한다.
     *
     * @param context 애플리케이션 또는 액티비티 컨텍스트
     * @param entries 저장할 [PhoneEntry] 목록
     */
    private fun saveEntries(context: Context, entries: List<PhoneEntry>) {
        val jsonArray = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
            obj.put("number", entry.number)
            obj.put("comment", entry.comment)
            jsonArray.put(obj)
        }
        getPrefs(context).edit().putString(KEY_PHONE_ENTRIES, jsonArray.toString()).apply()
    }

    /**
     * JSON 문자열을 파싱하여 [PhoneEntry] 목록으로 변환한다.
     *
     * @param json JSONArray 형태의 문자열
     * @return 파싱된 [PhoneEntry] 목록
     */
    private fun parseEntries(json: String): List<PhoneEntry> {
        val result = mutableListOf<PhoneEntry>()
        val jsonArray = JSONArray(json)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            result.add(PhoneEntry(obj.getString("number"), obj.optString("comment", "")))
        }
        return result
    }

    /**
     * 전화번호를 정규화한다.
     *
     * 하이픈, 공백을 제거하고 국제번호 접두사(+82)를 0으로 변환한다.
     *
     * @param number 정규화할 전화번호 문자열
     * @return 정규화된 전화번호
     */
    private fun normalizeNumber(number: String): String {
        return number.replace("-", "").replace(" ", "").replace("+82", "0")
    }
}
