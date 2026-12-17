plugins {
    alias(libs.plugins.wallet.kotlin.jvm)
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":blockchain:core"))
}
