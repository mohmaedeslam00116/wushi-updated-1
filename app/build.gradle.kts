plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.androidx.baselineprofile)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.wuxialife.wushi"
    minSdk = 24
    targetSdk = 36
    versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    val envKeystorePath = System.getenv("KEYSTORE_PATH")
    val envStorePassword = System.getenv("STORE_PASSWORD") ?: "android"
    val envKeyAlias = System.getenv("KEY_ALIAS") ?: "androiddebugkey"
    val envKeyPassword = System.getenv("KEY_PASSWORD") ?: "android"

    if (!envKeystorePath.isNullOrBlank() && file(envKeystorePath).exists()) {
      create("release") {
        storeFile = file(envKeystorePath)
        storePassword = envStorePassword
        keyAlias = envKeyAlias
        keyPassword = envKeyPassword
      }
      getByName("debug") {
        storeFile = file(envKeystorePath)
        storePassword = envStorePassword
        keyAlias = envKeyAlias
        keyPassword = envKeyPassword
      }
    } else {
      val debugKeystoreFile = file("${rootDir}/debug.keystore")
      if (debugKeystoreFile.exists()) {
        getByName("debug") {
          storeFile = debugKeystoreFile
          storePassword = "android"
          keyAlias = "androiddebugkey"
          keyPassword = "android"
        }
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
    }
    debug {
      signingConfig = signingConfigs.getByName("debug")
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

dependencies {
  implementation(project(":core:model"))
  implementation(project(":core:story"))
  implementation(project(":core:engine"))
  implementation(project(":core:database"))
  implementation(project(":core:datastore"))
  implementation(project(":core:data"))
  implementation(project(":core:designsystem"))

  implementation(project(":feature:life"))
  implementation(project(":feature:cultivation"))
  implementation(project(":feature:people"))
  implementation(project(":feature:activities"))
  implementation(project(":feature:profile"))
  implementation(project(":feature:settings"))

  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.profileinstaller)
  baselineProfile(project(":baselineprofile"))
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)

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
}
