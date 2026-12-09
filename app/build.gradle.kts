import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
val releaseKeystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
val releaseTaskRequested = gradle.startParameter.taskNames.any {
    it.contains("Release", ignoreCase = true)
}

if (releaseTaskRequested) {
    val missingSigningValues = buildList {
        if (releaseKeystorePath.isNullOrBlank()) add("ANDROID_KEYSTORE_PATH")
        if (releaseKeystorePassword.isNullOrBlank()) add("ANDROID_KEYSTORE_PASSWORD")
        if (releaseKeyAlias.isNullOrBlank()) add("ANDROID_KEY_ALIAS")
        if (releaseKeyPassword.isNullOrBlank()) add("ANDROID_KEY_PASSWORD")
    }
    check(missingSigningValues.isEmpty()) {
        "Release signing configuration is incomplete. Missing: ${missingSigningValues.joinToString()}"
    }
}

android {
    namespace = "com.rain.browser"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.rain.browser"
        minSdk = 36
        targetSdk = 36
        versionCode = 10
        versionName = "0.1.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (!releaseKeystorePath.isNullOrBlank()) {
                storeFile = file(releaseKeystorePath)
            }
            storePassword = releaseKeystorePassword.orEmpty()
            keyAlias = releaseKeyAlias.orEmpty()
            keyPassword = releaseKeyPassword.orEmpty()
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        aidl = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

val robolectricDependencyDir = providers.environmentVariable("ROBOLECTRIC_DEPENDENCY_DIR").orNull

tasks.withType<Test>().configureEach {
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(21)
    }
    if (!robolectricDependencyDir.isNullOrBlank()) {
        systemProperty("robolectric.dependency.dir", robolectricDependencyDir)
    }
}

val ffmpegAarDependency =
    "io.github.flowvid:flowvid-media3-ffmpeg:${libs.versions.media3.ffmpeg.get()}@aar"

val ffmpegArtifactVerification = configurations.create("ffmpegArtifactVerification") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies.add(ffmpegArtifactVerification.name, ffmpegAarDependency)

val verifyPinnedFfmpegArtifact = tasks.register("verifyPinnedFfmpegArtifact") {
    inputs.files(ffmpegArtifactVerification)
    doLast {
        val artifact = ffmpegArtifactVerification.singleFile
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(artifact.readBytes())
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        val expected = "358bb85ae901d4245bb666becc1059a3ee8be138e16db9d3f6f19f5fde002c2c"
        check(digest == expected) {
            "Pinned Media3 FFmpeg AAR checksum mismatch. Expected $expected but received $digest."
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(verifyPinnedFfmpegArtifact)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.webkit)
    implementation(libs.okhttp)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.decoder)
    implementation(ffmpegAarDependency)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.datasource.okhttp)
    implementation(libs.room.runtime)
    implementation(libs.datastore.preferences)
    ksp(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
}
