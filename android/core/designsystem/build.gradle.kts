plugins {
    alias(libs.plugins.openpiano.kmp.compose)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.designsystem"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.jetbrains.compose.material3)
        }
    }
}
