package com.example.myapplication.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.myapplication.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class AppReportResult(
    val sentViaServer: Boolean,
    val ticketId: String? = null,
    val ackSent: Boolean = false
)

object AppReportSender {
    private const val APP_REPORT_ENDPOINT =
        "https://irisfit-ops-308582077951.asia-northeast3.run.app/webhook/app-report"
    private const val SUPPORT_EMAIL = "sizeryoun@gmail.com"

    suspend fun sendReport(
        context: Context,
        userFeedback: String,
        userContact: String,
        currentScreen: String,
        includeErrorLogs: Boolean = true,
        includeDeviceMeta: Boolean = true
    ): AppReportResult = withContext(Dispatchers.IO) {
        val logs = if (includeErrorLogs) AppErrorReportBuffer.dumpRecentLogs() else ""
        val payload = JSONObject().apply {
            put("userFeedback", userFeedback.trim())
            if (userContact.isNotBlank()) put("userContact", userContact.trim())
            put("currentScreen", currentScreen)
            if (includeDeviceMeta) {
                put("appVersion", BuildConfig.VERSION_NAME)
                put("versionCode", BuildConfig.VERSION_CODE)
                put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
                put("androidVersion", Build.VERSION.RELEASE)
            }
            if (logs.isNotBlank()) put("errorLogs", logs)
        }.toString()

        val serverResult = runCatching {
            val conn = (URL(APP_REPORT_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            AppReportResult(
                sentViaServer = true,
                ticketId = json.optString("ticketId").takeIf { it.isNotBlank() },
                ackSent = json.optBoolean("ackSent", false)
            )
        }.getOrNull()

        if (serverResult != null) return@withContext serverResult

        // Offline fallback: open user's email app prefilled with sanitized diagnostic context
        withContext(Dispatchers.Main) {
            val body = buildString {
                appendLine(userFeedback.trim())
                appendLine()
                appendLine("--- 진단 정보 ---")
                appendLine("화면: $currentScreen")
                if (includeDeviceMeta) {
                    appendLine("버전: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("기기: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}")
                }
                if (logs.isNotBlank()) {
                    appendLine()
                    appendLine(logs.take(1500))
                }
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, "[IrisFit 오류 제보] $currentScreen")
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
        AppReportResult(sentViaServer = false)
    }

    /**
     * Opens the user's email app directly with a clean compose body and attaches a compressed
     * `.zip` diagnostic log file (hidden from the editable body text).
     */
    fun launchFeedbackEmailWithCompressedLog(context: Context): Boolean {
        val logUri = runCatching {
            val dir = File(context.cacheDir, "diag_logs").apply { mkdirs() }
            val zipFile = File(dir, "irisfit_diag_log.zip")
            val diagContent = buildString {
                appendLine("=== IrisFit Diagnostic Log ===")
                appendLine("AppVersion: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                appendLine()
                val recentLogs = AppErrorReportBuffer.dumpRecentLogs()
                if (recentLogs.isNotBlank()) {
                    appendLine(recentLogs)
                } else {
                    appendLine("(No recent runtime errors recorded)")
                }
            }
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                zos.putNextEntry(ZipEntry("irisfit_diagnostic_log.txt"))
                zos.write(diagContent.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        }.getOrNull()

        val subject = "[IrisFit Feedback / Bug Report] v${BuildConfig.VERSION_NAME}"
        if (logUri != null) {
            val emailSelector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "")
                putExtra(Intent.EXTRA_STREAM, logUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                selector = emailSelector
            }
            val launched = runCatching {
                context.startActivity(sendIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        val fallbackIntent = Intent(
            Intent.ACTION_SENDTO,
            Uri.parse("mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}")
        ).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }
}
