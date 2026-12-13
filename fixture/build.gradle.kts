// A tiny stand-in with TikTok's package name, used only to test the patches. Never publish it.
plugins { alias(libs.plugins.android.application) }

android {
    namespace = "com.feath3red.matcha.fixture"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.zhiliaoapp.musically"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies { implementation(libs.okhttp) }

val apk = tasks.register<Sync>("fixtureApk") {
    dependsOn("assembleDebug")
    from(layout.buildDirectory.dir("outputs/apk/debug")) { include("*.apk"); rename { "fixture.apk" } }
    into(layout.buildDirectory.dir("fixture"))
}
configurations.consumable("fixtureApkElements") { outgoing.artifact(apk) }
