plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.feedmyfly"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.feedmyfly"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.1.0"
    }

    signingConfigs {
        create("sideload") {
            // A throwaway key, committed on purpose: every sideload APK must carry the SAME
            // signature or Android refuses to install it over the previous one. It is not a
            // secret and MUST NOT be reused as the Play Store upload key.
            // CI overrides it when the SIDELOAD_KEYSTORE_B64 secret exists.
            val override = rootProject.file("keystore/ci-override.jks")
            storeFile = if (override.exists()) override else rootProject.file("keystore/dev-sideload.jks")
            // CI sets these to an empty string when the secret is absent, so a plain
            // elvis would hand the signer "" and the build would fail there.
            fun env(name: String, fallback: String) =
                System.getenv(name)?.takeIf { it.isNotBlank() } ?: fallback

            storePassword = env("SIDELOAD_STORE_PASSWORD", "feedmyfly")
            keyAlias = env("SIDELOAD_KEY_ALIAS", "feedmyfly")
            keyPassword = env("SIDELOAD_KEY_PASSWORD", "feedmyfly")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("sideload")
        }
    }

    flavorDimensions += "channel"
    productFlavors {
        // Installed by hand from a GitHub release. Updates itself from the same place.
        create("sideload") {
            dimension = "channel"
            buildConfigField("boolean", "SELF_UPDATE", "true")
            buildConfigField(
                "String",
                "UPDATE_MANIFEST_URL",
                "\"https://github.com/EliseyRotar/FeedMyFly/releases/latest/download/update.json\"",
            )
        }
        // For the Play Store. No REQUEST_INSTALL_PACKAGES permission (Play restricts it) and
        // no updater, because Play does the updating.
        create("play") {
            dimension = "channel"
            buildConfigField("boolean", "SELF_UPDATE", "false")
            buildConfigField("String", "UPDATE_MANIFEST_URL", "\"\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources { generateLocaleConfig = true }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Used by CI to write the update.json that shipped apps poll.
tasks.register("printVersion") {
    val code = android.defaultConfig.versionCode
    val name = android.defaultConfig.versionName
    doLast { println("$code $name") }
}
