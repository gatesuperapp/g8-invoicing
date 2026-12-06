package com.a4a.g8invoicing.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * WorkManager periodic job that calls [BackupRepository.runOnceBlocking]
 * once per 24h window (subject to WorkManager's batching + Doze
 * deferrals). The repository owns all the logic (zip creation, SAF
 * write, markSuccess/markError), so this worker is a thin bridge.
 *
 * Returns:
 *   - [Result.success] on a successful write — WorkManager keeps the
 *     periodic schedule rolling.
 *   - [Result.retry] on a presumed transient error (IO, write open
 *     fails). WorkManager will re-run on an exponential backoff within
 *     the same 24h window, then roll to the next scheduled slot.
 *   - [Result.failure] on URI loss (SecurityException wrapped as the
 *     "Permission perdue" string). The repository has already marked the
 *     error state; the user needs to re-pick a folder before another
 *     backup can succeed, so retrying blindly would just burn battery.
 */
class BackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val backup: BackupRepository by inject()

    override suspend fun doWork(): Result {
        if (!backup.isActive()) {
            // Module was disabled between schedule and execution — nothing
            // to do, don't fail the chain either.
            return Result.success()
        }
        return when (val outcome = backup.runOnceBlocking()) {
            is BackupOutcome.Success -> Result.success()
            is BackupOutcome.Error -> {
                val lostPermission = outcome.message.contains("Permission perdue")
                if (lostPermission) Result.failure() else Result.retry()
            }
        }
    }
}
