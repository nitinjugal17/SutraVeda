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

    suspend fun runAllParallel(
        profile: BirthProfile,
        palmBitmap: Bitmap? = null,
        palmUri: String? = null,
        palmWidthRatio: Float = 0.80f,
        palmFingerRatio: Float = 0.78f,
        faceBitmap: Bitmap? = null,
        faceUri: String? = null,
        faceUpperRatio: Float = 0.33f,
        faceMiddleRatio: Float = 0.34f,
        faceLowerRatio: Float = 0.33f
    ): PipelineRunSummary = coroutineScope {
        val t0 = System.nanoTime()

        val jyotishDeferred = async(Dispatchers.Default) {
            VedicAstrologyEngine.analyze(profile)
        }
        val numerologyDeferred = async(Dispatchers.Default) {
            NumerologyEngine.analyze(profile)
        }
        val palmDeferred = async(Dispatchers.Default) {
            PalmAndFaceVisionEngine.analyzePalm(palmBitmap, palmUri, palmWidthRatio, palmFingerRatio)
        }
        val faceDeferred = async(Dispatchers.Default) {
            PalmAndFaceVisionEngine.analyzeFace(faceBitmap, faceUri, faceUpperRatio, faceMiddleRatio, faceLowerRatio)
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
