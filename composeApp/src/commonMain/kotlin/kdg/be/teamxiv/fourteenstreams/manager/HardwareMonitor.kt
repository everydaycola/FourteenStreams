package kdg.be.teamxiv.fourteenstreams.manager

expect class HardwareMonitor {
    fun getMemoryStats(): Float
    fun getAppMemoryUsage(): Int
    fun getDeviceTemperature(): Float
}