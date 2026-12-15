plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.feature.barcode.domain)
}
