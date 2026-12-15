plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.hilt)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.nozomiterasawa.mybilling"
  compileSdk = 36

  defaultConfig {
    // Play Console にアップロードした後は変更できない
    applicationId = "com.nozomiterasawa.mybilling"
    minSdk = 28
    targetSdk = 36
    // Play Console に上げるたびに +1 する
    versionCode = 1
    versionName = "1.0.0"
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  implementation(libs.androidxCoreKtx)
  implementation(libs.androidxActivityCompose)
  implementation(libs.androidxLifecycleViewmodelKtx)
  implementation(libs.androidxLifecycleRuntimeCompose)
  implementation(libs.androidxLifecycleProcess)

  implementation(platform(libs.composeBom))
  implementation(libs.composeUi)
  implementation(libs.composeUiToolingPreview)
  implementation(libs.composeMaterial3)
  debugImplementation(libs.composeUiTooling)

  implementation(libs.hiltAndroid)
  ksp(libs.hiltAndroidCompiler)

  // billing-ktx が billing 本体と com.android.vending.BILLING 権限を持ち込む
  implementation(libs.billingclientKtx)
  implementation(libs.datastorePreferences)
}
