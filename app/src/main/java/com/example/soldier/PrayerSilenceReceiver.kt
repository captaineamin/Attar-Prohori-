package com.example.soldier

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.HikmatixApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerSilenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? HikmatixApp
        if (app == null || !app.ensureUnlockedStorageInitialized()) {
            pendingResult.finish()
            return
        }

        val action = intent.getStringExtra(PrayerSilenceScheduler.EXTRA_SILENCE_ACTION)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.repository.getSettingsSnapshot()
                when (action) {
                    PrayerSilenceScheduler.ACTION_ENTER_SILENT -> {
                        if (settings.prayerSilenceEnabled) {
                            PrayerSilenceScheduler.enterSilentMode(
                                context = context,
                                app = app,
                                currentSavedPrevFilter = settings.prayerSilencePreviousFilter
                            )
                        }
                    }
                    PrayerSilenceScheduler.ACTION_EXIT_SILENT -> {
                        PrayerSilenceScheduler.restorePreviousFilterIfSaved(
                            context = context,
                            app = app,
                            savedPrevFilter = settings.prayerSilencePreviousFilter
                        )
                    }
                }
                PrayerSilenceScheduler.scheduleNext(context)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("PrayerSilenceReceiver", "Prayer silence update skipped: ${t.javaClass.simpleName}", t)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
