plugins {
    alias(libs.plugins.wallet.android.library)
}

android {
    namespace = "app.wallet.blockchain.evm"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:network"))
    implementation(project(":blockchain:core"))
    implementation(project(":blockchain:registry"))
}
