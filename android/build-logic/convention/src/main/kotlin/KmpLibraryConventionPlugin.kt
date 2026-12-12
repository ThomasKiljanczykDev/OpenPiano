import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import dev.thomas_kiljanczyk.openpiano.buildlogic.JVM_TARGET_VERSION
import dev.thomas_kiljanczyk.openpiano.buildlogic.int
import dev.thomas_kiljanczyk.openpiano.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")
        // The multiplatform Android library plugin registers no lint task without it.
        pluginManager.apply("com.android.lint")
        pluginManager.apply("openpiano.kotlin.quality")

        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(JVM_TARGET_VERSION)
            compilerOptions.allWarningsAsErrors.set(true)

            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                compileSdk {
                    version = release(libs.int("compileSdk")) { minorApiLevel = libs.int("compileSdkMinor") }
                }
                minSdk = libs.int("minSdk")
                // AGP allows one withHostTest call per module, so modules cannot set this themselves.
                // core:data host tests reach android.util.Log through logWarning.
                withHostTest { isReturnDefaultValues = true }
                compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            }

            iosArm64()
            iosSimulatorArm64()

            sourceSets.commonTest.dependencies {
                implementation(libs.findLibrary("kotlin-test").get())
            }
        }
    }
}
