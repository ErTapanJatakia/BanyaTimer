package com.banyatimer.diagnostics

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

/** QA-only telemetry harness. Uses fixed synthetic markers; never include user/session data. */
class DiagnosticsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        layout.addView(TextView(this).apply {
            text = "BanyaTimer QA Diagnostics\n\nPrivate QA utility only. Sends fixed synthetic markers after confirmation; never reads BanyaTimer sessions or personal data. Do not install or distribute this build publicly."
            textSize = 18f
        })
        layout.addView(actionButton("Send Tracer non-fatal test") {
            confirmSyntheticSubmission("Tracer synthetic event") {
                TracerCrashReport.report(
                    IllegalStateException("BanyaTimer-QA-TRACER-EVENT"),
                    issueKey = "BANYATIMER-QA-TRACER",
                )
                showResult("Tracer submission requested. Verify receipt in the private Tracer QA project.")
            }
        })
        layout.addView(actionButton("Send Sentry non-fatal test") {
            confirmSyntheticSubmission("Sentry synthetic event") {
                Sentry.captureException(IllegalStateException("BanyaTimer-QA-SENTRY-EVENT"))
                showResult("Sentry submission requested. Verify receipt in the private Sentry QA environment.")
            }
        })
        layout.addView(actionButton("Test uncaught JVM handler chain", destructive = true) {
            AlertDialog.Builder(this)
                .setTitle("QA-only fatal test")
                .setMessage("This deliberately crashes only the isolated QA diagnostics app. Continue?")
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

    private fun confirmSyntheticSubmission(label: String, submit: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Confirm private QA transmission")
            .setMessage(
                "This sends one fixed synthetic $label marker to its configured QA service. " +
                    "No BanyaTimer session, note, temperature, humidity or account data is included. " +
                    "Continue only on an owner-controlled private QA build."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Send synthetic event") { _, _ -> submit() }
            .show()
    }

    private fun showResult(message: String) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show()
    }
}
