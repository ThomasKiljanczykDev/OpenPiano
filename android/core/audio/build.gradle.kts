plugins {
    alias(libs.plugins.openpiano.kmp.library)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.audio"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
        }
    }
}
