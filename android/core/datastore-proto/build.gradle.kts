plugins {
    alias(libs.plugins.openpiano.kmp.library)
    alias(libs.plugins.wire)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.datastore.proto"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.datastore.core.okio)
            api(libs.okio)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

wire {
    kotlin {}
}
