plugins {
    alias(libs.plugins.wallet.android.library)
}

android {
    namespace = "app.wallet.blockchain.registry"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":blockchain:core"))
}
