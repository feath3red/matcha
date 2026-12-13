buildscript {
    dependencies { classpath(libs.kotlin.gradle) }
}
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Optional: keeps build output on a short path (Windows path limit).
providers.gradleProperty("matcha.buildDir").orNull?.let { dir ->
    allprojects { layout.buildDirectory.set(file("$dir/${project.name}")) }
}
