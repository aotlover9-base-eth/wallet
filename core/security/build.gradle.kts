plugins {
    id("wallet.android.library")
}

android {
    namespace = "app.wallet.core.security"
}

dependencies {
    implementation(project(":core:common"))
    implementation(libs.bouncycastle)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.core)
}
