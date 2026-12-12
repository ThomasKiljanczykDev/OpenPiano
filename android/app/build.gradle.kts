import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import dev.thomas_kiljanczyk.openpiano.buildlogic.AppVersion
import java.util.Properties

plugins {
    alias(libs.plugins.openpiano.android.application)
    alias(libs.plugins.openpiano.android.application.compose)
    alias(libs.plugins.openpiano.metro)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// No keystore: no release signingConfig, unsigned release APK.
val keystoreProperties: Properties =
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
        .asText
        .map { text -> Properties().apply { load(text.reader()) } }
        .getOrElse(Properties())

fun signingValue(propertyKey: String, environmentName: String): String? =
    keystoreProperties.getProperty(propertyKey)
        ?: providers.environmentVariable(environmentName).orNull

val releaseStoreFile: String? = signingValue("storeFile", "RELEASE_KEYSTORE_PATH")

android {
    namespace = "dev.thomas_kiljanczyk.openpiano"

    defaultConfig {
        applicationId = "dev.thomas_kiljanczyk.openpiano"
        versionCode = AppVersion.versionCode
        versionName = AppVersion.versionName
        testInstrumentationRunner = "dev.thomas_kiljanczyk.openpiano.OpenPianoTestRunner"
        manifestPlaceholders["appLabel"] = "OpenPiano"
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = signingValue("storePassword", "RELEASE_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "RELEASE_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "RELEASE_KEY_PASSWORD")
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
                nativeSymbolUploadEnabled = false
            }
        }
        create("play") {
            dimension = "distribution"
            configure<CrashlyticsExtension> {
                nativeSymbolUploadEnabled = true
            }
        }
    }

    buildTypes {
        debug {
            // Installs next to the store release.
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "OpenPiano Dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
            ndk.debugSymbolLevel = "FULL"
        }
    }
}

baselineProfile {
    mergeIntoMain = true
}

dependencies {
    implementation(projects.core.analytics)
    implementation(projects.core.audio)
    implementation(projects.core.audioAndroid)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.midi)
    implementation(libs.onboard.tour)
    implementation(projects.core.ui)
    implementation(projects.feature.keyboard.impl)
    implementation(projects.feature.settings.impl)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.metrox.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.profileinstaller)

    testImplementation(projects.core.testing)
    testImplementation(libs.junit)

    androidTestImplementation(projects.core.testing)
    androidTestImplementation(projects.feature.keyboard.impl)
    androidTestImplementation(libs.jetbrains.compose.resources)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)

    baselineProfile(projects.baselineprofile)

    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.analytics)
    "playImplementation"(libs.firebase.crashlytics)
    "playImplementation"(libs.firebase.crashlytics.ndk)
}
