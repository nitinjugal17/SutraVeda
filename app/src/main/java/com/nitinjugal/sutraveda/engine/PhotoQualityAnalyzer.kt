package com.nitinjugal.sutraveda.engine

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.get
import androidx.core.graphics.scale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

data class PhotoQualityReport(
    val hasPhoto: Boolean,
    val scorePct: Int,
    val isGood: Boolean,
    val headline: String,
    val detail: String,
    val tips: List<String>,
    val brightnessAvg: Int = 0,
    val clarityScore: Int = 0,
    val lightingBalancePct: Int = 100
)

/**
 * Lightweight, 100% offline image quality analyzer that helps users capture
 * clear, evenly lit palm and face photos for more reliable visual analysis.
 */
object PhotoQualityAnalyzer {

    fun assess(bitmap: Bitmap?, isPalm: Boolean): PhotoQualityReport {
        if (bitmap == null || bitmap.width < 16 || bitmap.height < 16) {
            return if (isPalm) {
                PhotoQualityReport(
                    hasPhoto = false,
                    scorePct = 0,
                    isGood = false,
                    headline = "Slider Estimate Active",
                    detail = "Take or pick a bright palm photo so SutraVeda can trace real hand creases instead of using sliders.",
                    tips = listOf(
                        "Open your dominant palm flat with fingers relaxed",
                        "Stand near soft daylight or a bright room lamp",
                        "Keep wrist to fingertips centered inside the frame",
                        "Use a plain, contrasting background behind the hand"
                    )
                )
            } else {
                PhotoQualityReport(
                    hasPhoto = false,
                    scorePct = 0,
                    isGood = false,
                    headline = "Slider Estimate Active",
                    detail = "Take or pick a straight-on face photo for real lighting, thirds, and left-right symmetry analysis.",
                    tips = listOf(
                        "Hold camera at eye level and look straight ahead",
                        "Use a relaxed, neutral expression (mouth closed)",
                        "Brush hair back so your forehead and hairline show",
                        "Face even front light to avoid shadows on one cheek"
                    )
                )
            }
        }

        val w = bitmap.width.coerceAtMost(128)
        val h = bitmap.height.coerceAtMost(128)
        val scaled = bitmap.scale(w, h, true)
        val lum = FloatArray(w * h)
        var sum = 0.0
        var leftSum = 0.0
        var leftCount = 0
        var rightSum = 0.0
        var rightCount = 0

        try {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val p = scaled[x, y]
                    val l = 0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
                    lum[y * w + x] = l
                    sum += l
                    if (x < w / 2) {
                        leftSum += l
                        leftCount++
                    } else {
                        rightSum += l
                        rightCount++
                    }
                }
            }
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        }

        val avg = (sum / lum.size).toFloat()
        var sqDiffSum = 0.0
        for (v in lum) {
            val d = v - avg
            sqDiffSum += d * d
        }
        val contrastStd = sqrt(sqDiffSum / lum.size).toFloat()

        // Sobel gradient magnitude for crease / edge sharpness
        var edgeSum = 0.0
        var edgeCount = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val gx = -lum[(y - 1) * w + (x - 1)] + lum[(y - 1) * w + (x + 1)] -
                    2f * lum[y * w + (x - 1)] + 2f * lum[y * w + (x + 1)] -
                    lum[(y + 1) * w + (x - 1)] + lum[(y + 1) * w + (x + 1)]
                val gy = -lum[(y - 1) * w + (x - 1)] - 2f * lum[(y - 1) * w + x] -
                    lum[(y - 1) * w + (x + 1)] + lum[(y + 1) * w + (x - 1)] +
                    2f * lum[(y + 1) * w + x] + lum[(y + 1) * w + (x + 1)]
                edgeSum += hypot(gx, gy)
                edgeCount++
            }
        }
        val meanEdge = if (edgeCount > 0) (edgeSum / edgeCount).toFloat() else 0f

        val leftAvg = if (leftCount > 0) (leftSum / leftCount).toFloat() else avg
        val rightAvg = if (rightCount > 0) (rightSum / rightCount).toFloat() else avg
        val lrDiff = abs(leftAvg - rightAvg)
        val balancePct = (100f - (lrDiff / 1.4f)).toInt().coerceIn(25, 100)
        val clarityScore = (meanEdge * 1.45f).toInt().coerceIn(10, 100)

        // Composite quality score
        val brightScore = when {
            avg < 60f -> 35
            avg < 85f -> 68
            avg > 220f -> 45
            avg > 195f -> 74
            else -> 95
        }
        val contrastPts = (contrastStd * 1.8f).toInt().coerceIn(25, 98)
        val score = ((brightScore * 0.35f) + (clarityScore * 0.35f) + (contrastPts * 0.15f) + (balancePct * 0.15f))
            .toInt()
            .coerceIn(15, 99)

        val defaultTips = if (isPalm) {
            listOf(
                "Keep palm flat so major creases aren't curved away",
                "Avoid camera flash glare directly over the center",
                "Fill most of the guide box from wrist to fingertips"
            )
        } else {
            listOf(
                "Keep camera straight at eye level (no tilt up or down)",
                "Ensure forehead, eyes, nose, and chin are fully visible",
                "Stand facing a soft window for even left-right lighting"
            )
        }

        val (headline, detail, isGood) = when {
            avg < 65f -> Triple(
                "Needs More Light",
                "This photo is fairly dark (${avg.toInt()}/255 brightness). Move closer to daylight or turn on a front lamp so details show clearly.",
                false
            )
            avg > 218f -> Triple(
                "Too Bright / Glare",
                "Strong highlights (${avg.toInt()}/255) may wash out subtle lines or facial contours. Step slightly out of direct flash or sun.",
                false
            )
            !isPalm && lrDiff > 30f -> Triple(
                "Uneven Side Shadow",
                "One side of the face is noticeably brighter (${balancePct}% balance). Facing a window straight-on improves symmetry accuracy.",
                false
            )
            meanEdge < 14f || contrastStd < 20f -> Triple(
                "Soft Focus / Low Contrast",
                "Fine details look slightly blurred (clarity $clarityScore%). Hold steady for a moment against a plain background and retake.",
                false
            )
            else -> Triple(
                "Great Lighting • Clear Detail",
                if (isPalm) {
                    "Clear palm lighting (${avg.toInt()}/255) and crisp crease contrast ($clarityScore%). Ready for dependable reading."
                } else {
                    "Even lighting ($balancePct% balanced) and sharp contours ($clarityScore%). Ready for dependable thirds & symmetry scoring."
                },
                true
            )
        }

        return PhotoQualityReport(
            hasPhoto = true,
            scorePct = score,
            isGood = isGood,
            headline = headline,
            detail = detail,
            tips = defaultTips,
            brightnessAvg = avg.toInt(),
            clarityScore = clarityScore,
            lightingBalancePct = balancePct
        )
    }
}
