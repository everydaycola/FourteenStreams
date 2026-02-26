package kdg.be.teamxiv.fourteenstreams.manager

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug

actual class HardwareMonitor(private val context: Context) {

    // 1. Get System Memory Info
    actual fun getMemoryStats(): Float {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)


        val availableMb = (memoryInfo.availMem / (1024 * 1024)).toFloat()
        val totalMb = (memoryInfo.totalMem / (1024 * 1024)).toFloat()

        return (availableMb / totalMb) * 100
    }

    // 2. Get App's Specific Memory Usage
    actual fun getAppMemoryUsage(): Int {
        val debugMemInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(debugMemInfo)

        // Total Private Dirty memory is usually the best indicator of actual RAM your app is holding
        val appUsedMb = debugMemInfo.totalPrivateDirty / 1024
        return appUsedMb
    }

    // 3. Get Battery Temperature
    actual fun getDeviceTemperature(): Float {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, intentFilter)

        // Temperature is returned in tenths of a degree Celsius
        val temp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempCelsius = temp / 10.0f

        return tempCelsius
    }
}