// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
}

allprojects {
  val customBuildDir = file("${System.getProperty("user.home")}/.android-builds/CB350Link/${project.name}")
  layout.buildDirectory.set(customBuildDir)
}

