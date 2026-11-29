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

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import java.io.File
import kotlin.system.exitProcess

/**
 * Chooses which Google Tensor NPU dispatch runtime LiteRT-LM loads.
 *
 * Precompiled Tensor models only run with a dispatch runtime compatible with the compiler that
 * built them. The default runtime ships in the APK's native libraries; older versions are bundled
 * as assets (see `extractNpuRuntimes` in build.gradle.kts) and copied to app storage on first use.
 *
 * A dispatch library stays loaded for the life of the process, so changing the selection requires
 * restarting the app.
 */
object NpuRuntime {
  private const val TAG = "KestrelNpuRuntime"
  private const val PREFS = "kestrel_npu_runtime"
  private const val KEY_SELECTED = "selected"
  private const val ASSET_DIR = "npu_runtimes"

  /** Version of the runtime in jniLibs; keep in sync with litertNpuGoogleTensor. */
  const val DEFAULT_VERSION = "2.4.0"

  /** Every selectable version, default first. */
  val versions: List<String> = listOf(DEFAULT_VERSION, "2.3.2", "2.3.0")

  /** The version this process loaded (or will load). Fixed at first use until restart. */
  @Volatile private var activeVersion: String? = null

  fun selectedVersion(context: Context): String =
    context
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .getString(KEY_SELECTED, DEFAULT_VERSION)
      ?.takeIf { it in versions } ?: DEFAULT_VERSION

  fun setSelectedVersion(context: Context, version: String) {
    context
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_SELECTED, version)
      .commit()
  }

  /** The version the running process uses: the selection at the time of first use. */
  fun activeVersion(context: Context): String =
    activeVersion ?: selectedVersion(context).also { activeVersion = it }

  /** True when the selection differs from what this process already loaded. */
  fun needsRestart(context: Context): Boolean =
    activeVersion?.let { it != selectedVersion(context) } ?: false

  /** An NPU backend that loads the selected dispatch runtime. */
  fun backend(context: Context): Backend = Backend.NPU(nativeLibraryDir = libraryDir(context))

  /** Directory containing libLiteRtDispatch_GoogleTensor.so for the active version. */
  fun libraryDir(context: Context): String {
    val version = activeVersion(context)
    val nativeDir = context.applicationInfo.nativeLibraryDir
    if (version == DEFAULT_VERSION) return nativeDir
    return try {
      val dir = File(context.filesDir, "$ASSET_DIR/$version")
      val assets = context.assets.list("$ASSET_DIR/$version").orEmpty()
      if (assets.isEmpty()) error("no bundled files for NPU runtime $version")
      dir.mkdirs()
      for (name in assets) {
        val target = File(dir, name)
        if (!target.exists()) {
          val tmp = File(dir, "$name.tmp")
          context.assets.open("$ASSET_DIR/$version/$name").use { input ->
            tmp.outputStream().use { input.copyTo(it) }
          }
          tmp.renameTo(target)
        }
      }
      Log.i(TAG, "Using Google Tensor NPU runtime $version from ${dir.absolutePath}")
      dir.absolutePath
    } catch (e: Exception) {
      Log.e(TAG, "Falling back to default NPU runtime; could not prepare $version", e)
      nativeDir
    }
  }

  /** Restarts the app so a newly selected runtime is loaded. */
  fun restartApp(context: Context) {
    val intent =
      context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
      }
    if (intent != null) context.startActivity(intent)
    exitProcess(0)
  }
}
