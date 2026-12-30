package com.nitinjugal.sutraveda.engine

import android.graphics.Bitmap
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

/**
 * Parallel Multi-Domain Orchestrator.
 * Executes Vedic Astrology, Anka Jyotish, Palmistry, and Face Reading engines
 * simultaneously using structured Kotlin Coroutines and builds the unified JSON bundle.
 */
object MultiDomainOrchestrator {

    data class ProfileBaselineBiometrics(
        val palmWidthRatio: Float,
        val palmFingerRatio: Float,
        val faceUpperRatio: Float,
        val faceMiddleRatio: Float,
        val faceLowerRatio: Float
    )

    /**
     * Deterministic per-profile baseline biometrics derived from each profile's unique
     * birth signature (so different profiles never share identical default Palm/Face
     * readings when no photo has been uploaded yet).
     */
    fun baselineBiometricsFor(profile: BirthProfile): ProfileBaselineBiometrics {
        val h1 = kotlin.math.abs(profile.signatureKey().hashCode().toLong())
        val h2 = kotlin.math.abs((profile.fullName.trim().lowercase() + "|" + profile.year + "|" + profile.month + "|" + profile.day + "|" + profile.hour + "|" + profile.minute).hashCode().toLong() * 31L + 17L)
        val h3 = kotlin.math.abs((profile.latitude * 1000).toLong() * 131L + (profile.longitude * 1000).toLong() * 17L + profile.day * 7L)

        val palmW = (0.68f + ((h1 % 260L) / 1000f)).coerceIn(0.68f, 0.94f)
        val palmF = (0.67f + ((h2 % 240L) / 1000f)).coerceIn(0.67f, 0.91f)

        val uRaw = 0.28f + ((h1 % 110L) / 1000f)
        val mRaw = 0.28f + ((h3 % 110L) / 1000f)
        val lRaw = (1.0f - uRaw - mRaw).coerceIn(0.24f, 0.44f)
        val sum = uRaw + mRaw + lRaw
        return ProfileBaselineBiometrics(
            palmWidthRatio = palmW,
            palmFingerRatio = palmF,
            faceUpperRatio = uRaw / sum,
            faceMiddleRatio = mRaw / sum,
            faceLowerRatio = lRaw / sum
        )
    }

    suspend fun runAllParallel(
        profile: BirthProfile,
        palmBitmap: Bitmap? = null,
        palmUri: String? = null,
        palmWidthRatio: Float? = null,
        palmFingerRatio: Float? = null,
        faceBitmap: Bitmap? = null,
        faceUri: String? = null,
        faceUpperRatio: Float? = null,
        faceMiddleRatio: Float? = null,
        faceLowerRatio: Float? = null
    ): PipelineRunSummary = coroutineScope {
        val t0 = System.nanoTime()
        val base = baselineBiometricsFor(profile)
        val pW = palmWidthRatio ?: base.palmWidthRatio
        val pF = palmFingerRatio ?: base.palmFingerRatio
        val fU = faceUpperRatio ?: base.faceUpperRatio
        val fM = faceMiddleRatio ?: base.faceMiddleRatio
        val fL = faceLowerRatio ?: base.faceLowerRatio

        val jyotishDeferred = async(Dispatchers.Default) {
            VedicAstrologyEngine.analyze(profile)
        }
        val numerologyDeferred = async(Dispatchers.Default) {
            NumerologyEngine.analyze(profile)
        }
        val palmDeferred = async(Dispatchers.Default) {
            PalmAndFaceVisionEngine.analyzePalm(palmBitmap, palmUri, pW, pF)
        }
        val faceDeferred = async(Dispatchers.Default) {
            PalmAndFaceVisionEngine.analyzeFace(faceBitmap, faceUri, fU, fM, fL)
        }

        val jyotish = jyotishDeferred.await()
        val numerology = numerologyDeferred.await()
        val palm = palmDeferred.await()
        val face = faceDeferred.await()

        val totalMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)

        val bundle = JSONObject().apply {
            put("app", "SutraVeda Offline Multi-Domain Orchestrator")
            put("mode", "100%_local_zero_cloud")
            put("parallel_latency_ms", totalMs)
            put("profile", JSONObject().apply {
                put("name", profile.fullName)
                put("birth_cli", profile.openJyotishCliString())
                put("city", profile.cityName)
            })
            put("jyotish", JSONObject(jyotish.jsonPayload))
            put("numerology", JSONObject(numerology.jsonPayload))
            put("palmistry", JSONObject(palm.jsonPayload))
            put("face_reading", JSONObject(face.jsonPayload))
        }.toString(2)

        val preliminary = PipelineRunSummary(
            jyotish = jyotish,
            numerology = numerology,
            palmistry = palm,
            faceReading = face,
            totalParallelMs = totalMs,
            combinedJson = bundle
        )
        val routed = LocalRagEngine.buildDeterministicQueries(preliminary).map { (d, q) ->
            com.nitinjugal.sutraveda.model.RoutedQueryItem(domain = d, query = q, matchCount = 3)
        }
        preliminary.copy(routedQueries = routed)
    }
}
