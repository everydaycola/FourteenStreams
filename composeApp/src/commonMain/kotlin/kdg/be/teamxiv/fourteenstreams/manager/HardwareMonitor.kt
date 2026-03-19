package kdg.be.teamxiv.fourteenstreams.manager

/**
 * An abstraction layer for monitoring device hardware stats.
 */
expect class HardwareMonitor {
    /**
     * A function that provides the current memory load in a percentage form.
     *
     * @return a float representing the memory load in percentage.
     */
    fun getMemoryStats(): Float
    /**
     * A function that provides the actual load on the memory in mb format.
     *
     * @return the amount of current load on memory in mb.
     */
    fun getAppMemoryUsage(): Int
    /**
     * A function that provides the current temperature of the device's processor.
     * @return a float with the current temperature of the processor.
     */
    fun getDeviceTemperature(): Float
}