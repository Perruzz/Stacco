import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing is read from keystore.properties (never committed).
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "io.github.perruzz.stacco"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.perruzz.stacco"
        minSdk = 26
        targetSdk = 37
        versionCode = 26
        versionName = "3.3.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!keystoreProps.isEmpty) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Without keystore.properties the release is left unsigned: never signed with the debug
            // key by mistake, which would stop every update over the installed app.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // Two ways to get Stacco, same app and same data: Google Play updates it by itself, while the
    // APK published on GitHub looks there for new versions once a day. Google Play does not allow
    // an app to update itself from elsewhere, so the Play build carries no update check at all
    // (and no Internet access: see src/play/AndroidManifest.xml). Nor does it allow an app to lead
    // people to a payment outside of it, donations to a developer included: only the GitHub build
    // asks for a coffee.
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "GITHUB_UPDATES", "true")
            buildConfigField("boolean", "DONATIONS", "true")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "GITHUB_UPDATES", "false")
            buildConfigField("boolean", "DONATIONS", "false")
        }
    }

    androidResources {
        // Only the languages Stacco speaks (see Localized.kt). The libraries bring eighty more for a few
        // words of their own: a phone in German and then in Italian took the app for a German one, and
        // showed it in English.
        localeFilters += listOf("en", "it", "pt-rBR")
    }

    bundle {
        // Every language in every install: Stacco has its own language setting, whatever the
        // phone's language (see Localized.kt).
        language { enableSplit = false }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.animation.ExperimentalAnimationApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.graphics.shapes)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Compose UI tests on a device or emulator: semantics, touch targets and adaptive layouts.
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}
