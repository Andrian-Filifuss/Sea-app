package com.example.data

import android.util.Log
import com.example.core.AppLang
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

class AiTranslationService {
    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    suspend fun translateMessage(text: String, targetLang: AppLang): Result<String> {
        return try {
            val prompt = "Translate the following chat message naturally into ${targetLang.label} (${targetLang.code}). " +
                "Return ONLY the translated text without quotes or explanation:\n\n$text"
            val response = withTimeout(45_000L) {
                model.generateContent(prompt)
            }
            val translated = response.text?.trim()
            if (!translated.isNullOrBlank()) {
                Result.success(translated)
            } else {
                Result.failure(IllegalStateException("Terjemahan kosong dari model."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(IllegalStateException("Waktu terjemahan habis. Coba lagi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "AiTranslationService"
    }
}
