import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Semantic version of the app. CI passes it with -PappVersion=X.Y.Z (or X.Y.Z-rc.N for test
// builds); local builds use the default. The versionCode is derived from it so every release is
// always higher than the previous one: MAJOR*10_000_000 + MINOR*100_000 + PATCH*1_000 + (rc number,
// or 999 for the stable version). stag can publish hundreds of release candidates before the next
// stable version, so the rc number has three digits. Every code of this scheme is above every code
// of the old two-digit one (MAJOR*1_000_000 + MINOR*10_000 + PATCH*100 + rc or 99), so phones and
// Google Play keep accepting the updates. Google Play's ceiling is 2_100_000_000, hence MAJOR < 210.
val appVersion: String = (findProperty("appVersion") as String?)?.removePrefix("v") ?: "1.0.0"
val appVersionCode: Int = run {
    val match = Regex("""^(\d+)\.(\d+)\.(\d+)(?:-rc\.(\d+))?$""").matchEntire(appVersion)
        ?: error("appVersion must look like 1.2.3 or 1.2.3-rc.4, got '$appVersion'")
    val (major, minor, patch, rc) = match.destructured
    require(major.toInt() < 210) { "major must be below 210" }
    require(minor.toInt() < 100 && patch.toInt() < 100) { "minor and patch must be below 100" }
    val suffix = if (rc.isEmpty()) 999 else rc.toInt().also { require(it in 1..998) { "rc number must be 1..998" } }
    major.toInt() * 10_000_000 + minor.toInt() * 100_000 + patch.toInt() * 1_000 + suffix
}

android {
    namespace = "io.github.fershibli.megagames"
    // Compose 1.13 (BOM 2026.11) needs to compile against Android 37.1 or later; targetSdk stays 37.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.fershibli.miligames"
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }

    // Only ship the languages the app is translated into (libraries bring dozens more).
    androidResources {
        localeFilters += listOf("en", "pt", "es", "fr", "it", "de", "ru", "ja", "zh", "ar")
    }

    // Release signing: from keystore.properties (local, never committed) or from environment
    // variables (CI). Without either, the release APK is simply left unsigned.
    val keystoreFile = rootProject.file("keystore.properties")
    val signing = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    fun secret(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
    val storePath = secret("storeFile", "MEGAGAMES_KEYSTORE_FILE")
    signingConfigs {
        if (storePath != null) {
            create("release") {
                storeFile = rootProject.file(storePath)
                storePassword = secret("storePassword", "MEGAGAMES_KEYSTORE_PASSWORD")
                keyAlias = secret("keyAlias", "MEGAGAMES_KEY_ALIAS")
                keyPassword = secret("keyPassword", "MEGAGAMES_KEY_PASSWORD")
            }
        }
    }

    // No Google-encrypted dependency blob in the APK: anyone can inspect exactly what ships.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildTypes {
        release {
            // Real key when configured; otherwise, only if explicitly asked (CI test builds), the
            // debug key so the APK can still be installed.
            signingConfigs.findByName("release")?.let { signingConfig = it }
                ?: run { if (findProperty("signWithDebugKey") == "true") signingConfig = signingConfigs.getByName("debug") }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                // A failing test shows its message in the CI log, not only the line.
                it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                // Screenshots are only rendered on request: ./gradlew screenshots
                it.systemProperty("screenshots", project.findProperty("screenshots") ?: "false")
                it.systemProperty("benchmarks", project.findProperty("benchmarks") ?: "false")
                it.systemProperty("screenshotDir", rootProject.layout.projectDirectory.dir("docs/screenshots").asFile.absolutePath)
                // Google Play graphics, also on request: ./gradlew :app:testDebugUnitTest -PplayAssets=true --tests '*PlayAssetsTest*'
                it.systemProperty("playAssets", project.findProperty("playAssets") ?: "false")
                it.systemProperty("playAssetsDir", rootProject.layout.projectDirectory.dir("fastlane/metadata/android").asFile.absolutePath)
            }
        }
    }

    // All languages must stay in the app: the language can be changed inside the app.
    bundle {
        language {
            enableSplit = false
        }
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

/**
 * Copies the docs' own game pages (docs/<language>/games/<game>.md) into the app's assets, as
 * howto/<language>/games/<game>.md, for the "Learn to play" screen: the same text as the docs,
 * never a second copy to keep in step.
 */
abstract class HowToPages : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pages: ConfigurableFileCollection

    @get:Internal
    abstract val docs: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun copy() {
        fs.sync {
            from(docs) { include("*/games/*.md") }
            into(output.dir("howto"))
        }
    }
}

val howToPages = tasks.register<HowToPages>("howToPages") {
    docs.set(rootProject.layout.projectDirectory.dir("docs"))
    pages.from(rootProject.fileTree("docs") { include("*/games/*.md") })
    output.set(layout.buildDirectory.dir("generated/howto"))
}

androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(howToPages, HowToPages::output) }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
