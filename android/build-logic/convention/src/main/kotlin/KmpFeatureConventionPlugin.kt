import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import dev.thomas_kiljanczyk.openpiano.buildlogic.configureManagedDevices
import dev.thomas_kiljanczyk.openpiano.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("openpiano.kmp.compose")
        pluginManager.apply("openpiano.metro")

        extensions.configure<KotlinMultiplatformExtension> {
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                withDeviceTest {
                    instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                    configureManagedDevices(managedDevices)
                }
            }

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
