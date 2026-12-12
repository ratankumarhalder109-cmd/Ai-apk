package com.yesmin.ai.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.yesmin.ai.gemini.GeminiRepository
import java.io.ByteArrayOutputStream

class ImageAnalysisManager(
    private val context: Context,
    private val geminiRepository: GeminiRepository
) {
    suspend fun analyzePhotoUri(uri: Uri, question: String): Result<String> {
        val base64 = context.contentResolver.openInputStream(uri)?.use { stream ->
            val bitmap = BitmapFactory.decodeStream(stream)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } ?: return Result.failure(IllegalArgumentException("Could not read selected image."))

        return geminiRepository.analyzeImageBase64(
            base64Image = base64,
            mimeType = "image/jpeg",
            question = question.ifBlank { "Is photo mein kya hai?" }
        )
    }
}
