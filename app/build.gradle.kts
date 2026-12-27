import com.diffplug.spotless.LineEnding
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.time.Duration
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

val requestedTasks = gradle.startParameter.taskNames
val wantsPlayPlugins =
    requestedTasks.isEmpty() ||
        requestedTasks.any {
            it.contains("Play", ignoreCase = true) ||
                it.equals("check", ignoreCase = true) ||
                it.endsWith(":check", ignoreCase = true) ||
                it.equals("assemble", ignoreCase = true) ||
                it.equals("lint", ignoreCase = true)
        }
if (file("src/play/google-services.json").exists() && wantsPlayPlugins) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
    tasks
        .matching { task ->
            task.name.contains("Foss", ignoreCase = true) &&
                (
                    task.name.contains("GoogleServices", ignoreCase = true) ||
                        task.name.contains("Crashlytics", ignoreCase = true)
                )
        }.configureEach {
            enabled = false
        }
}

android {
    namespace = "io.appfactory.chromatruelab"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.appfactory.chromatruelab"
        minSdk = 26
        targetSdk = 36
        versionCode = 10001
        versionName = "1.0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "BILLING_ENABLED", "false")
    }

    // Reproducible F-Droid builds: omit encrypted Google dependency block
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += listOf("tflite", "task")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
        }
        create("play") {
            dimension = "distribution"
            applicationId = "com.chromatrue"
            buildConfigField("boolean", "BILLING_ENABLED", "true")
            val googleWebClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?) ?: ""
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
            buildConfigField(
                "String",
                "FIREBASE_TENANT_ID",
                "\"${project.findProperty("FIREBASE_TENANT_ID") ?: "chroma-true-2t4if"}\"",
            )
            buildConfigField(
                "String",
                "FIRESTORE_DATABASE_ID",
                "\"${project.findProperty("FIRESTORE_DATABASE_ID") ?: "chroma-true"}\"",
            )
        }
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    val envKeystorePath = System.getenv("PLAY_KEYSTORE_PATH")
    val resolvedEnvKeystore =
        envKeystorePath
            ?.takeIf { it.isNotBlank() }
            ?.let { path -> listOf(rootProject.file(path), file(path)).firstOrNull { it.exists() } }
    signingConfigs {
        if (keystorePropsFile.exists()) {
            val props = Properties().apply { keystorePropsFile.inputStream().use { load(it) } }
            create("release") {
                val propPath = props.getProperty("storeFile")
                val resolvedPropFile = rootProject.file(propPath)
                storeFile = if (resolvedPropFile.exists()) resolvedPropFile else file(propPath)
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        } else if (resolvedEnvKeystore != null) {
            create("release") {
                storeFile = resolvedEnvKeystore
                storePassword = System.getenv("PLAY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PLAY_KEY_ALIAS")
                keyPassword = System.getenv("PLAY_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "FULL"
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (signingConfigs.findByName("release") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all { testTask ->
                testTask.maxHeapSize = "2048m"
                testTask.forkEvery = 2L
                testTask.jvmArgs("-XX:+UseG1GC")
                testTask.timeout.set(Duration.ofMinutes(8))
                val testTmpDir =
                    layout.buildDirectory
                        .dir("tmp/test-tmp/${testTask.name}")
                        .get()
                        .asFile
                testTask.doFirst { testTmpDir.mkdirs() }
                testTask.systemProperty("java.io.tmpdir", testTmpDir.absolutePath)
                val robolectricRepoUrl =
                    System
                        .getenv("ROBOLECTRIC_DEPENDENCY_REPO_URL")
                        ?.takeIf { it.isNotBlank() }
                        ?: "https://maven-central.storage-download.googleapis.com/maven2"
                testTask.systemProperty("robolectric.dependency.repo.url", robolectricRepoUrl)
                testTask.testLogging {
                    events("failed")
                    exceptionFormat = TestExceptionFormat.FULL
                    showExceptions = true
                    showCauses = true
                    showStackTraces = true
                }
            }
        }
    }

    sourceSets {
        getByName("debug").assets.srcDirs(files("$projectDir/schemas"))
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

spotless {
    lineEndings = LineEnding.UNIX
    kotlin {
        target("src/**/*.kt")
        ktlint("1.4.1").editorConfigOverride(
            mapOf(
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
            ),
        )
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Strict flavor isolation: FOSS uses Apache-2.0 LiteRT only (zero GMS/Firebase)
    "fossImplementation"(libs.litert)

    // Play flavor ONLY: MediaPipe Vision + Credential Manager + Firebase Auth/Firestore/Analytics/Crashlytics/Remote Config
    "playImplementation"(libs.mediapipe.tasks.vision) {
        exclude(group = "com.google.android.datatransport")
        exclude(group = "com.google.auto.value", module = "auto-value")
    }
    "playImplementation"(libs.androidx.credentials)
    "playImplementation"(libs.androidx.credentials.play.services.auth)
    "playImplementation"(libs.googleid)
    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.auth)
    "playImplementation"(libs.firebase.firestore)
    "playImplementation"(libs.firebase.analytics)
    "playImplementation"(libs.firebase.crashlytics)
    "playImplementation"(libs.firebase.config)
    "playImplementation"(libs.play.billing.ktx)
    "playImplementation"("com.google.android.play:review-ktx:2.0.2")

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}

// Prevent parallel KSP + Room schema export races across all build variants
tasks.matching { it.name.startsWith("kspFossRelease") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspFossDebug") })
}
tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
}
tasks.matching { it.name.startsWith("kspPlayRelease") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspPlayDebug") })
}
tasks.matching { it.name == "testPlayDebugUnitTest" }.configureEach {
    mustRunAfter(tasks.matching { it.name == "testFossDebugUnitTest" })
}

// Aggregate dual-flavor debug unit tests for standard `testDebugUnitTest` release gates
if (tasks.findByName("testDebugUnitTest") == null) {
    tasks.register("testDebugUnitTest") {
        group = "verification"
        description = "Runs unit tests for both fossDebug and playDebug variants."
        dependsOn("testFossDebugUnitTest", "testPlayDebugUnitTest")
    }
}
