plugins {
    alias(libs.plugins.wallet.android.library)
}

android {
    namespace = "app.wallet.core.network"
}

dependencies {
    implementation(project(":core:common"))
}
