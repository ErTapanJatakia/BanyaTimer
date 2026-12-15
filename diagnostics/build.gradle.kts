plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("ru.ok.tracer") version "1.6.0"
}

val sentryDsn = providers.environmentVariable("TRACER_SENTRY_DSN")
    .orElse(providers.gradleProperty("sentryDsn"))
    .getOrElse("")
val escapedSentryDsn = sentryDsn.replace("\\", "\\\\").replace("\"", "\\\"")
val tracerAppToken = providers.environmentVariable("TRACER_APP_TOKEN").getOrElse("")
val tracerPluginToken = providers.environmentVariable("TRACER_PLUGIN_TOKEN").getOrElse("")

android {
    namespace = "com.banyatimer.diagnostics"
    compileSdk = 35

    buildFeatures { buildConfig = true }

    defaultConfig {
        applicationId = "com.banyatimer.diagnostics"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-qa"
        buildConfigField("String", "TRACER_SENTRY_DSN", "\"$escapedSentryDsn\"")
    }

    signingConfigs {
        getByName("debug")
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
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

tracer {
    create("defaultConfig") {
        appToken = tracerAppToken
        pluginToken = tracerPluginToken
        isDisabled = tracerAppToken.isBlank()
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
    create("qa") {
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
}

dependencies {
    qaImplementation(platform("io.sentry:sentry-bom:8.59.0"))
    qaImplementation("io.sentry:sentry-android")
    qaImplementation(platform("ru.ok.tracer:tracer-platform:1.6.0"))
    qaImplementation("ru.ok.tracer:tracer-crash-report")
    qaImplementation("ru.ok.tracer:tracer-crash-report-native")
    qaImplementation("ru.ok.tracer:tracer-heap-dumps")
    qaImplementation("ru.ok.tracer:tracer-disk-usage")
    qaImplementation("ru.ok.tracer:tracer-profiler-sampling")
    qaImplementation("ru.ok.tracer:tracer-profiler-systrace")
}
