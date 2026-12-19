package com.example.core.qr

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeEngine {

    /**
     * Generates a real, scannable ZXing QR code bitmap with Error Correction Level H
     * so a small centered AirLink badge can be overlaid without breaking decoding.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 768): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        val darkColor = Color.rgb(16, 20, 42)
        val lightColor = Color.WHITE
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    /**
     * CameraX ImageAnalysis analyzer decoding real camera Y-plane frames using ZXing.
     */
    class ZxingQrAnalyzer(
        private val onDecoded: (String) -> Unit
    ) : ImageAnalysis.Analyzer {

        private val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
        @Volatile
        private var lastDecodedValue: String? = null
        private var lastDecodeTimeMs: Long = 0L

        override fun analyze(image: ImageProxy) {
            try {
                val plane = image.planes.firstOrNull() ?: return
                val buffer = plane.buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)

                val source = PlanarYUVLuminanceSource(
                    bytes,
                    image.width,
                    image.height,
                    0,
                    0,
                    image.width,
                    image.height,
                    false
                )
                val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
                val result = runCatching { reader.decodeWithState(binaryBitmap) }.getOrNull()
                val text = result?.text
                val now = System.currentTimeMillis()
                if (!text.isNullOrBlank() && (text != lastDecodedValue || now - lastDecodeTimeMs > 2500L)) {
                    lastDecodedValue = text
                    lastDecodeTimeMs = now
                    onDecoded(text)
                }
            } finally {
                reader.reset()
                image.close()
            }
        }
    }
}
