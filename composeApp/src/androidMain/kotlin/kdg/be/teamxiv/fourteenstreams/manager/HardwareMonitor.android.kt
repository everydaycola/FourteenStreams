package kdg.be.teamxiv.fourteenstreams.manager

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug

/**
 * Android-specific implementation of [HardwareMonitor].
 * This class provides methods to monitor system-level and app-specific hardware statistics
 * such as memory usage and device temperature.
 */
actual class HardwareMonitor(private val context: Context) {

    /**
     * Retrieves the current system-wide memory load as a percentage.
     *
     * @return A float representing the available memory as a percentage of total system memory.
     */
    actual fun getMemoryStats(): Float {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)


        val availableMb = (memoryInfo.availMem / (1024 * 1024)).toFloat()
        val totalMb = (memoryInfo.totalMem / (1024 * 1024)).toFloat()

        return (availableMb / totalMb) * 100
    }

    /**
     * Retrieves the current private memory usage of the application in megabytes.
     * This specifically tracks "Private Dirty" memory, which is RAM held exclusively by the app process.
     *
     * @return The amount of memory currently used by the app in MB.
     */
    actual fun getAppMemoryUsage(): Int {
        val debugMemInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(debugMemInfo)

        // Total Private Dirty memory is usually the best indicator of actual RAM your app is holding
        val appUsedMb = debugMemInfo.totalPrivateDirty / 1024
        return appUsedMb
    }

    /**
     * Retrieves the current device temperature, specifically the battery temperature as a proxy.
     *
     * @return A float representing the temperature in degrees Celsius.
     */
    actual fun getDeviceTemperature(): Float {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, intentFilter)

        // Temperature is returned in tenths of a degree Celsius
        val temp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempCelsius = temp / 10.0f

        return tempCelsius
    }
}
