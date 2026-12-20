plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("ru.ok.tracer") version "1.6.1"
}

val sentryDsn = providers.environmentVariable("TRACER_SENTRY_DSN").getOrElse("")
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
        versionName = "1.0.0"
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
            // Telemetry configuration is scoped to the isolated QA build type only.
            buildConfigField("String", "TRACER_SENTRY_DSN", "\"$escapedSentryDsn\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin.compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

tracer {
    // The plugin requires a default configuration for non-QA variants.
    // Keep it explicitly credential-free and disabled.
    create("defaultConfig") {
        appToken = ""
        pluginToken = ""
        isDisabled = true
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
    create("qa") {
        appToken = tracerAppToken
        pluginToken = tracerPluginToken
        isDisabled = tracerAppToken.isBlank()
        uploadMapping = false
        uploadNativeSymbols = false
        dontFailOnUploadFailure = true
    }
}

dependencies {
    add("qaImplementation", platform("io.sentry:sentry-bom:8.69.0"))
    add("qaImplementation", "io.sentry:sentry-android")
    add("qaImplementation", platform("ru.ok.tracer:tracer-platform:1.6.1"))
    add("qaImplementation", "ru.ok.tracer:tracer-crash-report")
    add("qaImplementation", "ru.ok.tracer:tracer-crash-report-native")
}
