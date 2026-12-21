import com.dev.fxwatch.buildlogic.lib
import com.dev.fxwatch.buildlogic.libs
import com.dev.fxwatch.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Feature module: Android library + Compose + ViewModel, wired to :core:domain, :core:designsystem and test tools. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("fxwatch-android-library"))
            pluginManager.apply(libs.pluginId("fxwatch-android-compose"))
            pluginManager.apply(libs.pluginId("fxwatch-android-hilt"))

            with(dependencies) {
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:designsystem"))
                add("implementation", libs.lib("kotlinx-coroutines-core"))
                add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
                add("testImplementation", project(":core:testing"))
                add("androidTestImplementation", libs.lib("androidx-compose-ui-test-junit4"))
                add("androidTestImplementation", libs.lib("androidx-espresso-core"))
                add("androidTestImplementation", libs.lib("androidx-junit"))
                add("debugImplementation", libs.lib("androidx-compose-ui-test-manifest"))
            }
        }
    }
}
