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
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.LogSeverity

/**
 * TPU (Google Tensor NPU) settings for LiteRT-LM: which backend to use, engine flags that keep
 * decode work on the TPU, and native log level. The dispatch runtime itself ships in jniLibs
 * (com.google.ai.edge.litert:litert-npu-runtime-google-tensor).
 */
object NpuRuntime {
  private const val TAG = "KestrelNpuRuntime"
  private const val PREFS = "kestrel_npu_runtime"
  private const val KEY_BACKEND = "backend"
  private const val KEY_VERBOSE_LOGS = "verbose_logs"

  /** Generic LiteRT NPU path, loading libLiteRtDispatch_GoogleTensor.so. */
  const val BACKEND_NPU = "npu"
  /** LiteRT-LM's dedicated Google Tensor backend ("GOOGLE_TENSOR_ARTISAN"); experimental. */
  const val BACKEND_GOOGLE_TENSOR = "google_tensor"

  /** Version of the bundled runtime; keep in sync with litertNpuGoogleTensor and LiteRT. */
  const val RUNTIME_VERSION = "2.4.0"

  fun backendMode(context: Context): String =
    context
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .getString(KEY_BACKEND, BACKEND_NPU)
      ?.takeIf { it == BACKEND_NPU || it == BACKEND_GOOGLE_TENSOR } ?: BACKEND_NPU

  fun setBackendMode(context: Context, mode: String) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_BACKEND, mode).apply()
  }

  fun verboseLogs(context: Context): Boolean =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_VERBOSE_LOGS, false)

  /** Sets the engine's native log level: VERBOSE when detailed logs are on, otherwise INFO. */
  fun setVerboseLogs(context: Context, enabled: Boolean) {
    context
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_VERBOSE_LOGS, enabled)
      .apply()
    applyLogLevel(context)
  }

  fun applyLogLevel(context: Context) {
    try {
      Engine.setNativeMinLogSeverity(
        if (verboseLogs(context)) LogSeverity.VERBOSE else LogSeverity.INFO
      )
    } catch (t: Throwable) {
      Log.w(TAG, "Could not set LiteRT-LM log level", t)
    }
  }

  /**
   * LiteRT-LM experimental flags that affect NPU performance. Each can be left at the engine
   * default (null), forced on, or forced off from Settings.
   */
  @OptIn(ExperimentalApi::class)
  enum class TpuFlag(
    val label: String,
    /** Kestrel's default; null leaves the engine default. */
    val kestrelDefault: Boolean?,
    val apply: (Boolean?) -> Unit,
  ) {
    YNNPACK("Fast CPU kernels (YNNPACK)", null, { ExperimentalFlags.enableYnnpack = it }),
    // On a Pixel 11 Pro (Tensor G6), Gemma 3 1B decode went from ~2.6 min to 0.84 s for a short
    // reply with these two on: otherwise each token round-trips the KV cache/mask via the CPU.
    HW_CACHE_UPDATE("KV cache update on TPU", true, { ExperimentalFlags.useHwCacheUpdateForNpu = it }),
    HW_MASKING("Attention masking on TPU", true, { ExperimentalFlags.useHwMaskingForNpu = it }),
    NEON_SAMPLING("NEON greedy sampling", null, { ExperimentalFlags.enableNeonForNpuGreedySampling = it }),
    HW_PLE("Per-layer embeddings on TPU", null, { ExperimentalFlags.useHwPleForNpu = it }),
  }

  /** Effective value: the user's override, else Kestrel's default (null = engine default). */
  fun flagValue(context: Context, flag: TpuFlag): Boolean? =
    flagOverride(context, flag) ?: flag.kestrelDefault

  /** The user's override from Settings; null means "Default". */
  fun flagOverride(context: Context, flag: TpuFlag): Boolean? {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return when (prefs.getString("flag_${flag.name}", "default")) {
      "on" -> true
      "off" -> false
      else -> null
    }
  }

  fun setFlagValue(context: Context, flag: TpuFlag, value: Boolean?) {
    val stored = when (value) { true -> "on"; false -> "off"; null -> "default" }
    context
      .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .edit()
      .putString("flag_${flag.name}", stored)
      .apply()
  }

  private fun applyFlags(context: Context) {
    for (flag in TpuFlag.entries) {
      try {
        flag.apply(flagValue(context, flag))
      } catch (t: Throwable) {
        Log.w(TAG, "Could not set ${flag.name}", t)
      }
    }
  }

  /** The TPU backend chosen in Settings, using the selected dispatch runtime for the NPU path. */
  fun backend(context: Context): Backend {
    applyFlags(context)
    Log.i(TAG, "TPU settings: ${describe(context)}")
    return if (backendMode(context) == BACKEND_GOOGLE_TENSOR) {
      Log.i(TAG, "Using LiteRT-LM Google Tensor backend")
      Backend.GOOGLE_TENSOR()
    } else {
      Backend.NPU(nativeLibraryDir = context.applicationInfo.nativeLibraryDir)
    }
  }

  /** One-line summary for reports. */
  fun describe(context: Context): String =
    "backend=${backendMode(context)}, runtime=$RUNTIME_VERSION, " +
      "verboseLogs=${verboseLogs(context)}, flags=" +
      TpuFlag.entries.joinToString(",") { "${it.name}:${flagValue(context, it) ?: "default"}" }


}
