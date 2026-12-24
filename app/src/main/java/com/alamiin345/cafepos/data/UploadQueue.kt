package com.alamiin345.cafepos.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class UploadQueue @Inject constructor(@param:ApplicationContext private val context: Context, private val sales: SaleDao) {
    suspend fun followSales() = sales.observeNewestWaiting().filterNotNull().distinctUntilChanged()
        .collect { enqueue(ExistingWorkPolicy.APPEND_OR_REPLACE) }

    fun uploadNow() = enqueue(ExistingWorkPolicy.REPLACE)

    private fun enqueue(policy: ExistingWorkPolicy) {
        val work = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("upload-sales", policy, work)
    }
}

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun uploader(): Uploader
    }

    override suspend fun doWork(): Result {
        val uploader = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).uploader()
        return if (uploader.uploadAll()) Result.success() else Result.retry()
    }
}

class PhoneConnection(context: Context) : Connection {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    override fun isOnline() =
        manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
