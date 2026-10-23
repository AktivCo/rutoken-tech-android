import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

plugins {
    alias(libs.plugins.android.lib)
}

android {
    namespace = "ru.rutoken.tech.usecasestests"

    compileSdk = 37
    defaultConfig.minSdk = 24
    testOptions.targetSdk = 37
    lint.targetSdk = 37

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Specify the default flavor from the missing buildUsageType dimension in module.rutoken-tech
        missingDimensionStrategy("scheme", "standalone")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    packaging {
        resources {
            merges += "META-INF/LICENSE.md"
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            excludes += "META-INF/versions/21/OSGI-INF/MANIFEST.MF"
        }
    }
}

androidComponents {
    val projectDirPath = projectDir.absolutePath
    val rootDirPath = rootDir.absolutePath
    onVariants { variant ->
        val copyJniLibsTask = tasks.register("${variant.name}CopyExternalJniLibs") {
            doLast { architectures.forEach { arch -> copyJniLibs(projectDirPath, rootDirPath, arch) } }
        }
        tasks.matching { it.name == "merge${variant.name.firstCharToUpper()}JniLibFolders" }.configureEach {
            dependsOn(copyJniLibsTask)
        }
    }
}

dependencies {
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.uiAutomator)
    androidTestImplementation(libs.bundles.bouncycastle.debug) {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk18on")
        exclude(group = "org.bouncycastle", module = "bcutil-jdk18on")
    }
    androidTestImplementation(libs.jna) { artifact { type = "aar" } }
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.kotest.assertions.core)
    androidTestImplementation(libs.kotlinx.coroutines.core)
    androidTestImplementation(libs.rutoken.pkcs11jna) { isTransitive = false }
    androidTestImplementation(libs.rutoken.pkcs11wrapper) { isTransitive = false }
    androidTestImplementation(libs.rutoken.rtpcscbridge)
    androidTestImplementation(project(":module.rutoken-tech"))
}

val architectures = listOf(
    Architecture("armv7a", "armeabi-v7a"),
    Architecture("arm64", "arm64-v8a"),
)

data class Architecture(val depArch: String, val jniArch: String)

fun String.firstCharToUpper() = replaceFirstChar { it.uppercase() }

fun copyJniLibs(projectDir: String, rootDir: String, architecture: Architecture) {
    val jniLibs = "$projectDir/src/main/jniLibs/${architecture.jniArch}"
    val dependencyArch = "android-${architecture.depArch}"

    copyFromBinaryDeps(rootDir, "pkcs11ecp", dependencyArch, "librtpkcs11ecp.so", jniLibs)
}

fun requireFileInDirectory(directory: String, file: String) =
    check(File(directory, file).exists()) { "Not found $file in directory $directory" }

fun copyFile(file: String, sourcePath: String, destinationPath: String, destinationFile: String = file) {
    requireFileInDirectory(sourcePath, file)
    Files.createDirectories(Path.of(destinationPath))
    Files.copy(
        Path.of(sourcePath, file),
        Path.of(destinationPath, destinationFile),
        StandardCopyOption.REPLACE_EXISTING
    )
}

fun copyFromBinaryDeps(
    rootDir: String,
    projectName: String,
    architecture: String,
    file: String,
    destinationPath: String,
) {
    val sourcePath = "$rootDir/external/$projectName/$architecture/lib"
    copyFile(file, sourcePath, destinationPath)
}

tasks.named("clean") {
    doLast {
        delete("src/main/jniLibs")
    }
}
