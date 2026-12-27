plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.google.devtools.ksp)
}

kotlin {
  jvmToolchain(11)
}

dependencies {
  api(libs.moshi.kotlin)
  ksp(libs.moshi.kotlin.codegen)
}
