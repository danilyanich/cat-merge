import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

/**
 * The release key lives outside Git, in keystore.properties and keystore/ (see README.md).
 * Without these files, release builds stay unsigned.
 */
val keystoreProperties =
  Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
  }

android {
  namespace = "io.github.danilyanich.catmerge"
  // Compose 1.13 needs at least API 37.1 to compile against.
  compileSdk {
    version = release(37) {
      minorApiLevel = 2
    }
  }

  defaultConfig {
    applicationId = "io.github.danilyanich.catmerge"
    minSdk = 26
    // The tablet runs Android 16 (API 36).
    targetSdk = 36
    versionCode = 5
    versionName = "1.4"
  }

  signingConfigs {
    if (!keystoreProperties.isEmpty) {
      create("release") {
        storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
        storePassword = keystoreProperties.getProperty("storePassword")
        keyAlias = keystoreProperties.getProperty("keyAlias")
        keyPassword = keystoreProperties.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    debug {
      // A test build installs next to the real game and never replaces it.
      applicationIdSuffix = ".debug"
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.findByName("release")
    }
  }

  dependenciesInfo {
    // AGP would add a dependency report to the APK signing block. The report is encrypted for
    // Google Play, so nobody else can read it, and F-Droid and IzzyOnDroid flag it.
    includeInApk = false
    includeInBundle = false
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }

  lint {
    // The tablet runs API 36, so the app targets API 36 on purpose.
    disable += "OldTargetApi"
    // AGP and Gradle stay pinned to the tested pair: AGP 9.5.x with its default Gradle 9.6.0.
    disable += "AndroidGradlePluginVersion"
  }
}

kotlin {
  compilerOptions {
    jvmTarget = JvmTarget.JVM_17
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)

  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.foundation)
  implementation(libs.androidx.compose.animation)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Pure-Java port of Box2D 2.2: no native code and no runtime dependencies.
  implementation(libs.jbox2d)
  // Encodes the saved pile of cats.
  implementation(libs.kotlinx.serialization.json)

  testImplementation(libs.junit)
}

val balanceRounds = providers.gradleProperty("balance")
val dropperRounds = providers.gradleProperty("dropper")
tasks.withType<Test>().configureEach {
  if (balanceRounds.isPresent) {
    val report = layout.buildDirectory.file("reports/balance.md").get().asFile
    systemProperty("balance", balanceRounds.get())
    systemProperty("balance.report", report.absolutePath)
    outputs.file(report)
  }
  if (dropperRounds.isPresent) {
    val report = layout.buildDirectory.file("reports/dropper.md").get().asFile
    systemProperty("dropper", dropperRounds.get())
    systemProperty("dropper.report", report.absolutePath)
    outputs.file(report)
  }
}
