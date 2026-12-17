plugins {
    id("wallet.android.library")
}

android {
    namespace = "app.wallet.data"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:network"))
    implementation(project(":domain"))
    implementation(project(":blockchain:core"))
    implementation(project(":blockchain:registry"))
    implementation(project(":blockchain:evm"))
    implementation(project(":blockchain:solana"))

    testImplementation(libs.kotlinx.coroutines.core)
}
