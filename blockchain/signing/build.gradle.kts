plugins {
    alias(libs.plugins.wallet.android.library)
}

android {
    namespace = "app.wallet.blockchain.signing"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:security"))
    implementation(project(":blockchain:core"))
    implementation(project(":blockchain:registry"))
}
