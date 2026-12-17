plugins {
    alias(libs.plugins.wallet.android.library)
    alias(libs.plugins.wallet.android.compose)
}

android {
    namespace = "app.wallet.feature.transactions"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":domain"))
}
