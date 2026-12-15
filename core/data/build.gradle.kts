plugins {
    alias(libs.plugins.convention.android.library)
}

dependencies {
    implementation(projects.core.domain)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
