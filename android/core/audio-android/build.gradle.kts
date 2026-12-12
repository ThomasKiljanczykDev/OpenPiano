plugins {
    alias(libs.plugins.openpiano.android.library)
    alias(libs.plugins.openpiano.android.native)
    alias(libs.plugins.openpiano.metro)
}

android {
    namespace = "dev.thomas_kiljanczyk.openpiano.core.audio.android"
}

dependencies {
    api(projects.core.audio)
    implementation(projects.core.common)
    implementation(libs.oboe)
    implementation(libs.kotlinx.coroutines.android)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
