plugins {
    alias(libs.plugins.openpiano.kmp.feature)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl"
        androidResources { enable = true }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.audio)
            implementation(projects.core.data)
            implementation(projects.core.midi)
            implementation(libs.onboard.tour)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.ui.test.junit4)
            implementation(libs.androidx.compose.ui.test.manifest)
            implementation(libs.androidx.test.junit)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.espresso.core)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl.resources"
}
