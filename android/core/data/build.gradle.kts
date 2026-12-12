plugins {
    alias(libs.plugins.openpiano.kmp.library)
    alias(libs.plugins.openpiano.metro)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.data"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.datastoreProto)
            implementation(projects.core.common)
        }
        androidMain.dependencies {
            implementation(libs.androidx.datastore)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}
