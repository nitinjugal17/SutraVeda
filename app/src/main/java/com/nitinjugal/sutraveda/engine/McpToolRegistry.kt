package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.McpToolCallRecord
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import org.json.JSONArray
import org.json.JSONObject

data class McpToolDescriptor(
    val name: String,
    val description: String,
    val domain: String
)

/**
 * In-app Model Context Protocol (MCP) JSON-RPC 2.0 dispatcher mirroring LibreJyotish
 * agentic tool calling so queries dynamically inspect live chart math without recomputing.
 */
object McpToolRegistry {

    val availableTools: List<McpToolDescriptor> = listOf(
        McpToolDescriptor("libre_jyotish.check_gochar_transits", "Saturn/Jupiter/Rahu/Mars transit houses over natal Moon + Sade Sati", "jyotish"),
        McpToolDescriptor("libre_jyotish.get_active_dasha", "Active Vimshottari, Yogini, Jaimini Chara & Ashtottari cycles", "jyotish"),
        McpToolDescriptor("libre_jyotish.check_birth_time_sensitivity", "Minute-shift sensitivity margins for D1, D9, D10, D60 & Moon Pada", "jyotish"),
        McpToolDescriptor("vedastro.get_facts_and_conventions", "Lahiri sidereal conventions, verified JSON facts vs interpretive framing", "jyotish"),
        McpToolDescriptor("nadi_jyotish.get_full_nadi_report", "Deva Keralam D150 Nadi Amsha, BNN 1-5-9 trines, Nakshatra Nadi events & 16 Kandams", "jyotish"),
        McpToolDescriptor("openjyotish.get_kp_sublords", "KP Sign, Star & Sub Lords for Lagna and all 9 Grahas", "jyotish"),
        McpToolDescriptor("openjyotish.get_choghadiya_today", "Today's 8 daytime Choghadiya auspicious windows", "jyotish"),
        McpToolDescriptor("openjyotish.get_tajaka_annual", "Annual solar return Muntha, Varsha Pati & Punya Saham", "jyotish"),
        McpToolDescriptor("ank_jyotish.get_loshu_remedies", "Lo Shu missing numbers, planes & Chaldean compound", "numerology"),
        McpToolDescriptor("samudrika.get_palm_and_face", "21-pt palm element/mounts + 478-pt face thirds & symmetry", "samudrika")
    )

    fun invokeLocal(
        toolName: String,
        summary: PipelineRunSummary?,
        arguments: Map<String, String> = emptyMap(),
        profile: BirthProfile? = null
    ): McpToolCallRecord {
        val startNs = System.nanoTime()
        val reqObj = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", System.currentTimeMillis() % 100000)
            put("method", "tools/call")
            put("params", JSONObject().apply {
                put("name", toolName)
                put("arguments", JSONObject(arguments))
            })
        }

        val payloadObj = if (summary == null) {
            JSONObject().put("error", "No active birth profile loaded.")
        } else {
            when (toolName) {
                "libre_jyotish.check_gochar_transits" -> JSONObject().apply {
                    put("natal_moon", summary.jyotish.moonSign)
                    put("transits", JSONArray().apply {
                        summary.jyotish.transits.forEach { t ->
                            put(JSONObject().apply {
                                put("planet", t.planet)
                                put("sign", t.transitSign)
                                put("house_from_moon", t.houseFromMoon)
                                put("sade_sati", t.isSadeSatiActive)
                                put("note", t.summary)
                            })
                        }
                    })
                }
                "libre_jyotish.get_active_dasha" -> JSONObject().apply {
                    put("systems", JSONArray().apply {
                        summary.jyotish.multiDashas.forEach { d ->
                            put(JSONObject().apply {
                                put("system", d.systemName)
                                put("active", d.activePeriod)
                                put("sub", d.subPeriod)
                                put("cycle_years", d.cycleYears)
                            })
                        }
                    })
                }
                "libre_jyotish.check_birth_time_sensitivity" -> {
                    val p = profile ?: BirthProfile(1L, "Active Chart", 1994, 8, 15, 6, 45, 5.5, 28.6139, 77.2090, "New Delhi")
                    BirthTimeSensitivityEngine.analyze(p, summary.jyotish).toJson()
                }
                "vedastro.get_facts_and_conventions" -> {
                    BirthTimeSensitivityEngine.buildConventionsAndFactsJson(profile, summary.jyotish)
                }
                "nadi_jyotish.get_full_nadi_report" -> {
                    NadiAstrologyEngine.analyze(profile, summary.jyotish).toJson()
                }
                "openjyotish.get_kp_sublords" -> JSONObject().apply {
                    put("lagna", summary.jyotish.lagnaSignName)
                    put("kp_table", JSONArray().apply {
                        summary.jyotish.kpSubLords.forEach { kp ->
                            put(JSONObject().apply {
                                put("body", kp.body)
                                put("sign_lord", kp.signLord)
                                put("star_lord", kp.starLord)
                                put("sub_lord", kp.subLord)
                            })
                        }
                    })
                }
                "openjyotish.get_choghadiya_today" -> JSONObject().apply {
                    put("slots", JSONArray().apply {
                        summary.jyotish.choghadiya.forEach { c ->
                            put(JSONObject().apply {
                                put("name", c.name)
                                put("window", c.timeWindow)
                                put("planet", c.planet)
                                put("quality", c.quality)
                            })
                        }
                    })
                }
                "openjyotish.get_tajaka_annual" -> JSONObject().apply {
                    val t = summary.jyotish.tajaka
                    put("year", t?.annualYear ?: 0)
                    put("muntha", t?.munthaSign.orEmpty())
                    put("varsha_pati", t?.yearLord.orEmpty())
                    put("punya_saham", t?.punyaSahamSign.orEmpty())
                    put("summary", t?.summary.orEmpty())
                }
                "ank_jyotish.get_loshu_remedies" -> JSONObject().apply {
                    put("moolank", summary.numerology.moolank)
                    put("bhagyank", summary.numerology.bhagyank)
                    put("chaldean_total", summary.numerology.chaldeanTotal)
                    put("missing_digits", JSONArray(summary.numerology.missingNumbers))
                    put("remedies", JSONArray(summary.numerology.remedies))
                }
                else -> JSONObject().apply {
                    put("palm_element", summary.palmistry.handElement)
                    put("dominant_mount", summary.palmistry.dominantMount)
                    put("skeleton_pixels", summary.palmistry.skeletonPixelCount)
                    put("hand_landmarks", summary.palmistry.handLandmarks21.size)
                    put("face_archetype", summary.faceReading.faceArchetype)
                    put("face_symmetry_pct", summary.faceReading.symmetryScore)
                    put("face_mesh_landmarks", summary.faceReading.meshLandmarkCount)
                }
            }
        }

        val respObj = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", reqObj.get("id"))
            put("result", JSONObject().apply {
                put("content", JSONArray().put(JSONObject().apply {
                    put("type", "application/json")
                    put("data", payloadObj)
                }))
            })
        }

        val elapsed = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return McpToolCallRecord(
            toolName = toolName,
            source = "local_mcp",
            requestJson = reqObj.toString(2),
            responseJson = respObj.toString(2),
            latencyMs = elapsed
        )
    }
}
