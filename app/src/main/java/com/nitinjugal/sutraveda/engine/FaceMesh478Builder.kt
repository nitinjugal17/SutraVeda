package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.NormalizedLandmark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates an anatomically structured 478-point MediaPipe Face Landmarker mesh
 * (indices 0..467 canonical face surface + 468..477 iris landmarks = 478 points)
 * parameterized by facial thirds, eye spacing, nose length, jaw width, and symmetry skew.
 */
object FaceMesh478Builder {

    const val TOTAL_LANDMARKS = 478
    const val CANONICAL_FACE_POINTS = 468
    const val IRIS_POINTS = 10

    // Key semantic anchor indices matching MediaPipe Face Mesh canonical map
    const val IDX_TRICHION = 10
    const val IDX_FOREHEAD_MID = 151
    const val IDX_GLABELLA = 9
    const val IDX_NOSE_TIP = 1
    const val IDX_SUBNASALE = 2
    const val IDX_MENTON = 152
    const val IDX_LEFT_EYE_OUT = 33
    const val IDX_LEFT_EYE_IN = 133
    const val IDX_RIGHT_EYE_IN = 362
    const val IDX_RIGHT_EYE_OUT = 263
    const val IDX_LEFT_IRIS = 468
    const val IDX_RIGHT_IRIS = 473
    const val IDX_LEFT_MOUTH = 61
    const val IDX_RIGHT_MOUTH = 291
    const val IDX_LEFT_CHEEK = 234
    const val IDX_RIGHT_CHEEK = 454

    // Contiguous ordered chains of our generated 478 array for clean wireframe rendering
    val FACE_OVAL_INDICES: List<Int> = (0 until 36).toList() + listOf(0)
    val LEFT_BROW_INDICES: List<Int> = (36 until 46).toList()
    val RIGHT_BROW_INDICES: List<Int> = (46 until 56).toList()
    val LEFT_EYE_INDICES: List<Int> = (56 until 72).toList() + listOf(56)
    val RIGHT_EYE_INDICES: List<Int> = (72 until 88).toList() + listOf(72)
    val NOSE_BRIDGE_INDICES: List<Int> = (88 until 98).toList()
    val NOSE_BASE_INDICES: List<Int> = (98 until 116).toList()
    val OUTER_LIP_INDICES: List<Int> = (116 until 136).toList() + listOf(116)
    val INNER_LIP_INDICES: List<Int> = (136 until 156).toList() + listOf(136)
    val LEFT_IRIS_RING: List<Int> = listOf(469, 470, 471, 472, 469)
    val RIGHT_IRIS_RING: List<Int> = listOf(474, 475, 476, 477, 474)

    fun build(
        upperRatio: Float,
        middleRatio: Float,
        lowerRatio: Float,
        eyeSpacingRatio: Float = 0.46f,
        noseLengthRatio: Float = 0.33f,
        jawWidthRatio: Float = 0.77f,
        symmetryScore: Float = 86.4f
    ): List<NormalizedLandmark> {
        val total = (upperRatio + middleRatio + lowerRatio).coerceAtLeast(0.01f)
        val u = upperRatio / total
        val m = middleRatio / total
        val l = lowerRatio / total

        val topY = 0.13f
        val bottomY = 0.87f
        val faceH = bottomY - topY
        val glabellaY = topY + faceH * u
        val subnasaleY = glabellaY + faceH * m
        val browY = glabellaY - faceH * 0.015f
        val eyeY = glabellaY + faceH * (0.145f * m / 0.33f).coerceIn(0.08f, 0.19f)
        val noseTipY = (subnasaleY - faceH * 0.045f * (noseLengthRatio / 0.33f)).coerceIn(eyeY + 0.07f, subnasaleY - 0.015f)
        val mouthY = subnasaleY + faceH * l * 0.34f
        val halfFaceW = 0.30f
        val jawScale = (jawWidthRatio / 0.77f).coerceIn(0.82f, 1.15f)
        val eyeSpread = (0.135f * (eyeSpacingRatio / 0.46f)).coerceIn(0.11f, 0.165f)
        val eyeRx = 0.056f
        val eyeRy = 0.022f

        // Subtle realistic asymmetry drift derived from symmetryScore
        val asym = ((100f - symmetryScore) / 100f * 0.018f).coerceIn(0f, 0.010f)

        val points = ArrayList<NormalizedLandmark>(TOTAL_LANDMARKS)
        fun addPt(x: Float, y: Float, label: String = "") {
            val idx = points.size
            val cx = x.coerceIn(0.04f, 0.96f)
            val cy = y.coerceIn(0.04f, 0.96f)
            points.add(NormalizedLandmark(idx, cx, cy, label))
        }

        // 0..35: Face Oval Contour (36 pts clockwise starting at Trichion)
        for (i in 0 until 36) {
            val theta = -PI / 2.0 + (2.0 * PI * i) / 36.0
            val sinT = sin(theta).toFloat()
            val cosT = cos(theta).toFloat()
            val widthMod = if (sinT > 0.25f) {
                // Smooth taper into jaw & chin
                (1f - 0.36f * sinT * sinT) * jawScale
            } else {
                // Forehead arch fullness
                1f - 0.07f * (-sinT).coerceAtLeast(0f)
            }
            val sideOffset = if (cosT > 0f) asym * 0.4f else 0f
            val x = 0.50f + cosT * halfFaceW * widthMod + sideOffset
            val y = (topY + bottomY) * 0.5f + sinT * (faceH * 0.5f)
            val label = when (i) {
                0 -> "TRICHION"
                9 -> "CHEEK_R"
                18 -> "MENTON"
                27 -> "CHEEK_L"
                else -> ""
            }
            addPt(x, y, label)
        }

        // 36..45: Left Eyebrow (10 pts)
        for (i in 0 until 10) {
            val t = i / 9f
            val x = 0.50f - eyeSpread - eyeRx * 1.15f + t * (eyeRx * 2.25f)
            val arch = sin(t * PI).toFloat() * 0.022f
            addPt(x, browY - arch, if (i == 4) "BROW_L_APEX" else "")
        }

        // 46..55: Right Eyebrow (10 pts)
        for (i in 0 until 10) {
            val t = i / 9f
            val x = 0.50f + eyeSpread - eyeRx * 1.10f + t * (eyeRx * 2.25f)
            val arch = sin(t * PI).toFloat() * 0.022f
            addPt(x, browY - arch + asym * 0.5f, if (i == 5) "BROW_R_APEX" else "")
        }

        // 56..71: Left Eye Contour (16 pts)
        val leftEyeCx = 0.50f - eyeSpread
        for (i in 0 until 16) {
            val theta = (2.0 * PI * i) / 16.0
            addPt(
                leftEyeCx + cos(theta).toFloat() * eyeRx,
                eyeY + sin(theta).toFloat() * eyeRy,
                when (i) { 0 -> "EYE_L_IN"; 8 -> "EYE_L_OUT"; else -> "" }
            )
        }

        // 72..87: Right Eye Contour (16 pts)
        val rightEyeCx = 0.50f + eyeSpread
        for (i in 0 until 16) {
            val theta = (2.0 * PI * i) / 16.0
            addPt(
                rightEyeCx + cos(theta).toFloat() * eyeRx,
                eyeY + sin(theta).toFloat() * eyeRy + asym * 0.35f,
                when (i) { 0 -> "EYE_R_OUT"; 8 -> "EYE_R_IN"; else -> "" }
            )
        }

        // 88..97: Nose Bridge (10 pts)
        for (i in 0 until 10) {
            val t = i / 9f
            val y = glabellaY + t * (noseTipY - glabellaY)
            addPt(0.50f, y, when (i) { 0 -> "GLABELLA"; 9 -> "NOSE_TIP"; else -> "" })
        }

        // 98..115: Nose Wings & Base Arc (18 pts)
        val nostrilHalfW = 0.056f + (eyeSpread - 0.135f) * 0.25f
        for (i in 0 until 18) {
            val t = i / 17f
            val x = 0.50f - nostrilHalfW + t * (nostrilHalfW * 2f)
            val curve = sin(t * PI).toFloat() * 0.014f
            addPt(x, subnasaleY - 0.01f + curve, if (i == 9) "SUBNASALE" else "")
        }

        // 116..135: Outer Lip Contour (20 pts)
        val mouthHalfW = 0.105f * (0.94f + 0.06f * jawScale)
        for (i in 0 until 20) {
            val theta = (2.0 * PI * i) / 20.0
            val cupidDip = if (sin(theta) < -0.5) 0.006f else 0f
            val y = mouthY + sin(theta).toFloat() * 0.032f + cupidDip
            addPt(
                0.50f + cos(theta).toFloat() * mouthHalfW,
                y,
                when (i) { 0 -> "MOUTH_R"; 10 -> "MOUTH_L"; else -> "" }
            )
        }

        // 136..155: Inner Lip Contour (20 pts)
        for (i in 0 until 20) {
            val theta = (2.0 * PI * i) / 20.0
            val y = mouthY + sin(theta).toFloat() * 0.012f
            addPt(0.50f + cos(theta).toFloat() * (mouthHalfW * 0.80f), y)
        }

        // 156..467: Anatomical Surface Tessellation Lattice (312 pts filling forehead, cheeks, temples, nose sides, chin)
        // Distribute evenly across 13 vertical rings x 24 radial/horizontal samples inside the oval envelope
        val rings = 13
        val cols = 24
        for (r in 0 until rings) {
            val v = (r + 0.5f) / rings // 0 = top forehead, 1 = bottom chin
            val y = topY + 0.025f + v * (faceH - 0.05f)
            val normY = (y - (topY + bottomY) * 0.5f) / (faceH * 0.5f)
            val maxRx = halfFaceW * kotlin.math.sqrt((1f - normY * normY).coerceAtLeast(0.06f)) *
                (if (normY > 0.25f) (1f - 0.34f * normY * normY) * jawScale else 0.96f)
            for (c in 0 until cols) {
                val uNorm = (c / (cols - 1f)) * 2f - 1f // -1..1
                // Slight radial compression near edges so mesh looks genuinely curved in 3D
                val curvedX = 0.50f + sin(uNorm * PI / 2.0).toFloat() * maxRx * 0.94f
                val curvedY = y + (uNorm * uNorm) * 0.012f * (if (v < 0.5f) 1f else -1f)
                val drift = if (uNorm > 0f) asym * 0.25f * uNorm else 0f
                addPt(curvedX + drift, curvedY)
            }
        }

        // Ensure exact count is 468 before adding the 10 iris points
        while (points.size < CANONICAL_FACE_POINTS) {
            addPt(0.50f, (topY + bottomY) * 0.5f)
        }
        if (points.size > CANONICAL_FACE_POINTS) {
            points.subList(CANONICAL_FACE_POINTS, points.size).clear()
        }

        // 468..472: Left Iris (center + 4 rim points)
        val irisR = 0.016f
        addPt(leftEyeCx, eyeY, "LEFT_IRIS_CENTER")
        addPt(leftEyeCx + irisR, eyeY)
        addPt(leftEyeCx, eyeY - irisR)
        addPt(leftEyeCx - irisR, eyeY)
        addPt(leftEyeCx, eyeY + irisR)

        // 473..477: Right Iris (center + 4 rim points)
        addPt(rightEyeCx, eyeY + asym * 0.35f, "RIGHT_IRIS_CENTER")
        addPt(rightEyeCx + irisR, eyeY + asym * 0.35f)
        addPt(rightEyeCx, eyeY - irisR + asym * 0.35f)
        addPt(rightEyeCx - irisR, eyeY + asym * 0.35f)
        addPt(rightEyeCx, eyeY + irisR + asym * 0.35f)

        return points
    }
}
