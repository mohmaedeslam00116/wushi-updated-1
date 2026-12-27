plugins {
  alias(libs.plugins.kotlin.jvm)
}

kotlin {
  jvmToolchain(11)
}

dependencies {
  api(project(":core:model"))
  api(project(":core:story"))
  api(libs.kotlinx.coroutines.core)
  testImplementation(libs.junit)
}
