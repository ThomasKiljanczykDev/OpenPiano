import dev.thomas_kiljanczyk.openpiano.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("openpiano.kmp.compose")
        pluginManager.apply("openpiano.metro")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.dependencies {
                implementation(project(":core:designsystem"))
                implementation(project(":core:ui"))
                implementation(project(":core:model"))
                implementation(libs.findLibrary("jetbrains-compose-resources").get())
                implementation(libs.findLibrary("metrox-viewmodel-compose").get())
                implementation(libs.findLibrary("jetbrains-lifecycle-runtime-compose").get())
                implementation(libs.findLibrary("jetbrains-lifecycle-viewmodel-compose").get())
                implementation(libs.findLibrary("jetbrains-navigation-compose").get())
            }
        }
    }
}
