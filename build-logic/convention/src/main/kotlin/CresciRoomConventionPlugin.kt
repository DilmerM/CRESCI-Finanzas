import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Adds Room + KSP to any Android library module that needs a database.
 * Apply after cresci.android.library.
 */
class CresciRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        dependencies {
            add("implementation",  "androidx.room:room-runtime")
            add("implementation",  "androidx.room:room-ktx")
            add("ksp",             "androidx.room:room-compiler")
            add("testImplementation", "androidx.room:room-testing")
        }
    }
}
