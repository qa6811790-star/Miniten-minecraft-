package com.miniten.launcher.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.miniten.launcher.models.DeviceResourceInfo

/**
 * Reads live Android device memory and internal storage stats without extra permissions.
 */
object DeviceInfoProvider {
    fun read(context: Context): DeviceResourceInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val availableBytes = statFs.availableBlocksLong * statFs.blockSizeLong

        val gbFactor = 1024f * 1024f * 1024f
        val mbFactor = 1024L * 1024L

        return DeviceResourceInfo(
            availableRamMb = memoryInfo.availMem / mbFactor,
            totalRamMb = memoryInfo.totalMem / mbFactor,
            availableStorageGb = availableBytes / gbFactor,
            totalStorageGb = totalBytes / gbFactor,
            architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        )
    }
}
