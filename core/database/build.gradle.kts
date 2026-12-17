plugins {
    id("wallet.android.library")
}

android {
    namespace = "app.wallet.core.database"
}

dependencies {
    implementation(project(":core:common"))
}
