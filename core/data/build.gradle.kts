plugins {
    alias(libs.plugins.convention.android.library)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.datastore.preferences.core)
    implementation(libs.google.play.billing.ktx)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.assertk)
}
