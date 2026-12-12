plugins {
    alias(libs.plugins.openpiano.android.library)
    alias(libs.plugins.openpiano.metro)
}

android {
    namespace = "dev.thomas_kiljanczyk.openpiano.core.common"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
}
