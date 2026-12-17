plugins {
    id("wallet.android.library")
}

android {
    namespace = "app.wallet.blockchain.signing"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:security"))
    implementation(project(":domain"))
    implementation(project(":blockchain:core"))
    implementation(project(":blockchain:registry"))
    implementation(libs.bouncycastle)
    testImplementation(libs.kotlinx.coroutines.core)
}
