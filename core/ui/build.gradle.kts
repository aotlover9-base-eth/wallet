plugins {
    alias(libs.plugins.wallet.android.library)
    alias(libs.plugins.wallet.android.compose)
}

android {
    namespace = "app.wallet.core.ui"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
}
