// Code that the patches add to TikTok. Built as an app only to get a shrunk dex file from R8.
plugins { alias(libs.plugins.android.application) }

android {
    namespace = "com.feath3red.matcha.hooks"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "hooks.pro")
        }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":config"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

val dex = tasks.register<Sync>("hooksDex") {
    from(tasks.named("minifyReleaseWithR8").map { it.outputs.files.asFileTree.matching { include("**/classes.dex") } }) {
        eachFile { path = "matcha/hooks.rve" }
    }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("hooks"))
}

configurations.consumable("hooksDexElements") { outgoing.artifact(dex) }
