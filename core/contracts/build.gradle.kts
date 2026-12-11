plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rain.core.contracts"
    compileSdk = 36

    defaultConfig {
        minSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
