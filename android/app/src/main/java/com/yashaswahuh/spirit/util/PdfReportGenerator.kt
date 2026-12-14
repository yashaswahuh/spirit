package com.yashaswahuh.spirit.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.yashaswahuh.spirit.data.model.CourseEntity
import com.yashaswahuh.spirit.data.model.ProfileEntity
import com.yashaswahuh.spirit.data.model.TermEntity
import com.yashaswahuh.spirit.engine.AttendanceStats
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

object PdfReportGenerator {

    fun generateAndShareAttendanceReport(
        context: Context,
        profile: ProfileEntity?,
        term: TermEntity?,
        courses: List<CourseEntity>,
        statsByCourse: Map<String, AttendanceStats>
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#4B5563")
            textSize = 11f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#4F46E5")
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 10.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("Spirit Attendance Report", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(
            "Student: ${profile?.name ?: "Student"}  •  Term: ${term?.name ?: "Current Term"}  •  Date: ${LocalDate.now()}",
            40f,
            y,
            subtitlePaint
        )
        y += 24f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 20f

        canvas.drawText("Code", 40f, y, headerPaint)
        canvas.drawText("Subject", 110f, y, headerPaint)
        canvas.drawText("Att / Cond", 340f, y, headerPaint)
        canvas.drawText("Percentage", 425f, y, headerPaint)
        canvas.drawText("Status", 500f, y, headerPaint)
        y += 10f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f

        var totalAtt = 0
        var totalCond = 0
        for (c in courses) {
            if (y > 780f) break
            val st = statsByCourse[c.id] ?: continue
            totalAtt += st.attended
            totalCond += st.conducted
            val statusText = if (st.conducted == 0) "Fresh" else if (st.isInDanger) "Need ${st.mustAttend}" else "Safe (+${st.safeBunks})"
            canvas.drawText(c.code.ifBlank { "-" }.take(10), 40f, y, bodyPaint)
            canvas.drawText(c.name.take(32), 110f, y, bodyPaint)
            canvas.drawText("${st.attended} / ${st.conducted}", 340f, y, bodyPaint)
            canvas.drawText("${"%.1f".format(st.percentage)}%", 425f, y, bodyPaint)
            canvas.drawText(statusText, 500f, y, bodyPaint)
            y += 20f
        }

        y += 8f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 22f
        val overallPct = if (totalCond > 0) (totalAtt.toDouble() / totalCond) * 100.0 else 100.0
        canvas.drawText(
            "Overall Total: $totalAtt / $totalCond (${"%.1f".format(overallPct)}%)",
            40f,
            y,
            headerPaint
        )

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "spirit-attendance-report-${LocalDate.now()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Attendance Report (PDF)").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
