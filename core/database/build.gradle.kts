plugins {
    alias(libs.plugins.fxwatch.android.library)
    alias(libs.plugins.fxwatch.android.hilt)
    alias(libs.plugins.fxwatch.android.room)
}

android {
    namespace = "com.dev.fxwatch.core.database"
}

dependencies {
    // FxWatchDatabase extends RoomDatabase, and :core:data runs its transactions.
    api(libs.room.runtime)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
