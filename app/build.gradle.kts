import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuiltArtifactsLoader
import org.gradle.internal.extensions.stdlib.capitalized
import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val keystorePropertiesFile: File = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        load(FileInputStream(keystorePropertiesFile))
    }
}

// Signing credential resolution order:
// 1. Local git-ignored keystore.properties
// 2. Environment variables / GitHub Actions Secrets
val envStorePath = System.getenv("NCLIENT_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val envStorePassword = System.getenv("NCLIENT_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val envKeyAlias = System.getenv("NCLIENT_KEY_ALIAS")?.takeIf { it.isNotBlank() }
val envKeyPassword = System.getenv("NCLIENT_KEY_PASSWORD")?.takeIf { it.isNotBlank() }

val resolvedStoreFile: File? = when {
    keystorePropertiesFile.exists() -> {
        val raw = keystoreProperties.getProperty("storeFile")?.trim().orEmpty()
        if (raw.isNotEmpty()) rootProject.file(raw).takeIf { it.exists() } else null
    }
    envStorePassword != null && envKeyAlias != null && envKeyPassword != null -> {
        rootProject.file(envStorePath ?: "release.jks").takeIf { it.exists() }
    }
    else -> null
}
val resolvedStorePassword: String? = keystoreProperties.getProperty("storePassword")?.takeIf { it.isNotBlank() } ?: envStorePassword
val resolvedKeyAlias: String? = keystoreProperties.getProperty("keyAlias")?.takeIf { it.isNotBlank() } ?: envKeyAlias
val resolvedKeyPassword: String? = keystoreProperties.getProperty("keyPassword")?.takeIf { it.isNotBlank() } ?: envKeyPassword
val hasReleaseSigning = resolvedStoreFile != null && resolvedStorePassword != null && resolvedKeyAlias != null && resolvedKeyPassword != null

val majorVersion = 1
val minorVersion = 2
val patchVersion = 1
val buildVersion = 0
val version = "${majorVersion}.${minorVersion}.${patchVersion}"

android {
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = resolvedStoreFile
                storePassword = resolvedStorePassword
                keyAlias = resolvedKeyAlias
                keyPassword = resolvedKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    compileSdk = 37
    defaultConfig {
        applicationId = "com.trikoma.app"
        // Format: MmPPbb
        // M: Major, m: minor, P: Patch, b: build
        versionCode =
            "%d%d%02d%02d".format(majorVersion, minorVersion, patchVersion, buildVersion).toInt()
        versionName = version
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = true
        }
    }
    flavorDimensions += "sdk"
    productFlavors {
        create("post28") {
            dimension = "sdk"
            targetSdk = 36
            minSdk = 28
        }
        create("pre28") {
            dimension = "sdk"
            targetSdk = 28
            minSdk = 26
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            versionNameSuffix = "-release"
            resValue("string", "app_name", "TriKoma")
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "TriKoma Debug")
        }
        create("RelWithDebInfo") {
            initWith(buildTypes["release"])
            versionNameSuffix = "-relwithdebinfo"
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
        disable += "RestrictedApi"
    }
    bundle {
        language {
            // Specifies that the app bundle should not support
            // configuration APKs for language resources. These
            // resources are instead packaged with each base and
            // dynamic feature APK.
            @Suppress("UnstableApiUsage")
            enableSplit = false
        }
    }
    namespace = "com.trikoma.app"
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true
        localeFilters += listOf("en", "zh-rCN", "zh-rTW")
    }
    packaging {
        resources {
            excludes += listOf(
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.txt",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/DEPENDENCIES",
                "META-INF/androidx/**",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json"
            )
        }
    }

}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_stability.conf"))
}

androidComponents {
    var apkFolder = layout.buildDirectory.dir("outputs/apk").get()
    var deleteFolder = tasks.register<Delete>("deleteReleaseAPKs") {
        delete(apkFolder.dir("release"))
    }
    tasks.named("assemble") {
        dependsOn(deleteFolder)
    }
    onVariants { variant ->
        var suffix = ""
        if (variant.flavorName == "pre28") {
            suffix += "_pre28"
        }
        if (variant.buildType == "debug") {
            suffix += "_debug"
        } else if (variant.buildType == "RelWithDebInfo") {
            suffix += "_relwithdebinfo"
        }
        var renameTask =
            tasks.register<CreateRenamedApk>("createRenamedApk${variant.flavorName?.capitalized()}${variant.buildType?.capitalized()}") {
                this.apkFolder.set(variant.artifacts.get(SingleArtifact.APK))
                this.builtArtifactsLoader.set(variant.artifacts.getBuiltArtifactsLoader())
                this.versionName.set(
                    variant.outputs.first().versionName.get().substringBeforeLast("-")
                )
                this.suffix.set(suffix)
            }.get()
        tasks.whenTaskAdded {
            if (name == "assemble${variant.flavorName?.capitalized()}${variant.buildType?.capitalized()}") {
                finalizedBy(renameTask)
                dependsOn(deleteFolder)
            } else if (name == "assemble") {
                dependsOn(renameTask)
            }
        }
    }
    beforeVariants {
        it.enableAndroidTest = false
    }
}


dependencies {
// Android & Compose
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)

    implementation("androidx.compose.material3:material3:1.5.0-alpha25")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.github.kyant0:backdrop:2.0.1")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.compose.material3.adaptive:adaptive:1.3.0")
    implementation("androidx.compose.material3.adaptive:adaptive-layout:1.3.0")
    implementation("androidx.compose.material3.adaptive:adaptive-navigation3:1.3.0")

    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-navigation3:2.11.1")
    implementation("me.saket.telephoto:zoomable-image-glide:0.19.0")
    implementation("androidx.window:window:1.5.1")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.biometric:biometric:1.4.0")
    implementation("com.google.android.material:material:1.14.0")

// Other
    // image loading and caching
    implementation("com.github.bumptech.glide:glide:5.0.10") {
        exclude(group = "com.android.support")
    }
    implementation("com.github.bumptech.glide:okhttp3-integration:5.0.10@aar")
    annotationProcessor("com.github.bumptech.glide:compiler:5.0.10")
    // For Http Connection & HTML Parsing (E-Hentai)
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jsoup:jsoup:1.18.3")

    testImplementation("junit:junit:4.13.2")
}



abstract class CreateRenamedApk : DefaultTask() {
    @get:InputFiles
    abstract val apkFolder: DirectoryProperty

    @get:Internal
    abstract val builtArtifactsLoader: Property<BuiltArtifactsLoader>

    @get:Input
    abstract val versionName: Property<String>

    @get:Input
    abstract val suffix: Property<String>

    @TaskAction
    fun taskAction() {
        val builtArtifacts = builtArtifactsLoader.get().load(apkFolder.get())
            ?: throw RuntimeException("Cannot load APKs")
        val releaseDir = apkFolder.get().asFile.parentFile.parentFile.resolve("release")
        builtArtifacts.elements.forEach { element ->
            val abiFilter = element.filters
                .firstOrNull { it.filterType == com.android.build.api.variant.FilterConfiguration.FilterType.ABI }
                ?.identifier
            val abiTag = abiFilter ?: "universal"
            val newName = "TriKoma_${versionName.get()}_${abiTag}${suffix.get()}.apk"
            val newFile = apkFolder.asFile.get().resolve(newName)
            val srcFile = File(element.outputFile)
            if (srcFile.exists() && srcFile != newFile) {
                srcFile.copyTo(newFile, overwrite = true)
            }
            if (!suffix.get().contains("_debug")) {
                releaseDir.mkdirs()
                newFile.copyTo(releaseDir.resolve(newName), overwrite = true)
            }
        }
    }
}
