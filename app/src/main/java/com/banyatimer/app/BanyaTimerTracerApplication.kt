package com.banyatimer.app

import android.app.Application
import io.sentry.android.core.SentryAndroid
import ru.ok.tracer.CoreTracerConfiguration
import ru.ok.tracer.HasTracerConfiguration
import ru.ok.tracer.TracerConfiguration
import ru.ok.tracer.crash.report.CrashFreeConfiguration
import ru.ok.tracer.crash.report.CrashReportConfiguration
import ru.ok.tracer.disk.usage.DiskUsageConfiguration
import ru.ok.tracer.heap.dumps.HeapDumpConfiguration
import ru.ok.tracer.profiler.sampling.SamplingProfilerConfiguration
import ru.ok.tracer.profiler.systrace.SystraceProfilerConfiguration

class BanyaTimerTracerApplication : Application(), HasTracerConfiguration {
    override fun onCreate() {
        super.onCreate()

        // Sentry complements Tracer for JVM crashes only. ANR, native crash, profiling,
        // replay, screenshots, view hierarchies and automatic session metrics stay with Tracer
        // or disabled here to avoid duplicate collection and unnecessary user-data capture.
        BuildConfig.TRACER_SENTRY_DSN.takeIf { it.isNotBlank() }?.let { dsn ->
            SentryAndroid.init(this) { options ->
                options.dsn = dsn
                options.environment = BuildConfig.BUILD_TYPE
                options.isDebug = false
                options.isAnrEnabled = false
                options.isEnableNdk = false
                options.isEnableAutoSessionTracking = false
                options.isAttachScreenshot = false
                options.isAttachViewHierarchy = false
                options.enableAllAutoBreadcrumbs(false)
                options.isSendDefaultPii = false
            }
        }
    }

    override val tracerConfiguration: List<TracerConfiguration>
        get() = listOf(
            CoreTracerConfiguration.build {
                setDebugUpload(false)
                if (BuildConfig.BUILD_TYPE == "qa") setOverrideEnvironment("qa")
            },
            CrashReportConfiguration.build {
                setSendAnr(true)
                setNativeEnabled(true)
                setExperimentalNonFatalRateLimitEnabled(true)
            },
            CrashFreeConfiguration.build { setEnabled(true) },
            HeapDumpConfiguration.build { setEnabled(true) },
            DiskUsageConfiguration.build {
                setEnabled(true)
                // Tracer defines this as a 1/n daily sampling probability: 100 means 1 in 100, not 100%.
                setProbability(100)
            },
            SamplingProfilerConfiguration.build { setEnabled(true) },
            SystraceProfilerConfiguration.build { setEnabled(true) },
        )
}
