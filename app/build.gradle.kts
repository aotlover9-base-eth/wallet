import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "app.wallet"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.wallet"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Compile-time real-funds lock (ROADMAP §10.6). Must remain false until Phase 15 gates pass.
        buildConfigField("boolean", "MAINNET_SIGNING", "false")
    }

    flavorDimensions += "audience"
    productFlavors {
        create("dev") {
            dimension = "audience"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        create("user") {
            dimension = "audience"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:security"))
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":blockchain:signing"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:wallet"))
    implementation(project(":feature:portfolio"))
    implementation(project(":feature:assets"))
    implementation(project(":feature:send"))
    implementation(project(":feature:receive"))
    implementation(project(":feature:scanner"))
    implementation(project(":feature:transactions"))
    implementation(project(":feature:nft"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:dapp"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
