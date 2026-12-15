import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

// G1: kunci dev Gemini HANYA dari local.properties (gitignored, tidak dicommit).
// Tanpa berkas/kunci: BuildConfig.GEMINI_API_KEY = "" dan aplikasi memakai mock lokal.
val propertiLokal = Properties().apply {
  val berkas = rootProject.file("local.properties")
  if (berkas.exists()) berkas.inputStream().use(::load)
}
val kunciGeminiDev: String = propertiLokal.getProperty("GEMINI_API_KEY", "").orEmpty()
// Login Google: web client ID HANYA dari local.properties (gitignored, tidak
// dicommit). Kosong berarti mode dev (akun lokal); login Google sungguhan
// aktif hanya bila ID terisi + google-services.json terpasang.
val webClientIdGoogle: String = propertiLokal.getProperty("GOOGLE_WEB_CLIENT_ID", "").orEmpty()

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.snsnursery.landscapein"
  // G4: SceneView 3.6.2 = rilis stabil terbaru yang lolos compileSdk 36
  // (4.35.0+ menuntut compileSdk 37 yang belum ada di SDK mesin ini;
  // 4.30–4.34 lolos metadata tetapi butuh Kotlin 2.4 sementara proyek di 2.2).
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.snsnursery.landscapein"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // G1: kunci dev dari local.properties; kosong bila tidak ada (pakai mock lokal).
    buildConfigField(
      "String",
      "GEMINI_API_KEY",
      "\"${kunciGeminiDev.replace("\\", "\\\\").replace("\"", "\\\"")}\""
    )
    // Login Google: web client ID dari local.properties; kosong = mode dev.
    buildConfigField(
      "String",
      "GOOGLE_WEB_CLIENT_ID",
      "\"${webClientIdGoogle.replace("\\", "\\\\").replace("\"", "\\\"")}\""
    )
  }

  // Lane 5 — Product flavors: segmen (mitra vs pusat) x lingkungan
  // (dev/staging/prod). Contoh varian: mitraDevDebug, pusatProdRelease.
  // FileProvider authority memakai packageName dinamis, jadi aman per varian.
  flavorDimensions += listOf("segmen", "lingkungan")
  productFlavors {
    create("mitra") {
      dimension = "segmen"
      applicationIdSuffix = ".mitra"
      buildConfigField("String", "SEGMEN", "\"mitra\"")
    }
    create("pusat") {
      dimension = "segmen"
      buildConfigField("String", "SEGMEN", "\"pusat\"")
    }
    create("dev") {
      dimension = "lingkungan"
      applicationIdSuffix = ".dev"
      versionNameSuffix = "-dev"
      buildConfigField("String", "LINGKUNGAN", "\"dev\"")
    }
    create("staging") {
      dimension = "lingkungan"
      applicationIdSuffix = ".staging"
      versionNameSuffix = "-staging"
      buildConfigField("String", "LINGKUNGAN", "\"staging\"")
    }
    create("prod") {
      dimension = "lingkungan"
      buildConfigField("String", "LINGKUNGAN", "\"prod\"")
    }
  }

  // Rilis: pola env dipertahankan (warisan AI Studio disesuaikan).
  // KEYSTORE_PATH/STORE_PASSWORD/KEY_PASSWORD dari env; fallback =
  // upload-keystore di luar repo (~/.keystore/, BUKAN di git).
  // Nilai dev baca C:\Users\USER\.keystore\upload-key.env (di luar repo).
  signingConfigs {
    create("release") {
      val rumah = System.getProperty("user.home")
      val keystorePath = System.getenv("KEYSTORE_PATH")
        ?: "$rumah/.keystore/landscapein-upload.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // Rilis: minify ON + rules proyek (Room/Moshi/ARCore/CameraX/UiState).
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Login Google via Credential Manager (One Tap) + Firebase Auth.
  // Aktif hanya bila google-services.json + GOOGLE_WEB_CLIENT_ID ada;
  // tanpa itu aplikasi jalan penuh dalam mode dev (akun lokal).
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.playintegrity)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  // G4: AR nyata — SceneView (Filament + ARCore). Berat; biarkan unduhan selesai saat build pertama.
  // `sceneview` = fondasi 3D; `arsceneview` = modul AR (ARSceneView, anchors, plane detection,
  // depth occlusion, light estimation) — satu SDK 4.67.0 yang sama.
  implementation(libs.sceneview)
  implementation(libs.arsceneview)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.room.testing)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
