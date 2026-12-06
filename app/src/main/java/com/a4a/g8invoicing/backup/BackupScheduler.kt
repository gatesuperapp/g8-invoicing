package com.a4a.g8invoicing.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * WorkManager plumbing for the recurring backup job. Kept as a plain
 * object with static enqueue/cancel so it stays trivially callable from
 * both the repository (on activation / deactivation) and MainActivity
 * boot (to re-arm the schedule after an app reinstall — WorkManager's
 * KEEP policy makes this idempotent, no duplicate work queued).
 */
object BackupScheduler {

    private const val UNIQUE_NAME = "g8_backup_recurring"

    /**
     * Schedule the 24h periodic backup. If [nextcloud] is true the
     * underlying destination is detected as a Nextcloud-provided
     * DocumentsProvider, so we require UNMETERED networking (wifi) to
     * avoid chewing through the user's mobile data on each sync.
     * Otherwise (local, SD card, Syncthing LAN), network is not
     * required — the write stays device-local.
     *
     * Uses [ExistingPeriodicWorkPolicy.UPDATE] so that re-scheduling
     * (e.g. after a "Change folder" that toggles Nextcloud vs local) picks
     * up the new constraints without having to cancel first.
     */
    fun schedule(context: Context, nextcloud: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiredNetworkType(if (nextcloud) NetworkType.UNMETERED else NetworkType.NOT_REQUIRED)
            .build()

        val request = PeriodicWorkRequestBuilder<BackupWorker>(
            24, TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            // Keep retries tight on write failures — the SAF target is
            // usually just offline (Nextcloud paused, SD card unmounted);
            // once it comes back we want the retry to land sooner rather
            // than later. WorkManager clamps the first retry to this
            // value and backs off exponentially from there.
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                15, TimeUnit.MINUTES,
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
    }
}
