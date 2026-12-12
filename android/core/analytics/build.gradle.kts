plugins {
    alias(libs.plugins.openpiano.android.library)
}

android {
    namespace = "dev.thomas_kiljanczyk.openpiano.core.analytics"
}

dependencies {
    testImplementation(libs.junit)
}
