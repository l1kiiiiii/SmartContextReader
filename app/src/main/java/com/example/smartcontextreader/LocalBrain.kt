package com.example.smartcontextreader

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalBrain(context: Context) {
    private var llmInference: LlmInference? = null
    private var initError: String? = null

    init {
        // FIXED: We are now looking for the standardized name "llm_model.bin"

        val path = "/data/local/tmp/llm_model.bin"
        val modelFile = File(path)

        Log.d("LocalBrain", "Looking for model at: $path")

        if (modelFile.exists()) {
            Log.d("LocalBrain", "File found! Size: ${modelFile.length()}")
            try {
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelFile.absolutePath)
                    .setMaxTokens(1024)
                    .build()

                llmInference = LlmInference.createFromOptions(context, options)
            } catch (e: Exception) {
                initError = "Brain Crash: ${e.message}"
                Log.e("LocalBrain", "Init Failed", e)
            }
        } else {
            // This will show on your screen if the rename didn't work
            initError = "File NOT found at: $path"
            Log.e("LocalBrain", initError!!)
        }
    }

    suspend fun simulateScenario(pageText: String): String = withContext(Dispatchers.IO) {
        if (initError != null) return@withContext "⚠️ $initError"
        if (llmInference == null) return@withContext "⚠️ Brain not ready."

        try {
            val prompt = "Based on this text, generate a strategy scenario:\n\n$pageText"
            return@withContext llmInference?.generateResponse(prompt) ?: "No response."
        } catch (e: Exception) {
            return@withContext "⚠️ Generation Error: ${e.message}"
        }
    }
}