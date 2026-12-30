package com.nitinjugal.sutraveda.model

enum class DomainType(val id: String, val label: String, val shortLabel: String, val kbFolder: String) {
    JYOTISH("jyotish", "Vedic Astrology", "Jyotish", "/kb/jyotish/"),
    NUMEROLOGY("numerology", "Anka Jyotish", "Anka", "/kb/numerology/"),
    PALMISTRY("palmistry", "Hasta Samudrika", "Palm", "/kb/samudrika_palm/"),
    FACE_READING("face_reading", "Mukh Samudrika", "Face", "/kb/samudrika_face/")
}

data class CityOption(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneOffsetHours: Double
)

val DEFAULT_WORLD_CITIES = listOf(
    CityOption("New Delhi", "India", 28.6139, 77.2090, 5.5),
    CityOption("Mumbai", "India", 19.0760, 72.8777, 5.5),
    CityOption("Bengaluru", "India", 12.9716, 77.5946, 5.5),
    CityOption("Varanasi", "India", 25.3176, 82.9739, 5.5),
    CityOption("Jaipur", "India", 26.9124, 75.7873, 5.5),
    CityOption("Kolkata", "India", 22.5726, 88.3639, 5.5),
    CityOption("Chennai", "India", 13.0827, 80.2707, 5.5),
    CityOption("London", "UK", 51.5074, -0.1278, 0.0),
    CityOption("New York", "USA", 40.7128, -74.0060, -5.0),
    CityOption("San Francisco", "USA", 37.7749, -122.4194, -8.0),
    CityOption("Toronto", "Canada", 43.6532, -79.3832, -5.0),
    CityOption("Dubai", "UAE", 25.2048, 55.2708, 4.0),
    CityOption("Singapore", "Singapore", 1.3521, 103.8198, 8.0),
    CityOption("Sydney", "Australia", -33.8688, 151.2093, 10.0),
    CityOption("Tokyo", "Japan", 35.6762, 139.6503, 9.0)
)

data class BirthProfile(
    val id: Long = 1L,
    val fullName: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val timezoneOffsetHours: Double,
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val relationship: String = "Self",
    val relationshipCategory: String = "Self",
    val notes: String = "",
    val isPrimary: Boolean = true
) {
    fun formattedDate(): String = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
    fun formattedTime(): String = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
    fun formattedTz(): String {
        val sign = if (timezoneOffsetHours >= 0) "+" else "-"
        val totalMinutes = kotlin.math.round(kotlin.math.abs(timezoneOffsetHours) * 60.0).toInt()
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format(java.util.Locale.US, "%s%02d:%02d", sign, h, m)
    }
    fun openJyotishCliString(): String =
        "${formattedDate()} ${formattedTime()} ${formattedTz()} ${String.format(java.util.Locale.US, "%.4f", latitude)} ${String.format(java.util.Locale.US, "%.4f", longitude)}"
    fun signatureKey(): String =
        "${fullName.trim().lowercase(java.util.Locale.US)}|${formattedDate()}|${formattedTime()}|${String.format(java.util.Locale.US, "%.2f", timezoneOffsetHours)}|${String.format(java.util.Locale.US, "%.4f", latitude)}|${String.format(java.util.Locale.US, "%.4f", longitude)}"
}

data class PlanetPlacement(
    val name: String,
    val sanskritName: String,
    val symbol: String,
    val longitude: Double,
    val signIndex: Int,
    val signName: String,
    val degreeInSign: Double,
    val house: Int,
    val navamsaSignIndex: Int,
    val navamsaSignName: String,
    val nakshatra: String,
    val nakshatraLord: String,
    val pada: Int,
    val isRetrograde: Boolean,
    val shadbalaRupas: Double,
    val strengthLabel: String,
    val dignity: String
)

enum class LifeEventCategory(val label: String, val shortLabel: String) {
    CAREER("Career & Status", "Career"),
    WEALTH("Wealth & Assets", "Wealth"),
    RELATIONSHIPS("Love & Partnerships", "Love"),
    HEALTH("Health & Vitality", "Health"),
    SPIRITUAL("Growth & Wisdom", "Spiritual")
}

data class LifeEventForecast(
    val category: LifeEventCategory,
    val title: String,
    val guidance: String,
    val favorability: String // "Favorable", "Steady", "Transformative"
)

data class PratyantardashaPeriod(
    val lord: String,
    val startDateStr: String,
    val endDateStr: String,
    val isCurrent: Boolean
)

data class AntardashaPeriod(
    val lord: String,
    val mahaLord: String,
    val startYear: Double,
    val endYear: Double,
    val startDateStr: String,
    val endDateStr: String,
    val durationMonths: Double,
    val isCurrent: Boolean,
    val prediction: String,
    val pratyantardashas: List<PratyantardashaPeriod> = emptyList(),
    val lifeEvents: List<LifeEventForecast> = emptyList()
)

data class YoginiAntardashaPeriod(
    val yoginiName: String,
    val planetRuler: String,
    val mahaYogini: String,
    val startYear: Double,
    val endYear: Double,
    val startDateStr: String,
    val endDateStr: String,
    val durationMonths: Double,
    val isCurrent: Boolean,
    val prediction: String,
    val lifeEvents: List<LifeEventForecast> = emptyList()
)

data class YoginiDashaPeriod(
    val yoginiName: String,
    val planetRuler: String,
    val cycleNumber: Int,
    val startYear: Double,
    val endYear: Double,
    val startDateStr: String,
    val endDateStr: String,
    val durationYears: Double,
    val isCurrent: Boolean,
    val activeAntardasha: String? = null,
    val quality: String, // "Auspicious", "Balanced", "Intense"
    val prediction: String,
    val antardashas: List<YoginiAntardashaPeriod> = emptyList()
)

data class DashaPrediction(
    val mahaLord: String,
    val antarLord: String,
    val summary: String
)

data class DashaPeriod(
    val lord: String,
    val startYear: Double,
    val endYear: Double,
    val durationYears: Double,
    val isCurrent: Boolean,
    val currentAntardasha: String? = null,
    val startDateStr: String = "",
    val endDateStr: String = "",
    val prediction: String = "",
    val antardashas: List<AntardashaPeriod> = emptyList()
)

data class VargaPlacement(
    val planet: String,
    val symbol: String,
    val signIndex: Int,
    val signName: String,
    val house: Int,
    val isRetrograde: Boolean = false
)

data class DivisionalChartDetail(
    val code: String,
    val divisor: Int,
    val title: String,
    val lagnaSignIndex: Int,
    val lagnaSignName: String,
    val placements: List<VargaPlacement>,
    val prediction: String
)

data class PredictionSection(
    val title: String,
    val badge: String,
    val body: String
)

data class KpSubLordPlacement(
    val body: String,
    val signName: String,
    val signLord: String,
    val starLord: String,
    val subLord: String,
    val degreeInSign: Double
)

data class MultiDashaEntry(
    val systemName: String,
    val activePeriod: String,
    val subPeriod: String,
    val cycleYears: Int,
    val note: String
)

data class ChoghadiyaSlot(
    val name: String,
    val timeWindow: String,
    val planet: String,
    val quality: String // Amrit, Shubh, Labh, Chal, Rog, Kaal, Udveg
)

data class TajakaAnnualInfo(
    val annualYear: Int,
    val munthaSign: String,
    val yearLord: String,
    val punyaSahamSign: String,
    val summary: String
)

data class DivisionalPlacementRow(
    val planet: String,
    val vargas: Map<String, String> // D1, D2, D3, D4, D7, D9, D10, D12, D16, D20, D24, D30, D60
)

data class YogaMatch(
    val name: String,
    val category: String,
    val description: String,
    val strength: String
)

data class PanchangInfo(
    val tithi: String,
    val vara: String,
    val nakshatra: String,
    val yoga: String,
    val karana: String,
    val ayanamsaDeg: Double
)

data class TransitCheck(
    val planet: String,
    val transitSign: String,
    val houseFromMoon: Int,
    val summary: String,
    val isSadeSatiActive: Boolean = false
)

data class BhinnashtakavargaRow(
    val planet: String,
    val sanskritName: String,
    val symbol: String,
    val houseBindus: List<Int>,
    val signBindus: List<Int>,
    val total: Int,
    val expectedClassicalTotal: Int,
    val trikonaReducedHouseBindus: List<Int>,
    val contributorGrid: List<List<Int>> // 8 contributors (7 planets + Lagna) x 12 houses (0 or 1)
)

data class AshtakavargaReport(
    val bavRows: List<BhinnashtakavargaRow>,
    val savHouseBindus: List<Int>,
    val savSignBindus: List<Int>,
    val savTrikonaReduced: List<Int>,
    val grandTotal: Int,
    val strongestHouse: Int,
    val weakestHouse: Int,
    val contributorLabels: List<String>
)

data class JyotishReport(
    val lagnaSignIndex: Int,
    val lagnaSignName: String,
    val lagnaDegree: Double,
    val lagnaNakshatra: String,
    val lagnaPada: Int,
    val moonSign: String,
    val sunSign: String,
    val janmaNakshatra: String,
    val janmaPada: Int,
    val ayanamsaDeg: Double,
    val planets: List<PlanetPlacement>,
    val dashas: List<DashaPeriod>,
    val currentMahadasha: String,
    val currentAntardasha: String,
    val currentPratyantardasha: String = "",
    val yoginiDashas: List<YoginiDashaPeriod> = emptyList(),
    val currentYoginiMahadasha: String = "",
    val currentYoginiAntardasha: String = "",
    val birthDecimalYear: Double = 0.0,
    val currentDecimalYear: Double = 0.0,
    val kpSubLords: List<KpSubLordPlacement> = emptyList(),
    val multiDashas: List<MultiDashaEntry> = emptyList(),
    val choghadiya: List<ChoghadiyaSlot> = emptyList(),
    val tajaka: TajakaAnnualInfo? = null,
    val divisionalMatrix: List<DivisionalPlacementRow> = emptyList(),
    val allDivisionalCharts: List<DivisionalChartDetail> = emptyList(),
    val predictions: List<PredictionSection> = emptyList(),
    val openJyotishSectionCount: Int = 31,
    val yogas: List<YogaMatch>,
    val ashtakavargaHouseBindus: List<Int>,
    val ashtakavargaReport: AshtakavargaReport? = null,
    val transits: List<TransitCheck>,
    val panchang: PanchangInfo,
    val extractedTags: List<String>,
    val jsonPayload: String,
    val executionMs: Long
)

data class LoShuPlane(
    val name: String,
    val numbers: List<Int>,
    val status: String,
    val meaning: String
)

data class NumerologyReport(
    val moolank: Int,
    val moolankRuler: String,
    val moolankTrait: String,
    val bhagyank: Int,
    val bhagyankRuler: String,
    val bhagyankTrait: String,
    val personalYear: Int,
    val chaldeanTotal: Int,
    val chaldeanSingle: Int,
    val chaldeanCompoundMeaning: String,
    val pythagoreanExpression: Int,
    val pythagoreanSoulUrge: Int,
    val pythagoreanPersonality: Int,
    val loShuCounts: Map<Int, Int>,
    val completedPlanes: List<LoShuPlane>,
    val missingNumbers: List<Int>,
    val remedies: List<String>,
    val extractedTags: List<String>,
    val jsonPayload: String,
    val executionMs: Long
)

data class MountScore(
    val name: String,
    val planet: String,
    val score: Float,
    val quality: String
)

data class PalmLineInfo(
    val name: String,
    val lengthScore: Float,
    val depthScore: Float,
    val hasBreak: Boolean,
    val curvature: String,
    val interpretation: String
)

data class NormalizedLandmark(
    val index: Int,
    val x: Float,
    val y: Float,
    val label: String = ""
)

data class PalmReport(
    val hasImage: Boolean,
    val sourceUri: String?,
    val handElement: String,
    val palmWidthRatio: Float,
    val fingerLengthRatio: Float,
    val mounts: List<MountScore>,
    val lines: List<PalmLineInfo>,
    val dominantMount: String,
    val ridgeDensity: Float,
    val skeletonPixelCount: Int = 0,
    val handLandmarks21: List<NormalizedLandmark> = emptyList(),
    val extractedTags: List<String>,
    val jsonPayload: String,
    val executionMs: Long
)

data class FacialMark(
    val label: String,
    val region: String,
    val normalizedX: Float,
    val normalizedY: Float,
    val note: String
)

data class SymmetryRegionScore(
    val region: String,
    val zone: String, // "Upper", "Middle", "Lower"
    val scorePct: Float,
    val note: String
)

data class FaceReport(
    val hasImage: Boolean,
    val sourceUri: String?,
    val upperThirdRatio: Float,
    val middleThirdRatio: Float,
    val lowerThirdRatio: Float,
    val dominantThird: String,
    val symmetryScore: Float,
    val eyeSpacingRatio: Float,
    val noseLengthRatio: Float,
    val jawWidthRatio: Float,
    val faceArchetype: String,
    val marks: List<FacialMark>,
    val meshLandmarkCount: Int = 478,
    val keyMeshPoints: List<NormalizedLandmark> = emptyList(),
    val landmarks478: List<NormalizedLandmark> = emptyList(),
    val symmetryBreakdown: List<SymmetryRegionScore> = emptyList(),
    val facialIndexRatio: Float = 1.32f,
    val goldenRatioHarmony: Float = 84.5f,
    val samudrikaInsights: List<String> = emptyList(),
    val extractedTags: List<String>,
    val jsonPayload: String,
    val executionMs: Long
)

data class RagCitation(
    val id: Long,
    val domain: String,
    val sourceTitle: String,
    val tags: String,
    val snippet: String,
    val score: Float,
    val folderPath: String = "/kb/",
    val ayanamsha: String = "Lahiri / Chitrapaksha",
    val chartSystem: String = "Sidereal Whole-Sign",
    val sourceDataset: String = "BPHS / SutraVeda"
)

data class RoutedQueryItem(
    val domain: String,
    val query: String,
    val matchCount: Int
)

data class McpToolCallRecord(
    val toolName: String,
    val source: String, // "local_mcp", "remote_mcp", "ollama_local"
    val requestJson: String,
    val responseJson: String,
    val latencyMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class OpenSourceLlmPreset(
    val id: String,
    val label: String,
    val provider: String, // "ollama" or "openai_compat"
    val modelName: String,
    val defaultUrl: String,
    val note: String
)

val OPEN_SOURCE_LLM_PRESETS = listOf(
    OpenSourceLlmPreset("qwen25", "Qwen 2.5 7B", "ollama", "qwen2.5:7b-instruct", "http://192.168.1.10:11434", "Best balanced reasoning & multilingual"),
    OpenSourceLlmPreset("aya_indic", "Aya Expanse 8B", "ollama", "aya-expanse:8b", "http://192.168.1.10:11434", "Strong Hindi, Bengali, Odia, Tamil & Kannada"),
    OpenSourceLlmPreset("gemma2", "Gemma 2 9B", "ollama", "gemma2:9b-instruct", "http://192.168.1.10:11434", "Warm storytelling & natural prose"),
    OpenSourceLlmPreset("llama31", "Llama 3.1 8B", "ollama", "llama3.1:8b-instruct", "http://192.168.1.10:11434", "Fast robust instruction following"),
    OpenSourceLlmPreset("deepseek_r1", "DeepSeek-R1 8B", "ollama", "deepseek-r1:8b", "http://192.168.1.10:11434", "Step-by-step analytical reasoning"),
    OpenSourceLlmPreset("llamacpp", "llama.cpp / LM Studio", "openai_compat", "local-model", "http://192.168.1.10:1234", "OpenAI-compatible /v1/chat/completions")
)

data class LocalBridgeConfig(
    val bridgeEnabled: Boolean = false,
    val llmProvider: String = "ollama", // "ollama" or "openai_compat"
    val ollamaBaseUrl: String = "http://192.168.1.10:11434",
    val ollamaChatModel: String = "qwen2.5:7b-instruct",
    val ollamaEmbedModel: String = "nomic-embed-text",
    val temperature: Float = 0.55f,
    val chromaBaseUrl: String = "http://192.168.1.10:8000",
    val mcpServerUrl: String = "http://192.168.1.10:8765/mcp"
)

data class PipelineRunSummary(
    val jyotish: JyotishReport,
    val numerology: NumerologyReport,
    val palmistry: PalmReport,
    val faceReading: FaceReport,
    val totalParallelMs: Long,
    val combinedJson: String,
    val routedQueries: List<RoutedQueryItem> = emptyList()
)
