package com.banyatimer.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.sentry.Sentry
import ru.ok.tracer.crash.report.TracerCrashReport

/**
 * QA-only telemetry harness. This file is compiled only by the qa build type.
 * Use synthetic markers only; never include user or session data in diagnostic tests.
 */
class DiagnosticsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        layout.addView(TextView(this).apply {
            text = "BanyaTimer QA Diagnostics\n\nSeparate QA package only. Tests use fixed synthetic markers. The fatal test closes this QA app."
            textSize = 18f
        })
        layout.addView(actionButton("Send Tracer non-fatal test") {
            TracerCrashReport.report(
                IllegalStateException("BanyaTimer-QA-TRACER-EVENT"),
                issueKey = "BANYATIMER-QA-TRACER",
            )
            showResult("Tracer test submitted. Check the Tracer QA project.")
        })
        layout.addView(actionButton("Send Sentry non-fatal test") {
            Sentry.captureException(IllegalStateException("BanyaTimer-QA-SENTRY-EVENT"))
            showResult("Sentry test submitted. Check the Sentry QA environment.")
        })
        layout.addView(actionButton("Test uncaught JVM handler chain", destructive = true) {
            AlertDialog.Builder(this)
                .setTitle("QA-only fatal test")
                .setMessage("This deliberately crashes only the isolated QA app. Production app data is not affected. Continue?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Crash QA app") { _, _ ->
                    Handler(Looper.getMainLooper()).post {
                        throw IllegalStateException("BanyaTimer-QA-FATAL-HANDLER-CHAIN")
                    }
                }
                .show()
        })
        setContentView(layout)
    }

    private fun actionButton(label: String, destructive: Boolean = false, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            contentDescription = label
            isAllCaps = false
            if (destructive) setTextColor(0xFFB00020.toInt())
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = 20 }
        }

    private fun showResult(message: String) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show()
    }
}
