import androidx.room.gradle.RoomExtension
import com.dev.fxwatch.buildlogic.lib
import com.dev.fxwatch.buildlogic.libs
import com.dev.fxwatch.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Room with KSP (never kapt) for Android library modules.
 *
 * Exported schemas go to `<module>/schemas/`, so every database version is committed and
 * migrations can be tested against it.
 */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("ksp"))
            pluginManager.apply(libs.pluginId("room"))

            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }

            with(dependencies) {
                add("implementation", libs.lib("room-runtime"))
                add("ksp", libs.lib("room-compiler"))
            }
        }
    }
}
