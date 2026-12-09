plugins {
    alias(libs.plugins.fxwatch.android.library)
    alias(libs.plugins.fxwatch.android.hilt)
}

android {
    namespace = "com.dev.fxwatch.core.data"
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.network)
    implementation(projects.core.database)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
