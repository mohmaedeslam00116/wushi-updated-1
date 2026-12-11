plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.wuxialife.wushi.core.designsystem"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
  }
}

dependencies {
  api(project(":core:model"))
  api(project(":core:story"))
  api(project(":core:engine"))
  api(project(":core:data"))
  api(platform(libs.androidx.compose.bom))
  api(libs.androidx.core.ktx)
  api(libs.androidx.compose.ui)
  api(libs.androidx.compose.ui.graphics)
  api(libs.androidx.compose.ui.tooling.preview)
  api(libs.androidx.compose.material3)
  api(libs.androidx.compose.material.icons.core)
  api(libs.androidx.compose.material.icons.extended)
  api(libs.androidx.lifecycle.runtime.compose)
  api(libs.androidx.navigation.compose)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
