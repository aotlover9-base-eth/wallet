plugins {
    id("wallet.android.library")
    id("wallet.android.compose")
}

android {
    namespace = "app.wallet.feature.wallet"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":domain"))
}
