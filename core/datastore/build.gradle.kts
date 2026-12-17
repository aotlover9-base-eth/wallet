plugins {
    alias(libs.plugins.wallet.android.library)
}

android {
    namespace = "app.wallet.core.datastore"
}

dependencies {
    implementation(project(":core:common"))
}
