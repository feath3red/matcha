plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.feath3red.matcha"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.feath3red.matcha"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.0-dev"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Preview builds use the local debug key. Use a private key before a stable release.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":config"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.graphics.shapes)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    debugImplementation(libs.compose.test.manifest)
}

tasks.withType<Test>().configureEach {
    systemProperty("matcha.screens", layout.buildDirectory.dir("screens").get().asFile.path)
}
