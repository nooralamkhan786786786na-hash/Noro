package com.example.data.autopilot

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.ai.AiContentService
import com.example.data.ai.AiMediaService
import com.example.data.instagram.InstagramOAuthManager
import com.example.data.instagram.InstagramPublisherService
import com.example.data.local.StudioRepository
import java.util.concurrent.TimeUnit

private const val TAG = "AutopilotWorker"
private const val UNIQUE_WORK_NAME = "noor_social_ai_autopilot_periodic"

class AutopilotWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = StudioRepository(applicationContext)
        val aiContent = AiContentService()
        val aiMedia = AiMediaService(applicationContext)
        val oAuth = InstagramOAuthManager(applicationContext)
        val publisher = InstagramPublisherService(repository = repository)

        return try {
            val engine = AutopilotEngine(
                context = applicationContext,
                repository = repository,
                aiContentService = aiContent,
                aiMediaService = aiMedia,
                oAuthManager = oAuth,
                publisherService = publisher
            )
            val report = engine.runAutopilotCycle(publishNowIfConnected = false)
            Log.d(TAG, report.summary)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "AutopilotWorker error", e)
            Result.retry()
        } finally {
            aiMedia.shutdown()
        }
    }
}

object AutopilotScheduler {
    fun syncSchedule(context: Context, enabled: Boolean, forceUpdate: Boolean = false) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AutopilotWorker>(2, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            if (forceUpdate) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
