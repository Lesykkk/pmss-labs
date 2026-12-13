package com.example.drivingstyleanalyzer.integrations.ml

import android.content.Context
import com.example.drivingstyleanalyzer.models.AiInsight
import com.example.drivingstyleanalyzer.models.DrivingStyle
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/** Anything that turns a window of accelerometer values into probabilities of [DrivingStyle]. */
fun interface StyleClassifier {
    fun classify(window: FloatArray): AiInsight
}

/**
 * Wrapper around the TensorFlow Lite model from assets.
 *
 * Input:  float32 [1, WINDOW_SIZE, AXES] — raw x, y, z in m/s², 20 Hz, oldest sample first.
 * Output: float32 [1, 3] — softmax probabilities in [DrivingStyle] order.
 */
class DrivingStyleClassifier(context: Context) : StyleClassifier, AutoCloseable {
    private val interpreter = Interpreter(loadModelFile(context), Interpreter.Options().setNumThreads(2))
    private val input = ByteBuffer.allocateDirect(WINDOW_SIZE * AXES * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
    private val output = Array(1) { FloatArray(DrivingStyle.entries.size) }

    init {
        val inputShape = interpreter.getInputTensor(0).shape()
        val outputShape = interpreter.getOutputTensor(0).shape()
        require(inputShape.contentEquals(intArrayOf(1, WINDOW_SIZE, AXES))) {
            "Unexpected model input ${inputShape.contentToString()}"
        }
        require(outputShape.contentEquals(intArrayOf(1, DrivingStyle.entries.size))) {
            "Unexpected model output ${outputShape.contentToString()}"
        }
    }

    @Synchronized
    override fun classify(window: FloatArray): AiInsight {
        require(window.size == WINDOW_SIZE * AXES) { "Window must contain ${WINDOW_SIZE * AXES} values" }
        input.rewind()
        window.forEach(input::putFloat)
        input.rewind()

        val started = System.nanoTime()
        interpreter.run(input, output)
        val elapsedUs = (System.nanoTime() - started) / 1_000

        val probabilities = output[0].toList()
        val best = probabilities.indices.maxBy { probabilities[it] }
        return AiInsight(DrivingStyle.entries[best], probabilities[best], probabilities, elapsedUs)
    }

    @Synchronized
    override fun close() = interpreter.close()

    private fun loadModelFile(context: Context): MappedByteBuffer =
        context.assets.openFd(MODEL_FILE).use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, descriptor.startOffset, descriptor.declaredLength)
            }
        }

    companion object {
        const val MODEL_FILE = "driving_style.tflite"
        const val WINDOW_SIZE = 20
        const val AXES = 3
    }
}
