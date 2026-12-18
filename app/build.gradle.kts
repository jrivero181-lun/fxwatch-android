plugins {
    alias(libs.plugins.fxwatch.android.application)
    alias(libs.plugins.fxwatch.android.compose)
}

// On the classpath only through build-logic, so the plugins block can't resolve it by id.
pluginManager.apply(libs.plugins.kotlin.serialization.get().pluginId)

android {
    namespace = "com.dev.fxwatch"

    defaultConfig {
        applicationId = "com.dev.fxwatch"
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "com.dev.fxwatch.HiltTestRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.feature.rates)
    implementation(projects.feature.converter)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    androidTestImplementation(projects.core.testing)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
