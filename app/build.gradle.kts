plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("ru.ok.tracer") version "1.6.0"
}

// Sentry DSN is injected at build time from the owner-managed TRACER_SENTRY_DSN environment
// variable or Gradle property. An empty value keeps Sentry fully disabled for local/CI builds.
val sentryDsn = providers.environmentVariable("TRACER_SENTRY_DSN")
    .orElse(providers.gradleProperty("sentryDsn"))
    .getOrElse("")
val escapedSentryDsn = sentryDsn.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.banyatimer.app"
    compileSdk = 35

    buildFeatures {
        resValues = true
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.banyatimer.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "TRACER_SENTRY_DSN", "\"$escapedSentryDsn\"")
    }

    signingConfigs {
        create("release") {
            val storeFilePath = System.getenv("ANDROID_KEYSTORE_PATH")
            if (!storeFilePath.isNullOrBlank()) storeFile = file(storeFilePath)
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        // Isolated QA package: non-debuggable for telemetry uploads; never a store artifact.
        create("qa") {
            initWith(getByName("release"))
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

val tracerAppToken = providers.gradleProperty("tracerAppToken")
    .orElse(providers.environmentVariable("TRACER_APP_TOKEN"))
    .getOrElse("")
val tracerPluginToken = providers.gradleProperty("tracerPluginToken")
    .orElse(providers.environmentVariable("TRACER_PLUGIN_TOKEN"))
    .getOrElse("")

tracer {
    create("defaultConfig") {
        appToken = tracerAppToken
        pluginToken = tracerPluginToken
        // Keep normal builds working when owner-managed Tracer secrets are not configured.
        isDisabled = tracerAppToken.isBlank()
        // Mapping uploads are release-only and require the project plugin token.
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
    create("release") {
        uploadMapping = tracerAppToken.isNotBlank() && tracerPluginToken.isNotBlank()
        uploadNativeSymbols = tracerAppToken.isNotBlank() && tracerPluginToken.isNotBlank()
        uploadRetryCount = 2
        dontFailOnUploadFailure = true
    }
    // QA telemetry upload is enabled; mapping and native-symbol uploads remain disabled.
    create("qa") {
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
}

dependencies {
    // Stable Sentry Android SDK; manual initialisation avoids adding a second Gradle plugin.
    implementation(platform("io.sentry:sentry-bom:8.59.0"))
    implementation("io.sentry:sentry-android")

    implementation(platform("ru.ok.tracer:tracer-platform:1.6.0"))
    implementation("ru.ok.tracer:tracer-crash-report")
    implementation("ru.ok.tracer:tracer-crash-report-native")
    implementation("ru.ok.tracer:tracer-heap-dumps")
    implementation("ru.ok.tracer:tracer-disk-usage")
    implementation("ru.ok.tracer:tracer-profiler-sampling")
    implementation("ru.ok.tracer:tracer-profiler-systrace")

    testImplementation("junit:junit:4.13.2")
}

