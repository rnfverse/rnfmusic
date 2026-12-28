package com.rnfverse.rnfmusic.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import com.rnfverse.rnfmusic.MainActivity

/**
 * Tiny helper activity running in its own `:restart` process so switching RnfMusic accounts
 * restarts the main app process cleanly on all Android versions (8–16) without the app just closing.
 */
class AccountRestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val oldPid = intent.getIntExtra(EXTRA_OLD_PID, -1)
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
                overridePendingTransition(0, 0)
                finish()
                Process.killProcess(Process.myPid())
            },
            140L,
        )
    }

    companion object {
        const val EXTRA_OLD_PID = "extra_old_pid"
    }
}
