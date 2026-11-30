/*
 * Copyright 2026 Kestrel AI contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.common

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.app.ApplicationExitInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.google.ai.edge.gallery.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-only crash reporting. Nothing is sent anywhere.
 *
 * When the app crashed the last time it ran (Java exception, native crash, or ANR), the next launch
 * shows a dialog offering to copy a plain-text report to the clipboard, so testers can paste it into
 * a GitHub issue without needing adb.
 */
object CrashReporter {
  private const val TAG = "KestrelCrashReporter"
  private const val PREFS = "kestrel_crash_reporter"
  private const val KEY_LAST_SEEN_EXIT = "last_seen_exit_timestamp"
  private const val JAVA_CRASH_FILE = "last_java_crash.txt"
  private const val LOG_LINES_SCANNED = 6000
  private const val LOG_LINES_KEPT = 400
  private const val MAX_LINE_CHARS = 600

  /** Log tags/keywords relevant to model loading and the TPU/NPU stack. */
  private val RELEVANT =
    Regex(
      "litert|tflite|edgetpu|darwinn|dispatch|npu|tpu|tensor|AGLlm|AGBenchmark|LlmChat|" +
        "AndroidRuntime|DEBUG|libc|lowmemory|OutOfMemory",
      RegexOption.IGNORE_CASE,
    )
  private const val MAX_REPORT_CHARS = 200_000

  /** Records Java/Kotlin stack traces to a file before the default handler kills the process. */
  fun install(context: Context) {
    val appContext = context.applicationContext
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      try {
        val text = buildString {
          appendLine("Thread: ${thread.name}")
          appendLine(Log.getStackTraceString(throwable))
        }
        File(appContext.filesDir, JAVA_CRASH_FILE).writeText(text)
      } catch (_: Throwable) {
        // Never let crash reporting itself interfere with the crash.
      }
      previous?.uncaughtException(thread, throwable)
    }
  }

  /** Shows the "copy crash report" dialog if the previous run ended in an unseen crash. */
  fun showPendingReportIfAny(activity: Activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    try {
      val am = activity.getSystemService(ActivityManager::class.java) ?: return
      val exit =
        am.getHistoricalProcessExitReasons(activity.packageName, 0, 5).firstOrNull {
          it.reason == ApplicationExitInfo.REASON_CRASH ||
            it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
            it.reason == ApplicationExitInfo.REASON_ANR
        } ?: return
      val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      if (exit.timestamp <= prefs.getLong(KEY_LAST_SEEN_EXIT, 0L)) return
      prefs.edit().putLong(KEY_LAST_SEEN_EXIT, exit.timestamp).apply()

      val report = buildReport(activity, exit)
      AlertDialog.Builder(activity)
        .setTitle("The app closed unexpectedly")
        .setMessage(
          "Kestrel AI stopped the last time it ran (${reasonName(exit.reason)}). " +
            "You can copy a crash report and paste it into a GitHub issue to help fix it. " +
            "The report contains technical logs from this app only, not your chats."
        )
        .setPositiveButton("Copy report") { _, _ ->
          val clipboard = activity.getSystemService(ClipboardManager::class.java)
          clipboard?.setPrimaryClip(ClipData.newPlainText("Kestrel AI crash report", report))
          Toast.makeText(activity, "Crash report copied", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("Dismiss", null)
        .show()
    } catch (e: Exception) {
      Log.w(TAG, "Could not check previous exit reason", e)
    }
  }

  private fun buildReport(context: Context, exit: ApplicationExitInfo): String {
    val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date(exit.timestamp))
    val report = buildString {
      appendLine("Kestrel AI crash report")
      appendLine("App: ${BuildConfig.APPLICATION_ID} ${BuildConfig.VERSION_NAME}")
      appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        appendLine("SoC: ${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}")
      }
      appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), build ${Build.ID}")
      appendLine("Exit: ${reasonName(exit.reason)} at $time, status ${exit.status}")
      appendLine("Description: ${exit.description}")
      appendLine("PSS/RSS at exit (KB): ${exit.pss} / ${exit.rss}")

      val javaCrash = File(context.filesDir, JAVA_CRASH_FILE)
      if (exit.reason == ApplicationExitInfo.REASON_CRASH && javaCrash.exists()) {
        appendLine()
        appendLine("--- Java stack trace ---")
        appendLine(javaCrash.readText())
      }
      if (exit.reason == ApplicationExitInfo.REASON_ANR) {
        exit.traceInputStream?.bufferedReader()?.use {
          appendLine()
          appendLine("--- ANR trace ---")
          appendLine(it.readText().take(50_000))
        }
      }
      appendLine()
      appendLine("--- Relevant app log (engine, TPU/NPU, warnings and errors) ---")
      appendLine(readOwnLog())
    }
    return report.take(MAX_REPORT_CHARS)
  }

  /** A diagnostic report that can be copied at any time, e.g. after a hang. */
  fun buildDiagnosticReport(context: Context): String =
    buildString {
        appendLine("Kestrel AI diagnostic log")
        appendLine("App: ${BuildConfig.APPLICATION_ID} ${BuildConfig.VERSION_NAME}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          appendLine("SoC: ${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}")
        }
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), build ${Build.ID}")
        appendLine("TPU: ${NpuRuntime.describe(context)}")
        appendLine()
        val lines = readRawLog(DIAGNOSTIC_LINES_SCANNED)
        appendLine("--- Busiest log tags (last ${lines.size} lines) ---")
        appendLine(busiestTags(lines))
        appendLine()
        appendLine("--- Engine / TPU log ---")
        appendLine(
          lines
            .filter { RELEVANT.containsMatchIn(it) && !it.contains("AGModelManagerViewModel: Allowlist:") }
            .takeLast(LOG_LINES_KEPT)
            .joinToString("\n") { it.take(MAX_LINE_CHARS) }
        )
        appendLine()
        appendLine("--- Last 60 log lines (unfiltered) ---")
        appendLine(lines.takeLast(60).joinToString("\n") { it.take(MAX_LINE_CHARS) })
      }
      .take(MAX_REPORT_CHARS)

  private const val DIAGNOSTIC_LINES_SCANNED = 30000

  // A plain loop: `groupingBy` inlined into buildString's lambda trips a Kotlin compiler bug
  // ("Couldn't load KotlinClass ...$$inlined$groupingBy$1") that breaks clean builds.
  private fun busiestTags(lines: List<String>): String {
    val counts = HashMap<String, Int>()
    for (line in lines) {
      val tag = line.split(Regex("\\s+"), limit = 7).getOrNull(5)?.removeSuffix(":") ?: continue
      counts[tag] = (counts[tag] ?: 0) + 1
    }
    return counts.entries
      .sortedByDescending { it.value }
      .take(15)
      .joinToString("\n") { "${it.value}\t${it.key}" }
  }

  private fun readRawLog(lineCount: Int): List<String> =
    try {
      ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", lineCount.toString())
        .redirectErrorStream(true)
        .start()
        .inputStream
        .bufferedReader()
        .use { it.readLines() }
    } catch (e: Exception) {
      listOf("(log unavailable: ${e.message})")
    }

  /** Copies [buildDiagnosticReport] to the clipboard. */
  fun copyDiagnosticReport(context: Context) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(
      ClipData.newPlainText("Kestrel AI diagnostic log", buildDiagnosticReport(context))
    )
    Toast.makeText(context, "Diagnostic log copied", Toast.LENGTH_SHORT).show()
  }

  /** Apps can read log lines written by their own UID, including from the previous process. */
  fun readOwnLog(): String {
    return try {
      val process =
        ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", LOG_LINES_SCANNED.toString())
          .redirectErrorStream(true)
          .start()
      val lines = process.inputStream.bufferedReader().use { it.readLines() }
      // Keep warnings/errors and lines from the model runtime; skip noisy debug dumps.
      lines
        .filter { line ->
          val level = line.split(Regex("\\s+")).getOrNull(4)
          level == "W" || level == "E" || level == "F" || RELEVANT.containsMatchIn(line)
        }
        .filterNot { it.contains("AGModelManagerViewModel: Allowlist:") }
        .takeLast(LOG_LINES_KEPT)
        .joinToString("\n") { if (it.length > MAX_LINE_CHARS) it.take(MAX_LINE_CHARS) + "…" else it }
    } catch (e: Exception) {
      "(log unavailable: ${e.message})"
    }
  }

  private fun reasonName(reason: Int): String =
    when (reason) {
      ApplicationExitInfo.REASON_CRASH -> "app crash"
      ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
      ApplicationExitInfo.REASON_ANR -> "app not responding"
      else -> "reason $reason"
    }
}
