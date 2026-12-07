package com.college.portal.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object CloudinaryUploader {
    private const val CLOUD_NAME = "awxusvtg"
    private const val UPLOAD_PRESET = "college_unsigned"
    private const val ROOT_FOLDER = "fulbariya-college"
    private const val MAX_UPLOAD_BYTES = 10L * 1024L * 1024L
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    fun upload(context: Context, uri: Uri, subfolder: String = "general"): String {
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val resource = when (mime.lowercase()) {
            "application/pdf" -> "raw"
            "image/jpeg", "image/png", "image/webp", "image/gif" -> "image"
            else -> throw IllegalArgumentException("শুধু JPG, PNG, WEBP, GIF অথবা PDF ফাইল আপলোড করা যাবে।")
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Selected file could not be opened")
        if (bytes.isEmpty()) throw IllegalStateException("Selected file is empty")
        if (bytes.size.toLong() > MAX_UPLOAD_BYTES) throw IllegalArgumentException("ফাইলের আকার ১০ MB-এর মধ্যে হতে হবে।")

        val safeFolder = subfolder.lowercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .ifBlank { "general" }
        val filename = displayName(context, uri).ifBlank {
            if (resource == "raw") "college-document.pdf" else "college-image.${mime.substringAfter('/')}"
        }.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val endpoint = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/$resource/upload"
        val fileBody = bytes.toRequestBody(mime.toMediaType())
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", UPLOAD_PRESET)
            .addFormDataPart("folder", "$ROOT_FOLDER/$safeFolder")
            .addFormDataPart("use_filename", "true")
            .addFormDataPart("unique_filename", "false")
            .addFormDataPart("file", filename, fileBody)
            .build()
        val request = Request.Builder().url(endpoint).post(multipart).build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("Cloudinary upload failed (${response.code}): $body")
            val uploadedUrl = JSONObject(body).optString("secure_url")
            if (!uploadedUrl.startsWith("https://res.cloudinary.com/")) {
                throw IllegalStateException("Cloudinary did not return a valid secure URL")
            }
            return uploadedUrl
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
            }.orEmpty()
        } catch (_: Exception) { "" }
    }
}
