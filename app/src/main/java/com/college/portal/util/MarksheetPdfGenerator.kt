package com.college.portal.util

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.college.portal.R
import com.college.portal.model.StudentResultData
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object MarksheetPdfGenerator {

    fun generateAndSaveMarksheet(context: Context, result: StudentResultData): String? {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerBgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), 110f,
                Color.parseColor("#D84315"),
                Color.parseColor("#F57C00"),
                Shader.TileMode.CLAMP
            )
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#FFF3E0")
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        val sectionTitlePaint = Paint().apply {
            color = Color.parseColor("#D84315")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#141821")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#141821")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val tableHeaderFill = Paint().apply {
            color = Color.parseColor("#FFF3E0")
            style = Paint.Style.FILL
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 105f, headerBgPaint)
        canvas.drawText(
            context.getString(R.string.college_name).uppercase(),
            pageWidth / 2f,
            42f,
            titlePaint
        )
        canvas.drawText(
            "ACADEMIC TRANSCRIPT / PROGRESS REPORT",
            pageWidth / 2f,
            64f,
            subHeaderPaint
        )
        canvas.drawText(
            "Exam: ${result.examSheet ?: "Annual Examination"}",
            pageWidth / 2f,
            84f,
            subHeaderPaint
        )

        val margin = 40f
        var y = 130f
        canvas.drawRect(margin, y, pageWidth - margin, y + 95f, borderPaint)

        y += 22f
        canvas.drawText("Student Name:", margin + 14f, y, boldPaint)
        canvas.drawText(result.name, margin + 110f, y, labelPaint)

        canvas.drawText("Roll No:", pageWidth / 2f + 20f, y, boldPaint)
        canvas.drawText(result.roll, pageWidth / 2f + 80f, y, labelPaint)

        y += 22f
        canvas.drawText("Group / Trade:", margin + 14f, y, boldPaint)
        canvas.drawText(result.group, margin + 110f, y, labelPaint)

        canvas.drawText("Session:", pageWidth / 2f + 20f, y, boldPaint)
        canvas.drawText(result.session ?: "2025-2026", pageWidth / 2f + 80f, y, labelPaint)

        y += 22f
        canvas.drawText("Total Marks:", margin + 14f, y, boldPaint)
        canvas.drawText(result.total, margin + 110f, y, labelPaint)

        canvas.drawText("Final GPA:", pageWidth / 2f + 20f, y, boldPaint)
        canvas.drawText("${result.gpa} (${result.status})", pageWidth / 2f + 80f, y, boldPaint)

        y = 250f
        canvas.drawText("SUBJECT-WISE GRADE & MARKS STATEMENT", pageWidth / 2f, y, sectionTitlePaint)
        y += 16f

        val col1X = margin
        val col2X = margin + 45f
        val col3X = pageWidth - margin - 130f
        val col4X = pageWidth - margin - 65f
        val tableRight = pageWidth - margin
        val rowHeight = 26f

        canvas.drawRect(col1X, y, tableRight, y + rowHeight, tableHeaderFill)
        canvas.drawRect(col1X, y, tableRight, y + rowHeight, borderPaint)
        canvas.drawText("SL", col1X + 12f, y + 17f, boldPaint)
        canvas.drawText("Subject Name", col2X + 8f, y + 17f, boldPaint)
        canvas.drawText("Marks", col3X + 14f, y + 17f, boldPaint)
        canvas.drawText("Grade", col4X + 14f, y + 17f, boldPaint)
        y += rowHeight

        result.subjects.forEachIndexed { index, sub ->
            if (y + rowHeight > pageHeight - 110f) return@forEachIndexed
            canvas.drawRect(col1X, y, tableRight, y + rowHeight, borderPaint)
            canvas.drawText("${index + 1}", col1X + 12f, y + 17f, labelPaint)

            val subLabel = if (sub.isOptional) "${sub.name} [4th / Optional]" else sub.name
            canvas.drawText(subLabel, col2X + 8f, y + 17f, labelPaint)
            canvas.drawText(sub.mark, col3X + 18f, y + 17f, labelPaint)
            canvas.drawText(sub.grade, col4X + 18f, y + 17f, boldPaint)
            y += rowHeight
        }

        y += 20f
        canvas.drawText(
            "Note: Marks above 40 (GP 2.00) in the 4th (Optional) Subject are added to improve Final GPA.",
            margin,
            y,
            labelPaint
        )
        y += 18f
        canvas.drawText(
            "GPA Without 4th Subject: ${result.gpaWithout4th ?: result.gpa}   |   Final GPA: ${result.gpa}",
            margin,
            y,
            boldPaint
        )

        val sigY = pageHeight - 55f
        canvas.drawLine(margin, sigY - 14f, margin + 140f, sigY - 14f, borderPaint)
        canvas.drawText("Class Teacher / Advisor", margin + 12f, sigY, labelPaint)

        canvas.drawLine(pageWidth - margin - 140f, sigY - 14f, pageWidth - margin, sigY - 14f, borderPaint)
        canvas.drawText("Principal / Controller", pageWidth - margin - 125f, sigY, labelPaint)

        pdfDocument.finishPage(page)

        val fileName = "Marksheet_${result.roll}_${System.currentTimeMillis()}.pdf"
        return try {
            val outStream: OutputStream?
            val savedLocation: String

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                )
                outStream = uri?.let { context.contentResolver.openOutputStream(it) }
                savedLocation = "Downloads/$fileName"
            } else {
                val downloadsDir =
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = File(downloadsDir, fileName)
                outStream = FileOutputStream(file)
                savedLocation = file.absolutePath
            }

            outStream?.use { pdfDocument.writeTo(it) }
            pdfDocument.close()
            savedLocation
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }
}
