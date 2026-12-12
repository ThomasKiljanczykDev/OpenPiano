plugins {
    alias(libs.plugins.openpiano.kmp.library)
    alias(libs.plugins.openpiano.metro)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.common"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}
