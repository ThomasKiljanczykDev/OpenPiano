import dev.thomas_kiljanczyk.openpiano.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("openpiano.kmp.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.apply("org.jetbrains.compose")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.dependencies {
                implementation(libs.findLibrary("jetbrains-compose-runtime").get())
                implementation(libs.findLibrary("jetbrains-compose-ui").get())
                implementation(libs.findLibrary("jetbrains-compose-foundation").get())
                implementation(libs.findLibrary("jetbrains-compose-material3").get())
                implementation(libs.findLibrary("jetbrains-compose-ui-tooling-preview").get())
            }
        }
    }
}
