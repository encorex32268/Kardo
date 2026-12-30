plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.feature.barcode.domain)
    implementation(libs.play.services.code.scanner)
    implementation(libs.play.services.mlkit.barcode.scanning)
    implementation(libs.kotlinx.coroutines.play.services)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.assertk)
}
