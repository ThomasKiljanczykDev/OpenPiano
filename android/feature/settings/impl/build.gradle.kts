plugins {
    alias(libs.plugins.openpiano.kmp.feature)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.feature.settings.impl"
        androidResources { enable = true }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            api(projects.core.midi)
            implementation(libs.onboard.tour)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
        getByName("androidHostTest").dependencies {
            implementation(projects.core.testing)
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.thomas_kiljanczyk.openpiano.feature.settings.impl.resources"
}
