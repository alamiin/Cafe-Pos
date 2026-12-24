package com.alamiin345.cafepos

import android.app.Application
import com.alamiin345.cafepos.data.UploadQueue
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CafePosApp : Application() {
    @Inject lateinit var uploads: UploadQueue
    @Inject lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        scope.launch { uploads.followSales() }
    }
}
