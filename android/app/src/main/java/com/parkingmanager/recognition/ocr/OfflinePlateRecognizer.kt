package com.parkingmanager.recognition.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.parkingmanager.domain.usecase.NormalizeVehicleNumberUseCase
import com.parkingmanager.recognition.processor.NumberPlatePreprocessor
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class PlateRecognitionResult(
    val bestCandidate: String,
    val isValidFormat: Boolean,
    val rawText: String
)

interface NumberPlateRecognizer {
    suspend fun recognize(bitmap: Bitmap): PlateRecognitionResult
}

@Singleton
class OfflinePlateRecognizer @Inject constructor(
    private val preprocessor: NumberPlatePreprocessor,
    private val normalizeVehicleNumber: NormalizeVehicleNumberUseCase
) : NumberPlateRecognizer {

    private val client by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun recognize(bitmap: Bitmap): PlateRecognitionResult {
        val processed = preprocessor.preprocess(bitmap)
        val raw = runMlKit(processed)
        val lines = raw.lines()
            .map { normalizeVehicleNumber(it) }
            .filter { it.length >= 6 }

        val joined = normalizeVehicleNumber(raw)
        val validMatch = (lines + joined).firstOrNull {
            normalizeVehicleNumber.isValidIndianPlate(it)
        }

        val best = validMatch ?: lines.maxByOrNull { it.length } ?: joined
        return PlateRecognitionResult(
            bestCandidate = best,
            isValidFormat = normalizeVehicleNumber.isValidIndianPlate(best),
            rawText = raw
        )
    }

    private suspend fun runMlKit(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            client.process(image)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }
}

