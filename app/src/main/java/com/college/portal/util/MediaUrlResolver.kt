package com.college.portal.util

/** Converts common Google Drive share URLs to direct file URLs for image/PDF viewers. */
object MediaUrlResolver {
    fun direct(url: String): String {
        val value = url.trim()
        if (!value.contains("drive.google.com", ignoreCase = true)) return value
        val id = Regex("/file/d/([A-Za-z0-9_-]+)").find(value)?.groupValues?.getOrNull(1)
            ?: Regex("[?&]id=([A-Za-z0-9_-]+)").find(value)?.groupValues?.getOrNull(1)
        return if (id.isNullOrBlank()) value else "https://drive.google.com/uc?export=download&id=$id"
    }
}
