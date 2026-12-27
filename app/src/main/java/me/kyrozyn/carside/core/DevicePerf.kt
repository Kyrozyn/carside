package me.kyrozyn.carside.core

import android.app.ActivityManager
import android.content.Context

object DevicePerf {
    private const val LOW_RAM_THRESHOLD_BYTES = 3_500L * 1024L * 1024L // ~3.5 GB

    @Volatile
    private var cachedIsLowEnd: Boolean? = null

    fun isLowEndDevice(context: Context): Boolean {
        cachedIsLowEnd?.let { return it }
        val result = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am == null) return@runCatching false
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            am.isLowRamDevice || memInfo.totalMem in 1L..LOW_RAM_THRESHOLD_BYTES
        }.getOrDefault(false)
        cachedIsLowEnd = result
        return result
    }
}
