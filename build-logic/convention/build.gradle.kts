plugins {
    `kotlin-dsl`
}

group = "app.wallet.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    testImplementation(libs.junit)
}

gradlePlugin {
    plugins {
        register("kotlinJvm") {
            id = "wallet.kotlin.jvm"
            implementationClass = "app.wallet.buildlogic.KotlinJvmConventionPlugin"
        }
        register("androidLibrary") {
            id = "wallet.android.library"
            implementationClass = "app.wallet.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "wallet.android.compose"
            implementationClass = "app.wallet.buildlogic.AndroidComposeConventionPlugin"
        }
        register("moduleBoundaries") {
            id = "wallet.module.boundaries"
            implementationClass = "app.wallet.buildlogic.ModuleBoundaryPlugin"
        }
    }
}
