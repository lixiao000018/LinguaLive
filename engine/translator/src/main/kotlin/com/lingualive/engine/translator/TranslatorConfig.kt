package com.lingualive.engine.translator

data class TranslatorConfig(
    val modelPath: String,
    val device: Device = Device.CPU,
    val numThreads: Int = 4,
    val computeType: ComputeType = ComputeType.INT8
) {
    enum class Device { CPU, GPU }
    enum class ComputeType { FLOAT32, FLOAT16, INT8 }
}
