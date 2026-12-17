plugins {
    id("wallet.android.library")
    id("wallet.android.compose")
}

android {
    namespace = "app.wallet.core.ui"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
}
