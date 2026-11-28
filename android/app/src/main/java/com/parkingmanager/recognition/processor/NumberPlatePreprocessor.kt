package com.parkingmanager.recognition.processor

import android.graphics.Bitmap
import android.util.Log
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NumberPlatePreprocessor @Inject constructor() {
    private val openCvReady: Boolean by lazy {
        runCatching { OpenCVLoader.initLocal() }.getOrDefault(false)
    }

    /**
     * Enhances contrast and attempts to crop the number plate region using OpenCV.
     * Falls back to the original bitmap if OpenCV cannot isolate a clear rectangular plate.
     */
    fun preprocess(input: Bitmap): Bitmap {
        if (!openCvReady) {
            Log.w("NumberPlatePreprocessor", "OpenCV not initialized; using raw bitmap")
            return input
        }

        val src = Mat()
        val gray = Mat()
        val filtered = Mat()
        val claheMat = Mat()
        val edges = Mat()
        return try {
            Utils.bitmapToMat(input, src)
            Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.bilateralFilter(gray, filtered, 11, 17.0, 17.0)

            val clahe = Imgproc.createCLAHE(2.5, Size(8.0, 8.0))
            clahe.apply(filtered, claheMat)

            Imgproc.Canny(claheMat, edges, 30.0, 200.0)
            val contours = mutableListOf<MatOfPoint>()
            Imgproc.findContours(
                edges,
                contours,
                Mat(),
                Imgproc.RETR_TREE,
                Imgproc.CHAIN_APPROX_SIMPLE
            )

            val plateRect = contours
                .asSequence()
                .map { Imgproc.boundingRect(it) }
                .filter { rect ->
                    val aspect = rect.width.toFloat() / rect.height.coerceAtLeast(1)
                    rect.width > input.width * 0.2f &&
                        rect.height > input.height * 0.05f &&
                        aspect in 1.8f..6.0f
                }
                .maxByOrNull { it.width * it.height }

            val targetMat = if (plateRect != null) {
                Mat(claheMat, plateRect)
            } else {
                claheMat
            }

            val rgbaOut = Mat()
            Imgproc.cvtColor(targetMat, rgbaOut, Imgproc.COLOR_GRAY2RGBA)
            Bitmap.createBitmap(rgbaOut.cols(), rgbaOut.rows(), Bitmap.Config.ARGB_8888).also {
                Utils.matToBitmap(rgbaOut, it)
                rgbaOut.release()
            }
        } catch (t: Throwable) {
            Log.w("NumberPlatePreprocessor", "Preprocessing failed, using raw bitmap", t)
            input
        } finally {
            src.release()
            gray.release()
            filtered.release()
            claheMat.release()
            edges.release()
        }
    }
}

