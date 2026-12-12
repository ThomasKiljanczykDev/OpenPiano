plugins {
    alias(libs.plugins.openpiano.kmp.compose)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.designsystem)
            api(projects.core.model)
            implementation(projects.core.common)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
        }
    }
}
