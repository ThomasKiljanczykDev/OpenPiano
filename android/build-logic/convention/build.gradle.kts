plugins {
    `kotlin-dsl`
}

group = "dev.thomas_kiljanczyk.openpiano.buildlogic"

kotlin {
    // The Metro Gradle plugin is Java 21 bytecode. The Gradle daemon runs on Java 25.
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.kotlin.composeCompilerGradlePlugin)
    compileOnly(libs.metro.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "openpiano.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = "openpiano.android.application.compose"
            implementationClass = "AndroidApplicationComposeConventionPlugin"
        }
        register("androidLibrary") {
            id = "openpiano.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "openpiano.android.library.compose"
            implementationClass = "ComposeLibraryConventionPlugin"
        }
        register("androidFeature") {
            id = "openpiano.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("metro") {
            id = "openpiano.metro"
            implementationClass = "MetroConventionPlugin"
        }
        register("androidNative") {
            id = "openpiano.android.native"
            implementationClass = "AndroidNativeConventionPlugin"
        }
        register("kmpLibrary") {
            id = "openpiano.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "openpiano.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("kmpFeature") {
            id = "openpiano.kmp.feature"
            implementationClass = "KmpFeatureConventionPlugin"
        }
        register("kotlinQuality") {
            id = "openpiano.kotlin.quality"
            implementationClass = "KotlinQualityConventionPlugin"
        }
    }
}
