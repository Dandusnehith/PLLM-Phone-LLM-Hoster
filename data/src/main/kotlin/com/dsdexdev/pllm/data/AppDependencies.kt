package com.dsdexdev.pllm.data

import com.dsdexdev.pllm.core.common.DeviceInfo
import com.dsdexdev.pllm.core.database.DatabaseRepository
import com.dsdexdev.pllm.core.device.DeviceDetector
import com.dsdexdev.pllm.core.device.PerformanceTier
import com.dsdexdev.pllm.inference.api.InferenceEngine
import com.dsdexdev.pllm.server.runtime.PLLMServer

interface AppDependencies {
    val inferenceEngine: InferenceEngine
    val server: PLLMServer
    val databaseRepository: DatabaseRepository
    val deviceDetector: DeviceDetector
    fun getDeviceInfo(): DeviceInfo
    fun getPerformanceTier(): PerformanceTier?
}
