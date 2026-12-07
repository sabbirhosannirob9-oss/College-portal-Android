package com.college.portal.network

import com.college.portal.Constants
import com.college.portal.model.*
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface SupabaseApiService {
    @GET("rest/v1/students")
    suspend fun loginStudent(
        @Query("student_id") studentIdFilter: String,
        @Query("password_hash") passwordFilter: String,
        @Query("select") select: String = "*"
    ): List<Student>

    @GET("rest/v1/admins")
    suspend fun loginAdmin(
        @Query("admin_username") usernameFilter: String,
        @Query("password_hash") passwordFilter: String,
        @Query("select") select: String = "*"
    ): List<AdminUser>

    @GET("rest/v1/routines")
    suspend fun getRoutines(
        @Query("group_stream") groupFilter: String,
        @Query("order") order: String = "period_number.asc",
        @Query("select") select: String = "*"
    ): List<RoutineItem>

    @GET("rest/v1/notices")
    suspend fun getNotices(
        @Query("order") order: String = "published_at.desc",
        @Query("select") select: String = "*"
    ): List<NoticeItem>

    @GET("rest/v1/college_activities")
    suspend fun getActivityBySlug(
        @Query("slug") slugFilter: String,
        @Query("select") select: String = "*"
    ): List<CollegeActivity>

    @POST("rest/v1/notices")
    suspend fun createNotice(@Body notice: NewNoticeRequest): Response<Unit>

    @DELETE("rest/v1/notices")
    suspend fun deleteNotice(@Query("id") idFilter: String): Response<Unit>

    @POST("rest/v1/routines")
    suspend fun createRoutine(@Body routine: NewRoutineRequest): Response<Unit>

    @POST("rest/v1/students")
    suspend fun registerStudent(@Body student: NewStudentRequest): Response<Unit>
}

interface AppsScriptApiService {
    @GET
    suspend fun getStudentResult(
        @Url url: String = Constants.GOOGLE_SCRIPT_URL,
        @Query("roll") roll: String,
        @Query("group") group: String,
        @Query("exam") exam: String
    ): ResultApiResponse

    @GET
    suspend fun getAvailableSheets(
        @Url url: String = Constants.GOOGLE_SCRIPT_URL,
        @Query("action") action: String = "get_sheets"
    ): SheetListResponse
}

object RetrofitClient {
    val isSupabaseConfigured: Boolean
        get() = !Constants.SUPABASE_URL.contains("YOUR_SUPABASE") &&
                !Constants.SUPABASE_ANON_KEY.contains("YOUR_SUPABASE")

    val isAppsScriptConfigured: Boolean
        get() = !Constants.GOOGLE_SCRIPT_URL.contains("YOUR_GOOGLE_SCRIPT")

    private val supabaseClient: OkHttpClient by lazy {
        val headerInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("apikey", Constants.SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${Constants.SUPABASE_ANON_KEY}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .build()
            chain.proceed(request)
        }
        OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val supabaseService: SupabaseApiService by lazy {
        val baseUrl = if (Constants.SUPABASE_URL.endsWith("/")) {
            Constants.SUPABASE_URL
        } else {
            "${Constants.SUPABASE_URL}/"
        }
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(supabaseClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }

    private val scriptClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val appsScriptService: AppsScriptApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://script.google.com/")
            .client(scriptClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AppsScriptApiService::class.java)
    }
}
