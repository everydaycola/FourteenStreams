package kdg.be.teamxiv.fourteenstreams.manager

import platform.Foundation.*
import kotlinx.cinterop.*
import platform.darwin.*

/**
 * iOS-specific implementation of [HardwareMonitor].
 * This class provides methods to monitor system-level and app-specific hardware statistics
 * such as memory usage and thermal state on iOS devices.
 */
actual class HardwareMonitor {

    /**
     * Retrieves the current system-wide memory load as a percentage.
     * Uses [NSProcessInfo] and Mach task info to calculate available memory.
     *
     * @return A float representing the available memory as a percentage of total physical memory.
     */
    actual fun getMemoryStats(): Float {
        val totalMemoryBytes = NSProcessInfo.processInfo.physicalMemory.toDouble()
        val usedMemoryBytes = getUsedMemoryBytes().toDouble()
        val availableMemoryBytes = totalMemoryBytes - usedMemoryBytes
        val availablePercent = (availableMemoryBytes / totalMemoryBytes) * 100.0
        return availablePercent.toFloat()
    }

    /**
     * Retrieves the current memory footprint of the application in megabytes.
     * This measures the physical memory currently held by the process (resident set size proxy).
     *
     * @return The amount of memory currently used by the app in MB.
     */
    actual fun getAppMemoryUsage(): Int {
        val bytes = getUsedMemoryBytes()
        return (bytes / (1024 * 1024)).toInt()
    }

    /**
     * Retrieves a proxy for the device temperature based on the system's thermal state.
     * iOS does not provide direct CPU/Battery temperature APIs to third-party apps,
     * so we map thermal states to estimated Celsius values.
     *
     * @return A float representing an estimated temperature in degrees Celsius.
     */
    actual fun getDeviceTemperature(): Float {
        return when (NSProcessInfo.processInfo.thermalState) {
            NSProcessInfoThermalState.NSProcessInfoThermalStateNominal -> 25.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateFair -> 35.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateSerious -> 45.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateCritical -> 55.0f
            else -> 0.0f
        }
    }

    /**
     * Internal helper to retrieve the application's physical footprint using Mach kernel APIs.
     */
    @OptIn(ExperimentalForeignApi::class)
    private fun getUsedMemoryBytes(): Long = memScoped {
        val taskVmStats = alloc<task_vm_info>()
        val count = alloc<mach_msg_type_number_tVar>()

        val sizeOfStruct = sizeOf<task_vm_info>()
        val sizeOfInteger = sizeOf<integer_tVar>()
        count.value = (sizeOfStruct / sizeOfInteger).toUInt()

        val result = task_info(
            mach_task_self_,
            TASK_VM_INFO.toUInt(),
            taskVmStats.ptr.reinterpret(),
            count.ptr
        )

        if (result == KERN_SUCCESS) {
            taskVmStats.phys_footprint.toLong()
        } else {
            0L
        }
    }
}