import com.android.build.gradle.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Convention plugin for feature modules.
 * Applies: android library + Compose + ViewModel + Navigation + Koin.
 * Features NEVER depend on Room or Ktor directly.
 */
class CresciFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("cresci.android.library.compose")
        }
        extensions.configure<LibraryExtension> {
            defaultConfig { testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
        }
        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:model"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))
        }
    }
}
