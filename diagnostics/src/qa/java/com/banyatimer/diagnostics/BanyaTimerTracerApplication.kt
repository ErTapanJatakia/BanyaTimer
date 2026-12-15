package com.banyatimer.diagnostics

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
        BuildConfig.TRACER_SENTRY_DSN.takeIf { it.isNotBlank() }?.let { dsn ->
            SentryAndroid.init(this) { options ->
                options.dsn = dsn
                options.environment = "qa"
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
                setOverrideEnvironment("qa")
            },
            CrashReportConfiguration.build {
                setSendAnr(true)
                setNativeEnabled(true)
                setExperimentalNonFatalRateLimitEnabled(true)
            },
            CrashFreeConfiguration.build { setEnabled(true) },
            HeapDumpConfiguration.build { setEnabled(false) },
            DiskUsageConfiguration.build {
                setEnabled(true)
                setProbability(100)
            },
            SamplingProfilerConfiguration.build { setEnabled(false) },
            SystraceProfilerConfiguration.build { setEnabled(false) },
        )
}
