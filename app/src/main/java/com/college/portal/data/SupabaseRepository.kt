package com.college.portal.data

import com.college.portal.Constants
import com.college.portal.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class BackendException(message: String) : Exception(message)

data class AuthSession(val userId: String, val email: String, val accessToken: String, val refreshToken: String)
data class AdminIdentity(val name: String, val role: String)

object SupabaseRepository {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    // Google Apps Script redirects to script.googleusercontent.com; redirects must remain enabled.
    private val googleClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
    private fun request(path: String, method: String = "GET", payload: String? = null, token: String? = null, prefer: String? = null): Request {
        val b = Request.Builder().url(Constants.SUPABASE_URL.trimEnd('/') + path)
            .addHeader("apikey", Constants.SUPABASE_ANON_KEY)
            .addHeader("Accept", "application/json")
        if (!token.isNullOrBlank()) b.addHeader("Authorization", "Bearer $token")
        if (!prefer.isNullOrBlank()) b.addHeader("Prefer", prefer)
        if (payload != null) b.addHeader("Content-Type", "application/json")
        val body = payload?.toRequestBody(jsonType)
        when (method) {
            "POST" -> b.post(body ?: "{}".toRequestBody(jsonType))
            "PATCH" -> b.patch(body ?: "{}".toRequestBody(jsonType))
            "DELETE" -> b.delete(body)
            else -> b.get()
        }
        return b.build()
    }

    private suspend fun execute(req: Request): String = withContext(Dispatchers.IO) {
        try {
            client.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = try {
                        val j = JSONObject(body)
                        j.optString("message").ifBlank { j.optString("msg").ifBlank { j.optString("error_description").ifBlank { body } } }
                    } catch (_: Exception) { body }
                    val friendly = when (response.code) {
                        400 -> "তথ্য সঠিক নয়: $detail"
                        401 -> "লগইন সেশন বা API Key যাচাই হয়নি। আবার লগইন করুন। ($detail)"
                        403 -> "এই কাজের অনুমতি নেই। Admin/RLS Permission পরীক্ষা করুন।"
                        404 -> "প্রয়োজনীয় Database API বা তথ্য পাওয়া যায়নি। Table/Function নাম পরীক্ষা করুন।"
                        409 -> "একই তথ্য আগে থেকেই আছে। ($detail)"
                        429 -> "অনেক বেশি অনুরোধ করা হয়েছে। কিছুক্ষণ পর চেষ্টা করুন।"
                        in 500..599 -> "Supabase সার্ভারে সমস্যা হচ্ছে (${response.code})। পরে আবার চেষ্টা করুন।"
                        else -> "Backend ${response.code}: $detail"
                    }
                    throw BackendException(friendly)
                }
                body
            }
        } catch (e: BackendException) { throw e }
        catch (e: CancellationException) { throw e }
        catch (e: java.net.UnknownHostException) { throw BackendException("ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। Check your connection.") }
        catch (e: java.net.SocketTimeoutException) { throw BackendException("সার্ভার থেকে উত্তর আসতে দেরি হচ্ছে। নেটওয়ার্ক পরীক্ষা করে আবার চেষ্টা করুন।") }
        catch (e: java.net.ConnectException) { throw BackendException("Supabase সার্ভারে সংযোগ করা যাচ্ছে না। ইন্টারনেট বা Backend URL পরীক্ষা করুন।") }
        catch (e: javax.net.ssl.SSLException) { throw BackendException("নিরাপদ সার্ভার সংযোগ ব্যর্থ হয়েছে। ডিভাইসের Date/Time ও নেটওয়ার্ক পরীক্ষা করুন।") }
        catch (e: Exception) { throw BackendException(e.message ?: "অজানা নেটওয়ার্ক সমস্যা হয়েছে।") }
    }

    suspend fun signIn(email: String, password: String): AuthSession {
        val payload = JSONObject().put("email", email).put("password", password).toString()
        val raw = execute(request("/auth/v1/token?grant_type=password", "POST", payload))
        val j = JSONObject(raw)
        val user = j.optJSONObject("user") ?: throw BackendException("Auth response did not include user")
        val uid = user.optString("id")
        if (uid.isBlank()) throw BackendException("Authentication user ID missing")
        return AuthSession(uid, user.optString("email", email), j.optString("access_token"), j.optString("refresh_token"))
    }

    suspend fun signOut(accessToken: String) {
        if (accessToken.isBlank()) return
        execute(request("/auth/v1/logout", "POST", "{}", accessToken))
    }

    suspend fun refreshSession(refreshToken: String): AuthSession {
        val payload = JSONObject().put("refresh_token", refreshToken).toString()
        val raw = execute(request("/auth/v1/token?grant_type=refresh_token", "POST", payload))
        val j = JSONObject(raw)
        val user = j.optJSONObject("user") ?: throw BackendException("Session refresh did not include user")
        return AuthSession(user.optString("id"), user.optString("email"), j.optString("access_token"), j.optString("refresh_token"))
    }

    suspend fun signUp(email: String, password: String, name: String): AuthSession? {
        val payload = JSONObject().put("email", email).put("password", password)
            .put("data", JSONObject().put("full_name", name)).toString()
        val raw = execute(request("/auth/v1/signup", "POST", payload))
        val j = JSONObject(raw)
        val user = j.optJSONObject("user") ?: j
        val uid = user.optString("id")
        val access = j.optString("access_token")
        if (uid.isBlank() || access.isBlank()) return null // email confirmation is enabled
        return AuthSession(uid, email, access, j.optString("refresh_token"))
    }

    suspend fun verifyStudent(auth: AuthSession): Student {
        // Read only the signed-in student's own profile. RLS policy is added by the SQL migration.
        val path = "/rest/v1/students?auth_user_id=eq.${enc(auth.userId)}&select=*&limit=1"
        val rows = JSONArray(execute(request(path, token = auth.accessToken)))
        if (rows.length() == 0) throw BackendException("এই ইমেইলের সঙ্গে কোনো Student Profile পাওয়া যায়নি। আবেদন অনুমোদিত হয়েছে কি না যাচাই করুন।")
        val r = rows.getJSONObject(0)
        if (!r.optBoolean("is_active", true)) throw BackendException("এই Student Account সাময়িকভাবে নিষ্ক্রিয়। কলেজ কর্তৃপক্ষের সঙ্গে যোগাযোগ করুন।")
        return Student(
            id = first(r, "id"), studentId = first(r, "roll"), fullName = first(r, "name"),
            groupStream = first(r, "group_name").ifBlank { if (first(r, "branch") == "BM") "BMT" else "Science" },
            sessionYear = first(r, "session", "year"), classYear = first(r, "class_name", "year"),
            phone = first(r, "phone"), bloodGroup = first(r, "blood_group"), photoUrl = first(r, "photo_url", "image_url")
        )
    }

    suspend fun verifyAdmin(auth: AuthSession): AdminIdentity {
        val url = "/rest/v1/admins?auth_user_id=eq.${enc(auth.userId)}&is_active=eq.true&select=email,role,is_active"
        val rows = JSONArray(execute(request(url, token = auth.accessToken)))
        if (rows.length() == 0) throw BackendException("এই অ্যাকাউন্টে Admin অনুমতি নেই অথবা অ্যাকাউন্ট নিষ্ক্রিয়।")
        val row = rows.getJSONObject(0)
        val role = row.optString("role").lowercase()
        if (role !in listOf("admin", "super_admin")) throw BackendException("এই অ্যাকাউন্টে Admin Dashboard ব্যবহারের অনুমতি নেই।")
        return AdminIdentity(row.optString("email", "College Admin"), role)
    }

    suspend fun getRegistrationOptions(table: String): List<String> {
        require(table in setOf("classes", "groups", "academic_years", "departments"))
        val activeFilter = if (table == "academic_years") "" else "&is_active=eq.true"
        val rows = JSONArray(execute(request("/rest/v1/$table?select=*&limit=200$activeFilter")))
        val values = mutableListOf<String>()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val value = when (table) {
                "classes" -> first(row, "display_name", "class_name")
                "groups" -> first(row, "display_name", "group_name")
                "academic_years" -> first(row, "start_year", "session")
                else -> first(row, "name")
            }
            if (value.isNotBlank()) values.add(value)
        }
        return values.distinct()
    }

    suspend fun submitRegistration(auth: AuthSession, data: JSONObject) {
        val row = JSONObject(data.toString())
            .put("auth_user_id", auth.userId)
            .put("email", auth.email)
            .put("status", "pending")
        execute(request("/rest/v1/student_registration_requests", "POST", row.toString(), auth.accessToken, "return=representation"))
    }

    suspend fun getNotices(token: String? = null): List<NoticeItem> {
        val raw = execute(request("/rest/v1/notices?select=*&is_active=eq.true&order=notice_date.desc", token = token))
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val x = arr.getJSONObject(i)
            NoticeItem(
                id = first(x, "id"), title = first(x, "title"),
                category = first(x, "category").ifBlank { "General" },
                body = first(x, "details", "body", "content", "description"),
                targetGroup = first(x, "target_group").ifBlank { "ALL" },
                attachmentUrl = first(x, "file_url", "image_url", "attachment_url").ifBlank { null },
                attachmentType = if (first(x, "file_url").isNotBlank()) "PDF" else "IMAGE",
                publishedAt = first(x, "notice_date", "created_at")
            )
        }
    }

    suspend fun getRoutines(group: String, token: String? = null): List<RoutineItem> {
        val tables = listOf("class_routines_v2", "class_routines")
        var last: Exception? = null
        for (table in tables) {
            try {
                val raw = execute(request("/rest/v1/$table?select=*&is_active=eq.true", token = token))
                val arr = JSONArray(raw)
                val output = mutableListOf<RoutineItem>()
                for (i in 0 until arr.length()) {
                    val row = arr.getJSONObject(i)
                    val rowGroup = first(row, "group_name", "group", "branch")
                    if (rowGroup.isNotBlank() && !sameGroup(rowGroup, group)) continue
                    val rawData = row.opt("routine_data")
                    val slots = when (rawData) {
                        is JSONArray -> rawData
                        is JSONObject -> JSONArray().put(rawData)
                        is String -> try { JSONArray(rawData) } catch (_: Exception) { JSONArray() }
                        else -> JSONArray()
                    }
                    if (slots.length() > 0) {
                        for (j in 0 until slots.length()) {
                            val slot = slots.optJSONObject(j) ?: continue
                            output.add(RoutineItem(
                                id = first(row, "id"), groupStream = rowGroup.ifBlank { group },
                                dayOfWeek = first(slot, "day", "day_name", "day_of_week").ifBlank { first(row, "day_name", "day_of_week") },
                                periodNumber = slot.optInt("period", slot.optInt("period_number", j + 1)),
                                timeSlot = first(slot, "time", "time_slot", "start_time"),
                                subjectName = first(slot, "subject", "subject_name", "title").ifBlank { first(row, "title") },
                                teacherName = first(slot, "teacher", "teacher_name"),
                                roomNumber = first(slot, "room", "room_number")
                            ))
                        }
                    } else {
                        output.add(RoutineItem(
                            id = first(row, "id"), groupStream = rowGroup.ifBlank { group },
                            dayOfWeek = first(row, "day_name", "day_of_week"), periodNumber = row.optInt("period_number", 1),
                            timeSlot = first(row, "time_slot"), subjectName = first(row, "title", "subject_name"),
                            teacherName = first(row, "teacher_name"), roomNumber = first(row, "room_number")
                        ))
                    }
                }
                if (output.isNotEmpty()) return output
            } catch (e: Exception) { last = e }
        }
        if (last != null) throw last
        return emptyList()
    }

    suspend fun invokeFunction(name: String, token: String, payload: JSONObject = JSONObject()): String =
        execute(request("/functions/v1/$name", "POST", payload.toString(), token))

    suspend fun createNotice(token: String, payload: JSONObject): String {
        val row = JSONObject().put("title", payload.optString("title"))
            .put("details", payload.optString("body"))
            .put("category", payload.optString("category", "Academic"))
            .put("is_active", payload.optBoolean("is_active", true))
        val attachment = payload.optString("attachment_url")
        if (attachment.isNotBlank()) {
            if (payload.optString("attachment_type") == "PDF") row.put("file_url", attachment) else row.put("image_url", attachment)
        }
        return execute(request("/rest/v1/notices", "POST", row.toString(), token, "return=representation"))
    }

    suspend fun addRoutine(token: String, payload: JSONObject): String {
        val slot = JSONObject().put("day", payload.optString("day_of_week"))
            .put("period", payload.optInt("period_number", 1)).put("time", payload.optString("time_slot"))
            .put("subject", payload.optString("subject_name")).put("teacher", payload.optString("teacher_name"))
            .put("room", payload.optString("room_number"))
        val row = JSONObject().put("title", "${payload.optString("class_name")} • ${payload.optString("group_name")} Routine")
            .put("class_name", payload.optString("class_name")).put("group_name", payload.optString("group_name"))
            .put("routine_data", JSONArray().put(slot)).put("is_active", true)
        return execute(request("/rest/v1/class_routines_v2", "POST", row.toString(), token, "return=representation"))
    }


    suspend fun getGoogleExamSheets(): List<String> = withContext(Dispatchers.IO) {
        val endpoint = Constants.GOOGLE_SCRIPT_URL
        if (endpoint.isBlank()) throw BackendException("Google Results API URL সেট করা হয়নি।")
        try {
            val req = Request.Builder().url(endpoint).get().build()
            googleClient.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw BackendException("Results API error (${response.code})")
                val root = JSONObject(body)
                val list = root.optJSONArray("exams") ?: root.optJSONArray("sheets")
                    ?: root.optJSONArray("data") ?: JSONArray()
                val values = (0 until list.length()).mapNotNull { i ->
                    val value = list.optString(i).trim().takeIf { it.isNotBlank() && it != "null" }
                    value
                }.distinct()
                if (values.isEmpty()) throw BackendException(root.optString("message").ifBlank { "কোনো পরীক্ষার শিট পাওয়া যায়নি।" })
                values
            }
        } catch (e: BackendException) { throw e }
        catch (e: CancellationException) { throw e }
        catch (e: java.net.UnknownHostException) { throw BackendException("ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না।") }
        catch (e: java.net.SocketTimeoutException) { throw BackendException("Results API উত্তর দিতে দেরি করছে।") }
        catch (e: Exception) { throw BackendException("Results API থেকে পরীক্ষার তালিকা আনা যায়নি: ${e.message ?: "Unknown error"}") }
    }

    suspend fun getGoogleStudentResult(roll: String, examSheet: String): StudentResultData = withContext(Dispatchers.IO) {
        if (roll.isBlank()) throw BackendException("শিক্ষার্থীর রোল লিখুন।")
        if (examSheet.isBlank()) throw BackendException("পরীক্ষা নির্বাচন করুন।")
        try {
            val separator = if (Constants.GOOGLE_SCRIPT_URL.contains("?")) "&" else "?"
            val url = Constants.GOOGLE_SCRIPT_URL + separator +
                "exam_sheet=" + enc(examSheet) + "&roll=" + enc(roll)
            val req = Request.Builder().url(url).get().build()
            googleClient.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw BackendException("Results API error (${response.code})")
                val outer = JSONObject(body)
                val apiStatus = outer.optString("status")
                if ((outer.has("success") && !outer.optBoolean("success", true)) ||
                    apiStatus.equals("error", true) || apiStatus.equals("failed", true)) {
                    throw BackendException(outer.optString("message").ifBlank { "এই রোলের কোনো ফলাফল পাওয়া যায়নি।" })
                }
                val root = outer.optJSONObject("data") ?: outer.optJSONObject("result") ?: outer
                val arr = root.optJSONArray("subjects") ?: root.optJSONArray("subject_results") ?: JSONArray()
                val subjects = (0 until arr.length()).mapNotNull { i ->
                    val item = arr.optJSONObject(i) ?: return@mapNotNull null
                    val name = first(item, "name", "subject", "subject_name", "subject_title")
                    if (name.isBlank()) return@mapNotNull null
                    val p1 = first(item, "paper_one", "paper1", "paper_1", "first_paper", "1st_paper", "paper_1_marks", "cq_marks")
                    val p2 = first(item, "paper_two", "paper2", "paper_2", "second_paper", "2nd_paper", "paper_2_marks", "mcq_marks")
                    SubjectMark(
                        name = name,
                        mark = first(item, "total_mark", "total_marks", "mark", "marks", "total"),
                        grade = first(item, "grade", "letter_grade").ifBlank { "-" },
                        isOptional = item.optBoolean("is_optional", item.optBoolean("is_4th", item.optBoolean("is_4th_subject", false))),
                        paperOne = p1,
                        paperTwo = p2,
                        gradePoint = first(item, "point", "grade_point", "gpa")
                    )
                }
                val resultStatus = first(root, "result_status", "status").ifBlank { "PASSED" }
                return@withContext StudentResultData(
                    examSheet = first(root, "exam_sheet", "exam_name").ifBlank { examSheet },
                    roll = first(root, "roll", "student_roll").ifBlank { roll },
                    name = first(root, "name", "student_name", "full_name").ifBlank { "Unknown Student" },
                    group = first(root, "group", "group_name", "branch"),
                    session = first(root, "session", "academic_session"),
                    total = first(root, "grand_total", "total", "total_marks").ifBlank { "0" },
                    gpaWithout4th = first(root, "gpa_without_4th", "gpa_without_optional", "gpa"),
                    gpa = first(root, "final_gpa", "gpa").ifBlank { "0.00" },
                    status = resultStatus,
                    subjects = subjects
                )
            }
        } catch (e: BackendException) { throw e }
        catch (e: CancellationException) { throw e }
        catch (e: java.net.UnknownHostException) { throw BackendException("ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না।") }
        catch (e: java.net.SocketTimeoutException) { throw BackendException("Results API উত্তর দিতে দেরি করছে।") }
        catch (e: Exception) { throw BackendException("রেজাল্ট লোড করা যায়নি: ${e.message ?: "Unknown error"}") }
    }

    suspend fun getPublishedResult(roll: String, examName: String, groupName: String, className: String = "", year: String = "", branch: String = ""): StudentResultData {
        val payload = JSONObject().put("p_roll", roll).put("p_exam_name", examName).put("p_group_name", groupName)
            .put("p_class_name", className).put("p_year", year).put("p_branch", branch)
        val raw = execute(request("/rest/v1/rpc/get_published_student_result_filtered", "POST", payload.toString()))
        val root = JSONObject(raw)
        if (!root.optBoolean("success", true)) throw BackendException(root.optString("message", "No published result found"))
        val subjectsJson = root.optJSONArray("subjects") ?: JSONArray()
        val subjects = (0 until subjectsJson.length()).map { i ->
            val x = subjectsJson.getJSONObject(i)
            SubjectMark(x.optString("name"), x.optString("mark"), x.optString("grade"), x.optBoolean("is_optional"))
        }
        return StudentResultData(
            examSheet = root.optString("exam_name", examName), roll = root.optString("roll", roll),
            name = root.optString("name"), group = root.optString("group_name"), session = root.optString("session"),
            total = root.optString("total_marks"), gpaWithout4th = root.optString("gpa_without_optional", root.optString("gpa")),
            gpa = root.optString("gpa"), status = root.optString("status", "PUBLISHED"), subjects = subjects
        )
    }

    suspend fun manageStudentAccount(token: String, studentId: String, action: String, newPassword: String? = null): String {
        require(action in setOf("suspend", "reactivate", "reset_password"))
        val payload = JSONObject().put("student_id", studentId).put("action", action)
        if (action == "reset_password") payload.put("new_password", newPassword ?: "")
        return invokeFunction("manage-student-account", token, payload)
    }

    suspend fun publishResult(token: String, resultId: Long, publish: Boolean, adminUserId: String): String {
        val formatter = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        val row = JSONObject().put("is_published", publish).put("status", if (publish) "published" else "draft")
            .put("published_at", if (publish) formatter.format(java.util.Date()) else JSONObject.NULL)
            .put("published_by", if (publish) adminUserId else JSONObject.NULL)
        return execute(request("/rest/v1/results?id=eq.$resultId", "PATCH", row.toString(), token, "return=representation"))
    }

    suspend fun deleteNotice(token: String, noticeId: Long): String =
        execute(request("/rest/v1/notices?id=eq.$noticeId", "DELETE", null, token, "return=representation"))

    suspend fun createStudent(token: String, payload: JSONObject): String = invokeFunction("create-student-account", token, payload)
    suspend fun registrations(token: String, status: String = "pending"): JSONArray {
        if (token.isBlank()) throw BackendException("Admin session পাওয়া যায়নি। আবার Admin Login করুন।")
        // Read directly from PostgREST; admin visibility is enforced by the existing RLS policy.
        val safeStatus = enc(status)
        val path = "/rest/v1/student_registration_requests?select=*&status=eq.$safeStatus&order=created_at.desc&limit=100&offset=0"
        return try { JSONArray(execute(request(path, token = token))) }
        catch (e: Exception) {
            throw BackendException("Pending Registration load হয়নি: ${e.message ?: "Database request failed"}")
        }
    }
    suspend fun reviewRegistration(token: String, requestId: Long, decision: String, note: String): String =
        invokeFunction("review-student-registration", token, JSONObject().put("request_id", requestId).put("decision", decision).put("admin_note", note))
    suspend fun sendPush(token: String, title: String, body: String, targetType: String, targetId: Long? = null): String {
        val payload = JSONObject().put("title", title).put("body", body)
            .put("notification_type", "general").put("target_type", targetType)
        if (targetId != null) payload.put("target_id", targetId)
        return invokeFunction("send-push", token, payload)
    }

    suspend fun setSiteSetting(token: String, key: String, value: String, description: String = "") {
        val row = JSONObject().put("key", key).put("value", value).put("description", description)
        execute(request("/rest/v1/site_settings?on_conflict=key", "POST", JSONArray().put(row).toString(), token, "resolution=merge-duplicates,return=minimal"))
    }

    suspend fun saveDepartmentHead(token: String, id: Long?, payload: JSONObject): String {
        return if (id != null && id > 0) execute(request("/rest/v1/department_heads?id=eq.$id", "PATCH", payload.toString(), token, "return=representation"))
        else execute(request("/rest/v1/department_heads", "POST", payload.toString(), token, "return=representation"))
    }

    suspend fun insertManagedRow(token: String, table: String, payload: JSONObject): String {
        require(table in setOf("bncc_members", "scouts_members", "gallery", "news", "calendar_events", "notices", "class_routines_v2", "quick_cards", "departments"))
        return execute(request("/rest/v1/$table", "POST", payload.toString(), token, "return=representation"))
    }

    suspend fun updateManagedRow(token: String, table: String, id: Long, payload: JSONObject): String {
        require(table in setOf("bncc_members", "scouts_members", "gallery", "news", "calendar_events", "department_heads", "notices", "class_routines_v2", "quick_cards", "departments"))
        require(id > 0)
        return execute(request("/rest/v1/$table?id=eq.$id", "PATCH", payload.toString(), token, "return=representation"))
    }

    suspend fun deleteManagedRow(token: String, table: String, id: Long): String {
        require(table in setOf("bncc_members", "scouts_members", "gallery", "news", "calendar_events", "department_heads", "notices", "class_routines_v2", "quick_cards", "departments"))
        require(id > 0)
        return execute(request("/rest/v1/$table?id=eq.$id", "DELETE", null, token, "return=representation"))
    }

    suspend fun getStudentDashboard(token: String): String = invokeFunction("get-student-dashboard", token)

    suspend fun getTableRows(table: String, token: String? = null): JSONArray {
        require(table in setOf("departments", "department_heads", "site_settings", "classes", "groups", "academic_years", "students", "bncc_members", "scouts_members", "gallery", "news", "calendar_events", "notices", "class_routines_v2", "quick_cards", "departments"))
        return JSONArray(execute(request("/rest/v1/$table?select=*", token = token)))
    }

    suspend fun getSiteSettings(token: String? = null): Map<String, String> {
        val rows = getTableRows("site_settings", token)
        return (0 until rows.length()).mapNotNull { i ->
            val row = rows.optJSONObject(i) ?: return@mapNotNull null
            val key = row.optString("key")
            if (key.isBlank()) null else key to row.optString("value").takeUnless { it == "null" }.orEmpty()
        }.toMap()
    }

    private fun extractArray(raw: String, vararg keys: String): JSONArray {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        val obj = JSONObject(trimmed)
        for (key in keys) {
            val v = obj.opt(key)
            if (v is JSONArray) return v
        }
        return JSONArray()
    }

    private fun sameGroup(a: String, b: String): Boolean {
        fun normalize(v: String) = when (v.trim().lowercase()) {
            "business studies", "business" -> "business"
            "bmt", "bm-general", "bm" -> "bm"
            else -> v.trim().lowercase()
        }
        return normalize(a) == normalize(b)
    }

    private fun first(j: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = j.opt(k)
            if (v != null && v != JSONObject.NULL) {
                val s = v.toString()
                if (s.isNotBlank() && s != "null") return s
            }
        }
        return ""
    }
}
