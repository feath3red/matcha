import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Plain Kotlin shared by the app and the code injected into TikTok.
plugins { id("org.jetbrains.kotlin.jvm") }

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }

dependencies { testImplementation(libs.junit) }
