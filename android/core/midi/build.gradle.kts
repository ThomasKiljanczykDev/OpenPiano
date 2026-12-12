plugins {
    alias(libs.plugins.openpiano.kmp.library)
    alias(libs.plugins.openpiano.metro)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.midi"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
            implementation(projects.core.common)
        }
        androidMain.dependencies {
            implementation(libs.androidx.annotation)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}
