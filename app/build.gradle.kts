import java.security.MessageDigest
import org.gradle.api.tasks.testing.Test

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
val robolectricDependencyDir = providers.environmentVariable("ROBOLECTRIC_DEPENDENCY_DIR").orNull
val releaseTaskRequested = gradle.startParameter.taskNames.any {
    it.contains("Release", ignoreCase = true)
}
val ipcDiagnosticsEnabled = providers.gradleProperty("rainIpcDiagnostics").map { it.toBooleanStrict() }.getOrElse(false)
val ipcReleaseDelayMs = providers.gradleProperty("rainIpcReleaseDelayMs").map { it.toLong() }.getOrElse(0L)
check(ipcReleaseDelayMs == 0L || ipcReleaseDelayMs == 500L) { "rainIpcReleaseDelayMs must be 0 or 500" }
check(ipcReleaseDelayMs == 0L || ipcDiagnosticsEnabled) { "IPC release delay requires rainIpcDiagnostics=true" }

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
    if (!releaseTaskRequested) ndkVersion = "30.0.16248370"

    testBuildType = providers.gradleProperty("rainTestBuildType").getOrElse("debug")

    defaultConfig {
        applicationId = "com.rain.browser"
        minSdk = 36
        targetSdk = 36
        versionCode = 10
        versionName = "0.1.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        if (!releaseTaskRequested) {
            ndk { abiFilters += setOf("arm64-v8a", "x86_64") }
            externalNativeBuild {
                cmake { arguments += listOf("-DANDROID_STL=none") }
            }
        }
        buildConfigField("boolean", "RAIN_SINGTO_NATIVE_ENABLED", "false")
        buildConfigField("boolean", "RAIN_IPC_DIAGNOSTICS", "false")
        buildConfigField("long", "RAIN_IPC_RELEASE_DELAY_MS", "0L")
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
        getByName("debug") {
            buildConfigField("boolean", "RAIN_SINGTO_NATIVE_ENABLED", "true")
            buildConfigField("boolean", "RAIN_IPC_DIAGNOSTICS", ipcDiagnosticsEnabled.toString())
            buildConfigField("long", "RAIN_IPC_RELEASE_DELAY_MS", "${ipcReleaseDelayMs}L")
        }

        create("n6Diagnostic") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".n6test"
            versionNameSuffix = "-n6"
            matchingFallbacks += listOf("debug")
            buildConfigField("boolean", "RAIN_SINGTO_NATIVE_ENABLED", "true")
            buildConfigField("boolean", "RAIN_IPC_DIAGNOSTICS", ipcDiagnosticsEnabled.toString())
            buildConfigField("long", "RAIN_IPC_RELEASE_DELAY_MS", "${ipcReleaseDelayMs}L")
        }

        getByName("release") {
            buildConfigField("boolean", "RAIN_SINGTO_NATIVE_ENABLED", "false")
            buildConfigField("boolean", "RAIN_IPC_DIAGNOSTICS", "false")
            buildConfigField("long", "RAIN_IPC_RELEASE_DELAY_MS", "0L")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    if (!releaseTaskRequested) {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.packaging.jniLibs.excludes.add("**/libsingto_native.so")
    }
}

kotlin {
    jvmToolchain(17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

/*
 * Room exports the same schema version for every Android variant into one
 * schemaLocation directory. The signed-release workflow runs debug unit tests
 * and release packaging in the same Gradle invocation; serialize KSP variant
 * tasks so they cannot concurrently truncate/read the shared schema JSON.
 */
tasks.matching { it.name == "kspReleaseKotlin" }.configureEach {
    mustRunAfter("kspDebugKotlin")
}


tasks.withType<Test>().configureEach {
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(21)
    }
    if (!robolectricDependencyDir.isNullOrBlank()) {
        systemProperty("robolectric.offline", "true")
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
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
}
