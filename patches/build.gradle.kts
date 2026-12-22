import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import java.security.MessageDigest

// The ReVanced patch bundle.
plugins { id("org.jetbrains.kotlin.jvm") }

version = "0.2.0-dev"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // The patcher runs the bundle with its own Kotlin 2.3 library.
        apiVersion.set(KotlinVersion.KOTLIN_2_3)
        languageVersion.set(KotlinVersion.KOTLIN_2_3)
        // ReVanced builds the patcher with preview compiler features.
        freeCompilerArgs.add("-Xskip-prerelease-check")
    }
}

val hooks = configurations.create("hooks") { isCanBeConsumed = false }
val fixture = configurations.create("fixture") { isCanBeConsumed = false }
val patcher = configurations.create("patcher") { isCanBeConsumed = false }

dependencies {
    patcher("app.revanced:revanced-cli:${libs.versions.revancedCli.get()}:all@jar")
    hooks(project(":hooks", "hooksDexElements"))
    fixture(project(":fixture", "fixtureApkElements"))
    testImplementation(libs.junit)
}

// The download has no Maven checksum, so nothing uses it before this passes.
val checkedPatcher = tasks.register<Copy>("checkPatcher") {
    val expected = libs.versions.revancedCliSha256.get()
    from(patcher)
    into(layout.buildDirectory.dir("patcher"))
    rename { "patcher.jar" }
    doLast {
        val bytes = destinationDir.resolve("patcher.jar").readBytes()
        val actual = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        check(actual == expected) { "Unexpected ReVanced CLI checksum: $actual" }
    }
}
val patcherJar = files(layout.buildDirectory.file("patcher/patcher.jar")).builtBy(checkedPatcher)
dependencies {
    compileOnly(patcherJar)
    testImplementation(patcherJar)
}

sourceSets.main { resources.srcDir(files(hooks)) }

tasks.jar {
    manifest.attributes(
        "Name" to "MaTcha",
        "Description" to "Connects MaTcha's settings to TikTok",
        "Version" to project.version,
        "Source" to "https://github.com/feath3red/matcha",
        "Author" to "feath3red",
        "License" to "GPL-3.0",
    )
}

/** The bundle to load: classes for ReVanced CLI and a dex file for ReVanced Manager. */
val bundle = tasks.register<Jar>("bundle") {
    val classes = tasks.jar.flatMap { it.archiveFile }
    val dexZip = layout.buildDirectory.file("tmp/bundle/dex.zip")
    val libraries = patcherJar // It includes Kotlin.
    inputs.files(libraries)
    doFirst {
        dexZip.get().asFile.parentFile.mkdirs()
        D8.run(
            D8Command.builder()
                .addProgramFiles(classes.get().asFile.toPath())
                .addClasspathFiles(libraries.files.map { it.toPath() })
                .setMode(CompilationMode.RELEASE)
                .setMinApiLevel(26)
                .setOutput(dexZip.get().asFile.toPath(), OutputMode.DexIndexed)
                .build(),
        )
    }
    from(zipTree(classes)) { exclude("META-INF/MANIFEST.MF") }
    from(zipTree(dexZip))
    manifest.from(tasks.jar.get().manifest)
    archiveFileName.set("matcha-patches-${project.version}.rvp")
}
tasks.assemble { dependsOn(bundle) }

tasks.test {
    val rvp = bundle.flatMap { it.archiveFile }
    val apk = files(fixture)
    inputs.files(rvp, apk)
    maxHeapSize = "2g"
    doFirst {
        systemProperty("matcha.bundle", rvp.get().asFile.path)
        systemProperty("matcha.fixture", apk.asFileTree.singleFile.path)
    }
}
