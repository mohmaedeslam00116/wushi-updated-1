plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.wuxialife.wushi.core.datastore"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
}

dependencies {
  api(project(":core:model"))
  api(libs.androidx.datastore.preferences)
  api(libs.kotlinx.coroutines.core)
}
