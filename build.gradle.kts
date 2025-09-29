plugins {
  id("com.android.application") version "8.6.1" apply false
  id("org.jetbrains.kotlin.android") version "2.0.20" apply false
  id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
  id("com.google.dagger.hilt.android") version "2.52" apply false
  id("androidx.navigation.safeargs.kotlin") version "2.8.3" apply false
  id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") version "2.0.1" apply false
}

tasks.register("clean", Delete::class) {
  delete(rootProject.buildDir)
}

