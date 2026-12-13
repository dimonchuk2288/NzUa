package ua.nzdiary.api

import org.json.JSONArray
import org.json.JSONObject
import ua.nzdiary.model.DayCall
import ua.nzdiary.model.Performance
import ua.nzdiary.model.Student
import ua.nzdiary.model.Subject
import ua.nzdiary.model.SubjectGrades
import java.net.HttpURLConnection
import java.net.URL

class ApiException(message: String) : Exception(message)

private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key, "")

private fun <T> JSONArray.mapObj(transform: (JSONObject) -> T): List<T> =
    List(length()) { transform(getJSONObject(it)) }

/** Неофіційний клієнт api-mobile.nz.ua (див. документацію Artemka1806). */
object NzApi {
    private const val BASE = "https://api-mobile.nz.ua/v2"
    private const val USER_AGENT = "okhttp/4.12.0"
    private var accessToken: String? = null
    private var refreshToken: String? = null

    private fun request(path: String, method: String, body: JSONObject? = null, retry: Boolean = true): JSONObject {
        val conn = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
            accessToken?.let { setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }

        val code = conn.responseCode
        if (code == 401 && retry && refreshToken != null && !path.contains("refresh")) {
            refresh()
            return request(path, method, body, retry = false)
        }

        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty().trim()

        // Сервер віддав HTML (сторінка помилки/блокування) замість JSON.
        if (text.startsWith("<")) {
            throw ApiException("сервер повернув HTML (код $code, $method $path). Початок: ${text.take(80)}")
        }
        val json = if (text.isEmpty()) {
            JSONObject()
        } else {
            try {
                JSONObject(text)
            } catch (e: Exception) {
                throw ApiException("некоректна відповідь (код $code): ${text.take(80)}")
            }
        }

        val err = json.optString("error_message", "")
        if (code !in 200..299 || err.isNotEmpty()) {
            throw ApiException(err.ifEmpty { "HTTP $code" })
        }
        return json
    }

    private fun refresh() {
        val json = request(
            "/user/refresh-token", "POST",
            JSONObject().put("refresh_token", refreshToken),
            retry = false
        )
        accessToken = json.getString("access_token")
    }

    fun login(username: String, password: String): Student {
        val body = JSONObject()
            .put("username", username)
            .put("password", password)
            .put("exponentPushToken", "")
        val json = request("/user/login", "POST", body, retry = false)
        accessToken = json.getString("access_token")
        refreshToken = json.getString("refresh_token")
        return Student(
            fio = json.str("FIO").ifBlank { "Учень" },
            className = json.str("class_name")
        )
    }

    fun logout() {
        try {
            request("/user/logout", "POST", JSONObject().put("exponentPushToken", ""), retry = false)
        } catch (_: Exception) {
            // Навіть якщо сервер не відповів, локально все одно розлогінимось.
        }
        accessToken = null
        refreshToken = null
    }

    /** Уроки та оцінки за один день. */
    fun diary(date: String): List<DayCall> {
        val json = request(
            "/schedule/diary", "POST",
            JSONObject().put("start_date", date).put("end_date", date)
        )
        val day = json.optJSONArray("dates")?.takeIf { it.length() > 0 }?.getJSONObject(0)
            ?: return emptyList()
        return day.optJSONArray("calls")?.mapObj(::parseCall).orEmpty()
    }

    private fun parseCall(o: JSONObject) = DayCall(
        number = o.optInt("call_number"),
        start = o.str("call_time_start"),
        end = o.str("call_time_end"),
        subjects = o.optJSONArray("subjects")?.mapObj { s ->
            Subject(
                name = s.str("subject_name"),
                room = s.str("room"),
                teacher = s.optJSONObject("teacher")?.str("name").orEmpty(),
                marks = s.optJSONArray("lesson")
                    ?.mapObj { it.str("mark") }
                    ?.filter { it.isNotBlank() }
                    .orEmpty(),
                homework = s.optJSONArray("hometask")
                    ?.let { arr -> List(arr.length()) { arr.optString(it) } }
                    ?.filter { it.isNotBlank() && it != "null" }
                    .orEmpty()
            )
        }.orEmpty()
    )

    /** Загальні оцінки і пропуски за період. */
    fun grades(start: String, end: String): Performance {
        val json = request(
            "/schedule/student-performance", "POST",
            JSONObject().put("start_date", start).put("end_date", end)
        )
        val subjects = json.optJSONArray("subjects")?.mapObj { s ->
            SubjectGrades(
                name = s.str("subject_name"),
                marks = s.optJSONArray("marks")
                    ?.mapObj { m -> m.str("value") to m.str("type") }
                    .orEmpty()
            )
        }.orEmpty()
        return Performance(
            subjects = subjects,
            missedLessons = json.optJSONObject("missed")?.optInt("lessons") ?: 0
        )
    }
}
