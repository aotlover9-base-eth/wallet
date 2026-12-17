plugins {
    id("wallet.android.library")
}

android {
    namespace = "app.wallet.core.security"
}

dependencies {
    implementation(project(":core:common"))
}
