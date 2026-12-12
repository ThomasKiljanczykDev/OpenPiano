plugins {
    alias(libs.plugins.openpiano.kmp.library)
}

kotlin {
    android {
        namespace = "dev.thomas_kiljanczyk.openpiano.core.analytics"
    }
}
