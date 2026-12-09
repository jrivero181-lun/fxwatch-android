import androidx.room.gradle.RoomExtension
import com.dev.fxwatch.buildlogic.lib
import com.dev.fxwatch.buildlogic.libs
import com.dev.fxwatch.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Room with KSP (never kapt); schemas are exported to `<module>/schemas/`. */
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
