plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.rain.core.hub"
    compileSdk = 36

    defaultConfig {
        minSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":core:contracts"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
