plugins {
    alias(libs.plugins.fxwatch.android.library)
    alias(libs.plugins.fxwatch.android.hilt)
}

// On the classpath only through build-logic, so the plugins block can't resolve it by id.
pluginManager.apply(libs.plugins.kotlin.serialization.get().pluginId)

android {
    namespace = "com.dev.fxwatch.core.network"

    defaultConfig {
        buildConfigField("String", "FRANKFURTER_BASE_URL", "\"https://api.frankfurter.dev/\"")
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    // FrankfurterApi throws HttpException and the DTOs are @Serializable.
    api(libs.retrofit)
    api(libs.kotlinx.serialization.json)

    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging.interceptor)
}
