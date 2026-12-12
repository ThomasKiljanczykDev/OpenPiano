plugins {
    alias(libs.plugins.openpiano.kmp.library)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.testing"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.audio)
            api(projects.core.data)
            api(projects.core.midi)
            api(projects.core.model)
            api(libs.kotlinx.coroutines.test)
            api(libs.turbine)
        }
        androidMain.dependencies {
            api(libs.junit)
            api(libs.kotlinx.coroutines.android)
        }
    }
}
