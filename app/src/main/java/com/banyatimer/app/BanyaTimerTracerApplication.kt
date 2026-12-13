package com.banyatimer.app

import android.app.Application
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
    override val tracerConfiguration: List<TracerConfiguration>
        get() = listOf(
            CoreTracerConfiguration.build { setDebugUpload(false) },
            CrashReportConfiguration.build {
                setSendAnr(true)
                setNativeEnabled(true)
                setExperimentalNonFatalRateLimitEnabled(true)
            },
            CrashFreeConfiguration.build { setEnabled(true) },
            HeapDumpConfiguration.build { setEnabled(true) },
            DiskUsageConfiguration.build {
                setEnabled(true)
                setProbability(100)
            },
            SamplingProfilerConfiguration.build { setEnabled(true) },
            SystraceProfilerConfiguration.build { setEnabled(true) },
        )
}
