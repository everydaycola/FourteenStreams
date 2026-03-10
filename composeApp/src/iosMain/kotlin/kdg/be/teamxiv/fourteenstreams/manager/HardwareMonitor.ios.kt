package kdg.be.teamxiv.fourteenstreams.manager

import platform.Foundation.*
import kotlinx.cinterop.*
import platform.darwin.*

actual class HardwareMonitor {

    actual fun getMemoryStats(): Float {
        val totalMemoryBytes = NSProcessInfo.processInfo.physicalMemory.toDouble()
        val usedMemoryBytes = getUsedMemoryBytes().toDouble()
        val availableMemoryBytes = totalMemoryBytes - usedMemoryBytes
        val availablePercent = (availableMemoryBytes / totalMemoryBytes) * 100.0
        return availablePercent.toFloat()
    }
    actual fun getAppMemoryUsage(): Int {
        val bytes = getUsedMemoryBytes()
        return (bytes / (1024 * 1024)).toInt()
    }

    actual fun getDeviceTemperature(): Float {
        return when (NSProcessInfo.processInfo.thermalState) {
            NSProcessInfoThermalState.NSProcessInfoThermalStateNominal -> 25.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateFair -> 35.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateSerious -> 45.0f
            NSProcessInfoThermalState.NSProcessInfoThermalStateCritical -> 55.0f
            else -> 0.0f
        }
    }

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