/*
 * Copyright 2025 Google LLC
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

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.protobuf)
  alias(libs.plugins.hilt.application)
  alias(libs.plugins.oss.licenses)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.google.ai.edge.gallery"
  compileSdk { this.version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "io.github.kestrelmobileai.kestrel"
    minSdk = 31
    targetSdk = 37
    // CI can override for Play uploads, which need a higher code each time.
    versionCode = (project.findProperty("kestrelVersionCode") as String?)?.toInt() ?: 54
    versionName = "0.1.0"

    // Hugging Face sign-in redirect scheme; must match ProjectConfig.redirectUri
    // (the application ID). Overridden for the debug build type below.
    manifestPlaceholders["appAuthRedirectScheme"] = "io.github.kestrelmobileai.kestrel"
    manifestPlaceholders["applicationName"] = "com.google.ai.edge.gallery.GalleryApplication"
    manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"

    buildConfigField("String", "FEEDBACK_API_KEY", "\"\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // Kestrel AI targets 64-bit ARM phones (Pixel / Tensor) only; drops x86 emulator libs.
    ndk { abiFilters += listOf("arm64-v8a") }
  }

  // Shared, publicly committed development key so every test build (local or CI) can update
  // the previous one in place. NOT for Play Store releases: those need a private upload key.
  signingConfigs {
    getByName("debug") {
      storeFile = file("kestrel-dev.keystore")
      storePassword = "kestrel-dev"
      keyAlias = "kestrel-dev"
      keyPassword = "kestrel-dev"
    }
    // Play Store upload key. Never committed: provided by CI secrets or a local
    // keystore.properties-style environment. Without it, release builds are unsigned.
    val uploadStore = System.getenv("KESTREL_UPLOAD_STORE_FILE")
    if (!uploadStore.isNullOrBlank()) {
      create("upload") {
        storeFile = file(uploadStore)
        storePassword = System.getenv("KESTREL_UPLOAD_STORE_PASSWORD")
        keyAlias = System.getenv("KESTREL_UPLOAD_KEY_ALIAS")
        keyPassword = System.getenv("KESTREL_UPLOAD_KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    // Test builds (GitHub releases, shared public key) install as a separate app
    // "Kestrel AI Dev" so they never collide with the Play Store version.
    debug {
      applicationIdSuffix = ".dev"
      versionNameSuffix = "-dev"
      manifestPlaceholders["appAuthRedirectScheme"] = "io.github.kestrelmobileai.kestrel.dev"
    }
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Signed with the private upload key when configured; never with the public dev key.
      signingConfig = signingConfigs.findByName("upload")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  packaging {
    jniLibs {
      pickFirsts.add("**/liblitertlm_jni.so")
      // LiteRT finds the NPU dispatch library by listing nativeLibraryDir, so native libs must be
      // extracted to disk rather than loaded from inside the APK.
      useLegacyPackaging = true
    }
  }

  // Bundle Kestrel's model list (single source of truth in the repo) as an app asset,
  // used as an offline fallback on first launch.
  sourceSets { getByName("main") { assets.srcDir("../../../model_allowlists/kestrel") } }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_11)
    freeCompilerArgs.addAll("-Xskip-metadata-version-check")
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.compose.navigation)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlin.reflect)
  implementation(libs.material.icon.extended)
  implementation(libs.androidx.work.runtime)
  implementation(libs.androidx.datastore)
  implementation(libs.com.google.code.gson)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.security.crypto)
  implementation(libs.androidx.webkit)
  // Previously pulled in transitively by Firebase; used by Skills folder import.
  implementation("androidx.documentfile:documentfile:1.1.0")
  implementation(libs.litertlm)
  // Google Tensor (Pixel) TPU runtime: libLiteRtDispatch_GoogleTensor.so + vendor lib declarations.
  implementation(libs.litert.npu.google.tensor)
  implementation(libs.commonmark)
  implementation(libs.richtext)
  implementation(libs.camerax.core)
  implementation(libs.camerax.camera2)
  implementation(libs.camerax.lifecycle)
  implementation(libs.camerax.view)
  implementation(libs.openid.appauth)
  implementation(libs.androidx.splashscreen)
  implementation(libs.protobuf.javalite)
  implementation(libs.protobuf.kotlin.lite)
  implementation(libs.hilt.android)
  implementation(libs.hilt.navigation.compose)
  implementation(libs.play.services.oss.licenses)
  implementation(libs.androidx.exifinterface)
  implementation(libs.moshi.kotlin)
  ksp(libs.hilt.android.compiler)
  ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0")
  annotationProcessor("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0")
  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.hilt.android.testing)
  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.ui.test.manifest)
  ksp(libs.moshi.kotlin.codegen)
  implementation(libs.mlkit.genai.prompt)
  implementation(libs.mcp.kotlin.sdk)
  implementation(libs.ktor.client.android)
  implementation(libs.ktor.client.core)
  implementation(libs.tasks.vision)
  implementation(libs.tasks.retrieval)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.coil.compose)
  implementation(libs.androidx.xr.projected)
  implementation(libs.mlkit.genai.common)
  implementation(libs.mlkit.genai.speech.recognition)
  implementation(libs.mlkit.genai.text.to.speech)
  implementation(libs.mlkit.genai.schema)
  ksp(libs.mlkit.genai.schema.compiler)
  implementation(libs.tasks.audio)
  implementation(libs.androidx.pdf.core)
  implementation(libs.androidx.pdf.document.service)
}

configurations.all { resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0") }

protobuf {
  protoc { artifact = "com.google.protobuf:protoc:4.26.1" }
  generateProtoTasks {
    all().forEach { task ->
      task.builtins {
        create("java") { option("lite") }
        create("kotlin") { option("lite") }
      }
    }
  }
}
