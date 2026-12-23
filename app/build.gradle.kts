import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.roborazzi)
}

// Release signing: CI passes the keystore through environment variables,
// a local build can use an untracked keystore.properties next to this file.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(env: String, prop: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: keystoreProps.getProperty(prop)

// The app version. Bump APP_VERSION for every build handed out; CI overrides it from the git tag
// (-PversionName=1.2.3). The version code follows from it: 1.2.3 -> 10203, so it always grows.
val APP_VERSION = "1.6.1"
val appVersion = (findProperty("versionName") as String?) ?: APP_VERSION
val appVersionCode = (findProperty("versionCode") as String?)?.toInt() ?: appVersion.split(".")
    .map { it.toInt() }
    .let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

android {
    namespace = "io.github.acaksoy.winterarc"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.acaksoy.winterarc"
        minSdk = 28
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }

    val storePath = signingValue("WA_KEYSTORE_PATH", "storeFile")
    signingConfigs {
        if (storePath != null) {
            create("release") {
                storeFile = file(storePath)
                storePassword = signingValue("WA_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("WA_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("WA_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Only the hidden id says debug: it keeps updates and history of installed test builds working.
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "WinterArc")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            resValue("string", "app_name", "WinterArc")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    // Only English UI strings: drops the translations bundled in AndroidX libraries.
    androidResources {
        localeFilters += listOf("en")
    }

    // Not distributed through Play: leave out the dependency metadata blob.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin", "kotlin-tooling-metadata.json")
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.reorderable)

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.room.testing)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}

// Every APK build also lands in builds/ with its version in the name, e.g.
// builds/WinterArc-1.6.1.apk (test build) and builds/WinterArc-1.6.1-release.apk (signed release).
val buildsDir = rootProject.layout.projectDirectory.dir("builds")
val copyDebugApk = tasks.register<Copy>("copyDebugApkToBuilds") {
    from(layout.buildDirectory.file("outputs/apk/debug/app-debug.apk"))
    into(buildsDir)
    rename("app-debug\\.apk", "WinterArc-$appVersion.apk")
}
val copyReleaseApk = tasks.register<Copy>("copyReleaseApkToBuilds") {
    // Only a signed release: an unsigned APK can't be installed.
    from(layout.buildDirectory.file("outputs/apk/release/app-release.apk"))
    into(buildsDir)
    rename("app-release\\.apk", "WinterArc-$appVersion-release.apk")
}
tasks.matching { it.name == "assembleDebug" }.configureEach { finalizedBy(copyDebugApk) }
tasks.matching { it.name == "assembleRelease" }.configureEach { finalizedBy(copyReleaseApk) }
