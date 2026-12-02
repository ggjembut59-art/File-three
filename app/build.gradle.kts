plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.solin.crosshair"
    compileSdk = 34
    defaultConfig { applicationId = "com.solin.crosshair"; minSdk = 26; targetSdk = 34; versionCode = 1; versionName = "1.0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
