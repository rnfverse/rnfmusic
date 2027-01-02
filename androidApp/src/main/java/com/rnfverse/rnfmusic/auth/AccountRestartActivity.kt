package com.rnfverse.rnfmusic.auth

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.rnfverse.rnfmusic.MainActivity

/**
 * Tiny helper activity running in its own `:restart` process so switching RnfMusic accounts
 * feels like a smooth branded in-app reload on all Android versions (8–16) while safely swapping
 * the isolated Room DB and DataStore files before Koin opens them.
 */
class AccountRestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#0A0A0C"))
                addView(
                    ProgressBar(this@AccountRestartActivity).apply {
                        isIndeterminate = true
                    },
                )
                addView(
                    TextView(this@AccountRestartActivity).apply {
                        text = "Switching account…"
                        setTextColor(Color.parseColor("#F5F3EE"))
                        textSize = 16f
                        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        setPadding(0, 32, 0, 0)
                        gravity = Gravity.CENTER
                    },
                )
            }
        setContentView(root)

        val oldPid = intent.getIntExtra(EXTRA_OLD_PID, -1)
        Handler(Looper.getMainLooper()).postDelayed(
            {
                if (oldPid > 0 && oldPid != Process.myPid()) {
                    runCatching { Process.killProcess(oldPid) }
                }
                Handler(Looper.getMainLooper()).postDelayed(
                    {
                        val relaunch =
                            Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                            }
                        startActivity(relaunch)
                        @Suppress("DEPRECATION")
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                        finish()
                        Process.killProcess(Process.myPid())
                    },
                    180L,
                )
            },
            240L,
        )
    }

    companion object {
        const val EXTRA_OLD_PID = "extra_old_pid"
    }
}
