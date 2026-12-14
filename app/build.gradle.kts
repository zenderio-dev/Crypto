import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localSettings = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
val coinDeskKey = localSettings.getProperty("coinDeskApiKey", "").trim()
    .replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.example.mvvmdemo"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.example.mvvmdemo"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "COINDESK_API_KEY", "\"$coinDeskKey\"")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
}
