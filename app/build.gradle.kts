plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "com.jok3r.edgebar"
  compileSdk = 37
  defaultConfig {
    applicationId = "com.jok3r.edgebar"
    minSdk = 24
    targetSdk = 35
    versionCode = 2
    versionName = "1.1"
  }

  flavorDimensions += "edition"
  productFlavors {
    create("universal") {
      dimension = "edition"
      buildConfigField("boolean", "HAS_NOTIFICATION_LISTENER", "false")
    }
    create("full") {
      dimension = "edition"
      buildConfigField("boolean", "HAS_NOTIFICATION_LISTENER", "true")
    }
  }

  signingConfigs {
    create("release") {
      val propsFile = file("/home/joker/AndroidWorkspace/PlayStore_Release_EdgeBarPro/keystore/keystore.properties")
      if (propsFile.exists()) {
        val lines = propsFile.readLines().associate {
          val parts = it.split("=", limit = 2)
          parts[0].trim() to parts.getOrElse(1) { "" }.trim()
        }
        storeFile = file(lines["storeFile"] ?: "")
        storePassword = lines["storePassword"]
        keyAlias = lines["keyAlias"]
        keyPassword = lines["keyPassword"]
        enableV1Signing = true
        enableV2Signing = true
        enableV3Signing = true
        enableV4Signing = true
      }
    }
  }

  buildTypes {
    release {
      // Desactivar ofuscación agresiva R8 para evitar falsos positivos heurísticos de Google Play Protect en instalación directa (APK)
      isMinifyEnabled = false
      isShrinkResources = false
      val propsFile = file("/home/joker/AndroidWorkspace/PlayStore_Release_EdgeBarPro/keystore/keystore.properties")
      if (propsFile.exists()) {
        signingConfig = signingConfigs.getByName("release")
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation("androidx.compose.material:material-icons-extended")
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
