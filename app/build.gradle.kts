plugins {
    id("com.android.application")
}

android {
    namespace = "org.planora.agenda"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "org.planora.agenda"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
