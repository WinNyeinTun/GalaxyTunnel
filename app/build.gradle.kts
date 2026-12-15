import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.net.HttpURLConnection
import java.net.URI

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.galaxytunnel.vpn"
    minSdk = 24
    targetSdk = 36
    versionCode = 2
    versionName = "1.1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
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
      isMinifyEnabled = false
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
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(files(resolveXrayCoreAar()))
  implementation(libs.okhttp)
  implementation(libs.zxing.core)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

fun downloadFileWithRedirects(urlStr: String, targetFile: File) {
  targetFile.parentFile?.mkdirs()
  var currentUrl = urlStr
  var redirects = 0
  while (redirects < 10) {
    val conn = (URI(currentUrl).toURL().openConnection() as HttpURLConnection).apply {
      instanceFollowRedirects = false
      connectTimeout = 20000
      readTimeout = 60000
      setRequestProperty("User-Agent", "GalaxyTunnel-Gradle/1.0")
    }
    val code = conn.responseCode
    if (code in listOf(301, 302, 303, 307, 308)) {
      val loc = conn.getHeaderField("Location") ?: error("Redirect without Location for $currentUrl")
      currentUrl = URI(currentUrl).resolve(loc).toString()
      conn.disconnect()
      redirects++
      continue
    }
    if (code != 200) {
      conn.disconnect()
      error("HTTP $code downloading $currentUrl")
    }
    val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")
    conn.inputStream.use { input ->
      tmp.outputStream().use { output -> input.copyTo(output, bufferSize = 65536) }
    }
    conn.disconnect()
    if (targetFile.exists()) targetFile.delete()
    if (!tmp.renameTo(targetFile)) {
      tmp.copyTo(targetFile, overwrite = true)
      tmp.delete()
    }
    return
  }
  error("Too many redirects for $urlStr")
}

fun resolveXrayCoreAar(): File {
  val localOverride = file("libs/libv2ray.aar")
  if (localOverride.exists() && localOverride.length() > 1_000_000L) {
    return localOverride
  }
  val cachedAar = layout.buildDirectory.file("xray-libs/libv2ray.aar").get().asFile
  if (!cachedAar.exists() || cachedAar.length() < 1_000_000L) {
    val url = "https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.11/libv2ray.aar"
    println("Fetching AndroidLibXrayLite v26.12.11 -> ${cachedAar.absolutePath}")
    downloadFileWithRedirects(url, cachedAar)
  }
  return cachedAar
}

tasks.register("fetchGeoAssets") {
  group = "galaxy"
  description = "Download latest Loyalsoldier geoip.dat and geosite.dat into app/src/main/assets"
  doLast {
    val assetsDir = file("src/main/assets")
    val geoFiles = listOf(
      "geoip.dat" to "https://github.com/Loyalsoldier/v2ray-rules-dat/releases/latest/download/geoip.dat",
      "geosite.dat" to "https://github.com/Loyalsoldier/v2ray-rules-dat/releases/latest/download/geosite.dat",
    )
    for ((name, url) in geoFiles) {
      val target = File(assetsDir, name)
      if (!target.exists() || target.length() < 100_000L) {
        println("Downloading $url -> ${target.absolutePath}")
        downloadFileWithRedirects(url, target)
      }
      println("$name ready: ${target.length()} bytes (${String.format("%.2f", target.length() / 1048576.0)} MB)")
    }
  }
}

