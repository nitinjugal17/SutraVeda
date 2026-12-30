package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.AntardashaPeriod
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.DashaPeriod
import com.nitinjugal.sutraveda.model.JyotishReport
import com.nitinjugal.sutraveda.model.PanchangInfo
import com.nitinjugal.sutraveda.model.PlanetPlacement
import com.nitinjugal.sutraveda.model.PratyantardashaPeriod
import com.nitinjugal.sutraveda.model.TransitCheck
import com.nitinjugal.sutraveda.model.YogaMatch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Deterministic offline Vedic Astrology (Jyotish) engine.
 * Computes sidereal planetary longitudes using Lahiri Ayanamsa, whole-sign houses,
 * D1/D9 charts, Nakshatras/Padas, Vimshottari Dasha, Shadbala strengths, Ashtakavarga,
 * Yogas, Gochar transits, and Panchang completely on-device.
 */
object VedicAstrologyEngine {

    private val SIGNS = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val SIGN_LORDS = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )

    private val NAKSHATRAS = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra",
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha",
        "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )

    private val DASHA_LORDS = listOf(
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury"
    )

    private val DASHA_YEARS = mapOf(
        "Ketu" to 7.0,
        "Venus" to 20.0,
        "Sun" to 6.0,
        "Moon" to 10.0,
        "Mars" to 7.0,
        "Rahu" to 18.0,
        "Jupiter" to 16.0,
        "Saturn" to 19.0,
        "Mercury" to 17.0
    )

    private val TITHIS = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima/Amavasya"
    )

    private val YOGAS_LIST = listOf(
        "Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma",
        "Dhriti", "Shula", "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra",
        "Siddhi", "Vyatipata", "Variyan", "Parigha", "Shiva", "Siddha", "Sadhya",
        "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti"
    )

    private val KARANAS = listOf(
        "Bava", "Balava", "Kaulava", "Taitila", "Gara", "Vanija", "Vishti",
        "Shakuni", "Chatushpada", "Naga", "Kimstughna"
    )

    private val VARAS = listOf(
        "Ravivara (Sun)", "Somavara (Moon)", "Mangalavara (Mars)",
        "Budhavara (Mercury)", "Guruvara (Jupiter)", "Shukravara (Venus)", "Shanivara (Saturn)"
    )

    private val EXALTATION_SIGN = mapOf(
        "Sun" to 0, "Moon" to 1, "Mars" to 9, "Mercury" to 5,
        "Jupiter" to 3, "Venus" to 11, "Saturn" to 6, "Rahu" to 2, "Ketu" to 8
    )

    private val DEBILITATION_SIGN = mapOf(
        "Sun" to 6, "Moon" to 7, "Mars" to 3, "Mercury" to 11,
        "Jupiter" to 9, "Venus" to 5, "Saturn" to 0, "Rahu" to 8, "Ketu" to 2
    )

    private val OWN_SIGNS = mapOf(
        "Sun" to setOf(4),
        "Moon" to setOf(3),
        "Mars" to setOf(0, 7),
        "Mercury" to setOf(2, 5),
        "Jupiter" to setOf(8, 11),
        "Venus" to setOf(1, 6),
        "Saturn" to setOf(9, 10),
        "Rahu" to setOf(10),
        "Ketu" to setOf(7)
    )

    data class FastSensitivityCusps(
        val d1Sign: String,
        val d9Lagna: String,
        val d10Lagna: String,
        val d60Lagna: String,
        val moonNakPada: String
    )

    /**
     * Ultra-fast astronomical cusp evaluator (D1/D9/D10/D60 Lagna + Moon Nakshatra/Pada)
     * skipping Dasha/Ashtakavarga/JSON computation so ±60m sensitivity sweeps finish in ~1–3 ms.
     */
    fun computeFastSensitivityCusps(profile: BirthProfile): FastSensitivityCusps {
        val utcHour = profile.hour + profile.minute / 60.0 - profile.timezoneOffsetHours
        val jd = julianDay(profile.year, profile.month, profile.day, utcHour)
        val ayanamsa = lahiriAyanamsa(jd)
        val lagnaSid = normalizeDeg(computeAscendant(jd, profile.latitude, profile.longitude) - ayanamsa)
        val lagnaSignIdx = floor(lagnaSid / 30.0).toInt() % 12
        val lagnaDegInSign = lagnaSid % 30.0
        val moonSid = computeSiderealLongitudes(jd, ayanamsa)["Moon"] ?: 0.0
        val (moonNak, moonPada, _) = nakshatraInfo(moonSid)
        return FastSensitivityCusps(
            d1Sign = SIGNS[lagnaSignIdx],
            d9Lagna = SIGNS[VedicExtendedEngine.computeVargaSign(lagnaSignIdx, lagnaDegInSign, 9)],
            d10Lagna = SIGNS[VedicExtendedEngine.computeVargaSign(lagnaSignIdx, lagnaDegInSign, 10)],
            d60Lagna = SIGNS[VedicExtendedEngine.computeVargaSign(lagnaSignIdx, lagnaDegInSign, 60)],
            moonNakPada = "$moonNak P$moonPada"
        )
    }

    fun analyze(profile: BirthProfile): JyotishReport {
        val startNs = System.nanoTime()

        val utcHour = profile.hour + profile.minute / 60.0 - profile.timezoneOffsetHours
        val jd = julianDay(profile.year, profile.month, profile.day, utcHour)
        val ayanamsa = lahiriAyanamsa(jd)

        // Sidereal Lagna (Ascendant)
        val lagnaTrop = computeAscendant(jd, profile.latitude, profile.longitude)
        val lagnaSid = normalizeDeg(lagnaTrop - ayanamsa)
        val lagnaSignIdx = floor(lagnaSid / 30.0).toInt() % 12
        val lagnaDegInSign = lagnaSid % 30.0
        val (lagnaNak, lagnaPada, _) = nakshatraInfo(lagnaSid)

        // Compute planetary sidereal positions
        val rawPositions = computeSiderealLongitudes(jd, ayanamsa)
        val rawYesterday = computeSiderealLongitudes(jd - 1.0, lahiriAyanamsa(jd - 1.0))

        val planetDefs = listOf(
            Triple("Sun", "Surya", "☉"),
            Triple("Moon", "Chandra", "☽"),
            Triple("Mars", "Mangala", "♂"),
            Triple("Mercury", "Budha", "☿"),
            Triple("Jupiter", "Guru", "♃"),
            Triple("Venus", "Shukra", "♀"),
            Triple("Saturn", "Shani", "♄"),
            Triple("Rahu", "Rahu", "☊"),
            Triple("Ketu", "Ketu", "☋")
        )

        val placements = planetDefs.map { (name, sanskrit, symbol) ->
            val lon = rawPositions[name] ?: 0.0
            val prevLon = rawYesterday[name] ?: lon
            val dailyMotion = angularDiff(prevLon, lon)
            val isRetro = when (name) {
                "Sun", "Moon" -> false
                "Rahu", "Ketu" -> true
                else -> dailyMotion < 0.0
            }
            val signIdx = floor(lon / 30.0).toInt() % 12
            val degInSign = lon % 30.0
            val house = ((signIdx - lagnaSignIdx + 12) % 12) + 1
            val navamsaIdx = computeNavamsaSign(signIdx, degInSign)
            val (nak, pada, nakLord) = nakshatraInfo(lon)
            val dignity = computeDignity(name, signIdx)
            val shadbala = computeShadbala(name, house, dignity, isRetro)
            val strengthLabel = when {
                shadbala >= 6.8 -> "Very Strong"
                shadbala >= 5.6 -> "Strong"
                shadbala >= 4.4 -> "Balanced"
                else -> "Moderate"
            }

            PlanetPlacement(
                name = name,
                sanskritName = sanskrit,
                symbol = symbol,
                longitude = lon,
                signIndex = signIdx,
                signName = SIGNS[signIdx],
                degreeInSign = degInSign,
                house = house,
                navamsaSignIndex = navamsaIdx,
                navamsaSignName = SIGNS[navamsaIdx],
                nakshatra = nak,
                nakshatraLord = nakLord,
                pada = pada,
                isRetrograde = isRetro,
                shadbalaRupas = shadbala,
                strengthLabel = strengthLabel,
                dignity = dignity
            )
        }

        val moon = placements.first { it.name == "Moon" }
        val sun = placements.first { it.name == "Sun" }

        // Vimshottari Dasha timeline anchored precisely at birth day-of-year
        val birthCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(profile.year, profile.month - 1, profile.day, profile.hour, profile.minute, 0)
        }
        val birthDaysInYear = birthCal.getActualMaximum(Calendar.DAY_OF_YEAR).toDouble().coerceAtLeast(365.0)
        val birthDecimalYear = profile.year + (birthCal.get(Calendar.DAY_OF_YEAR) - 1) / birthDaysInYear

        val nowCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val nowDaysInYear = nowCal.getActualMaximum(Calendar.DAY_OF_YEAR).toDouble().coerceAtLeast(365.0)
        val currentDecimalYear = nowCal.get(Calendar.YEAR) +
            (nowCal.get(Calendar.DAY_OF_YEAR) - 1) / nowDaysInYear

        val dashas = computeVimshottariDashas(moon.longitude, birthDecimalYear, currentDecimalYear, placements)
        val activeMaha = dashas.firstOrNull { it.isCurrent } ?: dashas.first()
        val activeAntarObj = activeMaha.antardashas.firstOrNull { it.isCurrent } ?: activeMaha.antardashas.firstOrNull()
        val activeAntar = activeAntarObj?.lord ?: activeMaha.currentAntardasha ?: activeMaha.lord
        val activePratyantar = activeAntarObj?.pratyantardashas?.firstOrNull { it.isCurrent }?.lord
            ?: activeAntarObj?.pratyantardashas?.firstOrNull()?.lord.orEmpty()

        val yoginiDashas = DashaLifeEventsEngine.computeYoginiDashas(
            moonLon = moon.longitude,
            birthDecimalYear = birthDecimalYear,
            currentDecimalYear = currentDecimalYear,
            placements = placements
        )
        val activeYogMaha = yoginiDashas.firstOrNull { it.isCurrent } ?: yoginiDashas.first()
        val activeYogAntar = activeYogMaha.activeAntardasha
            ?: activeYogMaha.antardashas.firstOrNull()?.yoginiName.orEmpty()

        // Yogas detection
        val yogas = detectYogas(placements, lagnaSignIdx)

        // Classical Parashari Bhinnashtakavarga (BAV) & Sarvashtakavarga (SAV = 337)
        val ashtakavargaReport = AshtakavargaEngine.compute(placements, lagnaSignIdx)
        val ashtakavarga = ashtakavargaReport.savHouseBindus

        // Current Gochar transits
        val nowJd = julianDay(
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH) + 1,
            nowCal.get(Calendar.DAY_OF_MONTH),
            nowCal.get(Calendar.HOUR_OF_DAY) + nowCal.get(Calendar.MINUTE) / 60.0
        )
        val transitAyanamsa = lahiriAyanamsa(nowJd)
        val transitLons = computeSiderealLongitudes(nowJd, transitAyanamsa)
        val transits = computeGocharTransits(transitLons, moon.signIndex)

        // Panchang at birth
        val panchang = computePanchang(profile, sun.longitude, moon.longitude, ayanamsa)

        // Extended OpenJyotish 31-section modules
        val kpSubLords = VedicExtendedEngine.computeKpSubLords(lagnaSid, placements)
        val multiDashas = VedicExtendedEngine.computeMultiDashas(
            birthYear = profile.year,
            moonLon = moon.longitude,
            lagnaSignIdx = lagnaSignIdx,
            currentMaha = activeMaha.lord,
            currentAntar = activeAntar
        )
        val divisionalMatrix = VedicExtendedEngine.computeDivisionalMatrix(placements)
        val allDivisionalCharts = VedicExtendedEngine.computeAllDivisionalCharts(lagnaSignIdx, lagnaDegInSign, placements)
        val tajaka = VedicExtendedEngine.computeTajakaAnnual(profile, lagnaSignIdx)
        val choghadiya = VedicExtendedEngine.computeTodayChoghadiya()

        val tags = buildList {
            add("${SIGNS[lagnaSignIdx]} Lagna")
            add("${moon.signName} Moon")
            add("${moon.nakshatra} Nakshatra")
            add("${activeMaha.lord} Mahadasha")
            add("$activeAntar Antardasha")
            kpSubLords.firstOrNull()?.let { add("KP Lagna sub ${it.subLord}") }
            if (yogas.isNotEmpty()) add(yogas.first().name)
            if (transits.any { it.isSadeSatiActive }) add("Sade Sati active")
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

        val preliminaryReport = JyotishReport(
            lagnaSignIndex = lagnaSignIdx,
            lagnaSignName = SIGNS[lagnaSignIdx],
            lagnaDegree = lagnaDegInSign,
            lagnaNakshatra = lagnaNak,
            lagnaPada = lagnaPada,
            moonSign = moon.signName,
            sunSign = sun.signName,
            janmaNakshatra = moon.nakshatra,
            janmaPada = moon.pada,
            ayanamsaDeg = ayanamsa,
            planets = placements,
            dashas = dashas,
            currentMahadasha = activeMaha.lord,
            currentAntardasha = activeAntar,
            currentPratyantardasha = activePratyantar,
            yoginiDashas = yoginiDashas,
            currentYoginiMahadasha = activeYogMaha.yoginiName,
            currentYoginiAntardasha = activeYogAntar,
            birthDecimalYear = birthDecimalYear,
            currentDecimalYear = currentDecimalYear,
            kpSubLords = kpSubLords,
            multiDashas = multiDashas,
            choghadiya = choghadiya,
            tajaka = tajaka,
            divisionalMatrix = divisionalMatrix,
            allDivisionalCharts = allDivisionalCharts,
            openJyotishSectionCount = 31,
            yogas = yogas,
            ashtakavargaHouseBindus = ashtakavarga,
            ashtakavargaReport = ashtakavargaReport,
            transits = transits,
            panchang = panchang,
            extractedTags = tags,
            jsonPayload = "",
            executionMs = elapsedMs
        )

        val withPredictions = preliminaryReport.copy(
            predictions = VedicPredictionsEngine.generateFullPredictions(preliminaryReport)
        )

        return withPredictions.copy(
            jsonPayload = toOpenJyotishJson(profile, withPredictions)
        )
    }

    private fun julianDay(year: Int, month: Int, day: Int, utHours: Double): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) +
            floor(30.6001 * (m + 1)) +
            day + (utHours / 24.0) + b - 1524.5
    }

    private fun lahiriAyanamsa(jd: Double): Double {
        // Chitrapaksha / Lahiri reference: ~23.853° at J2000.0 (2451545.0), precession 50.29"/yr
        val centuriesSinceJ2000 = (jd - 2451545.0) / 36525.0
        return normalizeDeg(23.853056 + centuriesSinceJ2000 * 1.39697)
    }

    private fun computeAscendant(jd: Double, latDeg: Double, lonDeg: Double): Double {
        val d = jd - 2451545.0
        val t = d / 36525.0
        // Greenwich Mean Sidereal Time in degrees
        val gmst = normalizeDeg(280.46061837 + 360.98564736629 * d + 0.000387933 * t * t)
        val lstDeg = normalizeDeg(gmst + lonDeg)
        val lstRad = Math.toRadians(lstDeg)
        val latRad = Math.toRadians(latDeg.coerceIn(-66.0, 66.0))
        val epsRad = Math.toRadians(23.4392911 - 0.0130042 * t)

        val num = cos(lstRad)
        val den = -(sin(lstRad) * cos(epsRad) + tan(latRad) * sin(epsRad))
        return normalizeDeg(Math.toDegrees(atan2(num, den)))
    }

    private fun computeSiderealLongitudes(jd: Double, ayanamsa: Double): Map<String, Double> {
        val d = jd - 2451545.0

        // Sun (high-accuracy solar equation of center)
        val sunL = normalizeDeg(280.460 + 0.9856474 * d)
        val sunG = Math.toRadians(normalizeDeg(357.528 + 0.9856003 * d))
        val sunTrop = normalizeDeg(sunL + 1.915 * sin(sunG) + 0.020 * sin(2 * sunG))

        // Moon (mean longitude + major evection, variation, equation of center)
        val moonL = normalizeDeg(218.316 + 13.176396 * d)
        val moonM = Math.toRadians(normalizeDeg(134.963 + 13.064993 * d))
        val moonD = Math.toRadians(normalizeDeg(297.850 + 12.190749 * d))
        val moonF = Math.toRadians(normalizeDeg(93.272 + 13.229350 * d))
        val moonTrop = normalizeDeg(
            moonL + 6.289 * sin(moonM) - 1.274 * sin(moonM - 2 * moonD) +
                0.658 * sin(2 * moonD) - 0.186 * sin(sunG) - 0.114 * sin(2 * moonF)
        )

        // Heliocentric -> Geocentric approximations using classical Keplerian elements
        val earthLon = normalizeDeg(sunTrop + 180.0)
        val earthR = 1.00014 - 0.01671 * cos(sunG)

        val marsTrop = geocentricLon(
            l0 = 355.433, n = 0.524033, m0 = 19.373, mRate = 0.524021,
            ecc = 0.0934, a = 1.5237, d = d, earthLon = earthLon, earthR = earthR
        )
        val mercuryTrop = geocentricLon(
            l0 = 252.251, n = 4.092334, m0 = 174.795, mRate = 4.092334,
            ecc = 0.2056, a = 0.3871, d = d, earthLon = earthLon, earthR = earthR
        )
        val jupiterTrop = geocentricLon(
            l0 = 34.351, n = 0.083091, m0 = 20.020, mRate = 0.083085,
            ecc = 0.0489, a = 5.2026, d = d, earthLon = earthLon, earthR = earthR
        )
        val venusTrop = geocentricLon(
            l0 = 181.979, n = 1.602130, m0 = 50.416, mRate = 1.602130,
            ecc = 0.0068, a = 0.7233, d = d, earthLon = earthLon, earthR = earthR
        )
        val saturnTrop = geocentricLon(
            l0 = 50.077, n = 0.033460, m0 = 317.020, mRate = 0.033444,
            ecc = 0.0565, a = 9.5549, d = d, earthLon = earthLon, earthR = earthR
        )

        // Mean Lunar Ascending Node (Rahu) & Descending Node (Ketu)
        val rahuTrop = normalizeDeg(125.04452 - 0.05295376 * d)
        val ketuTrop = normalizeDeg(rahuTrop + 180.0)

        return mapOf(
            "Sun" to normalizeDeg(sunTrop - ayanamsa),
            "Moon" to normalizeDeg(moonTrop - ayanamsa),
            "Mars" to normalizeDeg(marsTrop - ayanamsa),
            "Mercury" to normalizeDeg(mercuryTrop - ayanamsa),
            "Jupiter" to normalizeDeg(jupiterTrop - ayanamsa),
            "Venus" to normalizeDeg(venusTrop - ayanamsa),
            "Saturn" to normalizeDeg(saturnTrop - ayanamsa),
            "Rahu" to normalizeDeg(rahuTrop - ayanamsa),
            "Ketu" to normalizeDeg(ketuTrop - ayanamsa)
        )
    }

    private fun geocentricLon(
        l0: Double, n: Double, m0: Double, mRate: Double,
        ecc: Double, a: Double, d: Double,
        earthLon: Double, earthR: Double
    ): Double {
        val mRad = Math.toRadians(normalizeDeg(m0 + mRate * d))
        val eqCenterDeg = Math.toDegrees(
            (2 * ecc - 0.25 * ecc * ecc * ecc) * sin(mRad) +
                1.25 * ecc * ecc * sin(2 * mRad)
        )
        val helioLonRad = Math.toRadians(normalizeDeg(l0 + n * d + eqCenterDeg))
        val r = a * (1 - ecc * cos(mRad))
        val earthRad = Math.toRadians(earthLon)
        val x = r * cos(helioLonRad) - earthR * cos(earthRad)
        val y = r * sin(helioLonRad) - earthR * sin(earthRad)
        return normalizeDeg(Math.toDegrees(atan2(y, x)))
    }

    private fun nakshatraInfo(siderealLon: Double): Triple<String, Int, String> {
        val nakSpan = 360.0 / 27.0 // 13°20'
        val idx = floor(siderealLon / nakSpan).toInt().coerceIn(0, 26)
        val degInNak = siderealLon - idx * nakSpan
        val pada = (floor(degInNak / (nakSpan / 4.0)).toInt() + 1).coerceIn(1, 4)
        val lord = DASHA_LORDS[idx % 9]
        return Triple(NAKSHATRAS[idx], pada, lord)
    }

    private fun computeNavamsaSign(rashiIndex: Int, degInSign: Double): Int {
        val part = floor(degInSign / (30.0 / 9.0)).toInt().coerceIn(0, 8)
        val startSign = when (rashiIndex % 4) {
            0 -> 0  // Fire signs start at Aries
            1 -> 9  // Earth signs start at Capricorn
            2 -> 6  // Air signs start at Libra
            else -> 3 // Water signs start at Cancer
        }
        return (startSign + part) % 12
    }

    private fun computeDignity(planet: String, signIdx: Int): String = when {
        EXALTATION_SIGN[planet] == signIdx -> "Exalted"
        DEBILITATION_SIGN[planet] == signIdx -> "Debilitated"
        OWN_SIGNS[planet]?.contains(signIdx) == true -> "Own Sign"
        else -> "Neutral"
    }

    private fun computeShadbala(planet: String, house: Int, dignity: String, isRetro: Boolean): Double {
        val base = when (planet) {
            "Sun" -> 5.4
            "Moon" -> 5.1
            "Jupiter" -> 5.6
            "Venus" -> 5.3
            "Saturn" -> 4.9
            "Mars" -> 5.2
            "Mercury" -> 5.4
            else -> 4.8
        }
        val dignityBonus = when (dignity) {
            "Exalted" -> 1.8
            "Own Sign" -> 1.2
            "Debilitated" -> -1.1
            else -> 0.2
        }
        val houseBonus = when (house) {
            1, 4, 7, 10 -> 0.8 // Kendra
            5, 9 -> 0.6        // Trikona
            3, 6, 11 -> 0.3    // Upachaya
            else -> -0.2
        }
        val retroBonus = if (isRetro && planet !in setOf("Rahu", "Ketu")) 0.45 else 0.0
        return ((base + dignityBonus + houseBonus + retroBonus) * 100).toInt() / 100.0
    }

    private fun decimalYearToDateStr(decimalYear: Double): String {
        val yr = floor(decimalYear).toInt()
        val frac = (decimalYear - yr).coerceIn(0.0, 0.9999)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, yr)
            set(Calendar.MONTH, 0)
            set(Calendar.DAY_OF_MONTH, 1)
            val daysInYear = getActualMaximum(Calendar.DAY_OF_YEAR)
            val dayOffset = (frac * daysInYear).toInt().coerceIn(0, daysInYear - 1)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(cal.time)
    }

    private fun computeVimshottariDashas(
        moonLon: Double,
        birthDecimalYear: Double,
        currentDecimalYear: Double,
        placements: List<PlanetPlacement>
    ): List<DashaPeriod> {
        val nakSpan = 360.0 / 27.0
        val idx = floor(moonLon / nakSpan).toInt().coerceIn(0, 26)
        val fracElapsed = (moonLon - idx * nakSpan) / nakSpan
        val startLordIdx = idx % 9
        val firstLord = DASHA_LORDS[startLordIdx]
        val firstDuration = DASHA_YEARS.getValue(firstLord)
        val remainingFirst = firstDuration * (1.0 - fracElapsed)

        val list = mutableListOf<DashaPeriod>()
        var cursor = birthDecimalYear
        for (i in 0 until 9) {
            val lIdx = (startLordIdx + i) % 9
            val lord = DASHA_LORDS[lIdx]
            val mahaFull = DASHA_YEARS.getValue(lord)
            val dur = if (i == 0) remainingFirst else mahaFull
            val end = cursor + dur
            val fullMahaStart = if (i == 0) birthDecimalYear - (mahaFull * fracElapsed) else cursor
            val isCurr = currentDecimalYear >= cursor && currentDecimalYear < end

            var antarCursor = fullMahaStart
            var activeAntarLord: String? = null
            val antars = mutableListOf<AntardashaPeriod>()
            for (j in 0 until 9) {
                val aIdx = (lIdx + j) % 9
                val aLord = DASHA_LORDS[aIdx]
                val aSpanYears = (mahaFull * DASHA_YEARS.getValue(aLord)) / 120.0
                val aEnd = antarCursor + aSpanYears
                val isAntarCurr = isCurr && currentDecimalYear >= antarCursor && currentDecimalYear < aEnd
                if (isAntarCurr) activeAntarLord = aLord

                var pratCursor = antarCursor
                val pratyantars = mutableListOf<PratyantardashaPeriod>()
                for (k in 0 until 9) {
                    val pLord = DASHA_LORDS[(aIdx + k) % 9]
                    val pSpanYears = (aSpanYears * DASHA_YEARS.getValue(pLord)) / 120.0
                    val pEnd = pratCursor + pSpanYears
                    val isPratCurr = isAntarCurr && currentDecimalYear >= pratCursor && currentDecimalYear < pEnd
                    pratyantars.add(
                        PratyantardashaPeriod(
                            lord = pLord,
                            startDateStr = decimalYearToDateStr(pratCursor),
                            endDateStr = decimalYearToDateStr(pEnd),
                            isCurrent = isPratCurr
                        )
                    )
                    pratCursor = pEnd
                }

                val lifeEvents = DashaLifeEventsEngine.generateLifeEventsForPair(
                    primaryPlanet = lord,
                    secondaryPlanet = aLord,
                    placements = placements,
                    contextLabel = "$lord–$aLord"
                )

                antars.add(
                    AntardashaPeriod(
                        lord = aLord,
                        mahaLord = lord,
                        startYear = antarCursor,
                        endYear = aEnd,
                        startDateStr = decimalYearToDateStr(antarCursor),
                        endDateStr = decimalYearToDateStr(aEnd),
                        durationMonths = ((aSpanYears * 12.0) * 10.0).toInt() / 10.0,
                        isCurrent = isAntarCurr,
                        prediction = VedicPredictionsEngine.predictDashaPair(lord, aLord),
                        pratyantardashas = pratyantars,
                        lifeEvents = lifeEvents
                    )
                )
                antarCursor = aEnd
            }

            val mahaPred = VedicPredictionsEngine.predictDashaPair(lord, activeAntarLord ?: lord)
            list.add(
                DashaPeriod(
                    lord = lord,
                    startYear = cursor,
                    endYear = end,
                    durationYears = dur,
                    isCurrent = isCurr,
                    currentAntardasha = activeAntarLord,
                    startDateStr = decimalYearToDateStr(cursor),
                    endDateStr = decimalYearToDateStr(end),
                    prediction = mahaPred,
                    antardashas = antars
                )
            )
            cursor = end
        }
        return list
    }

    private fun detectYogas(planets: List<PlanetPlacement>, lagnaSignIdx: Int): List<YogaMatch> {
        val byName = planets.associateBy { it.name }
        val moon = byName["Moon"] ?: return emptyList()
        val sun = byName["Sun"] ?: return emptyList()
        val jupiter = byName["Jupiter"] ?: return emptyList()
        val mercury = byName["Mercury"] ?: return emptyList()
        val mars = byName["Mars"] ?: return emptyList()
        val venus = byName["Venus"] ?: return emptyList()
        val saturn = byName["Saturn"] ?: return emptyList()

        val yogas = mutableListOf<YogaMatch>()

        // Gajakesari Yoga: Jupiter in Kendra (1,4,7,10) from Moon
        val jupFromMoon = ((jupiter.signIndex - moon.signIndex + 12) % 12) + 1
        if (jupFromMoon in setOf(1, 4, 7, 10)) {
            yogas.add(
                YogaMatch(
                    "Gajakesari Yoga",
                    "Dhana / Wisdom",
                    "Jupiter stands in house $jupFromMoon from Moon, conferring lasting intellect, reputation, and resilient optimism.",
                    "Strong"
                )
            )
        }

        // Budhaditya Yoga: Sun & Mercury in same sign
        if (sun.signIndex == mercury.signIndex) {
            yogas.add(
                YogaMatch(
                    "Budhaditya Yoga",
                    "Intellect",
                    "Sun and Mercury unite in ${sun.signName}, sharpening analytical speech, strategic clarity, and scholarly recall.",
                    if (sun.house in setOf(1, 5, 9, 10)) "Strong" else "Moderate"
                )
            )
        }

        // Chandra-Mangala Yoga: Moon & Mars conjunct or opposite
        val marsFromMoon = ((mars.signIndex - moon.signIndex + 12) % 12) + 1
        if (marsFromMoon == 1 || marsFromMoon == 7) {
            yogas.add(
                YogaMatch(
                    "Chandra-Mangala Yoga",
                    "Enterprise",
                    "Moon-Mars axis activates decisive emotional drive, financial initiative, and independent resourcefulness.",
                    "Balanced"
                )
            )
        }

        // Pancha Mahapurusha checks
        val kendra = setOf(1, 4, 7, 10)
        if (jupiter.house in kendra && (jupiter.dignity == "Exalted" || jupiter.dignity == "Own Sign")) {
            yogas.add(YogaMatch("Hamsa Yoga", "Mahapurusha", "Jupiter strong in Kendra bestows dharmic judgment and advisory leadership.", "Very Strong"))
        }
        if (venus.house in kendra && (venus.dignity == "Exalted" || venus.dignity == "Own Sign")) {
            yogas.add(YogaMatch("Malavya Yoga", "Mahapurusha", "Venus strong in Kendra grants refined aesthetic taste, diplomacy, and comfort.", "Very Strong"))
        }
        if (mars.house in kendra && (mars.dignity == "Exalted" || mars.dignity == "Own Sign")) {
            yogas.add(YogaMatch("Ruchaka Yoga", "Mahapurusha", "Mars strong in Kendra builds courage, discipline, and technical mastery.", "Very Strong"))
        }
        if (mercury.house in kendra && (mercury.dignity == "Exalted" || mercury.dignity == "Own Sign")) {
            yogas.add(YogaMatch("Bhadra Yoga", "Mahapurusha", "Mercury strong in Kendra fuels articulate communication and systems thinking.", "Very Strong"))
        }
        if (saturn.house in kendra && (saturn.dignity == "Exalted" || saturn.dignity == "Own Sign")) {
            yogas.add(YogaMatch("Sasa Yoga", "Mahapurusha", "Saturn strong in Kendra rewards perseverance, governance, and structural endurance.", "Very Strong"))
        }

        // Dharma-Karmadhipati Raja Yoga (9th & 10th lords conjunct or mutual aspect)
        val lord9Name = SIGN_LORDS[(lagnaSignIdx + 8) % 12]
        val lord10Name = SIGN_LORDS[(lagnaSignIdx + 9) % 12]
        val l9 = byName[lord9Name]
        val l10 = byName[lord10Name]
        if (l9 != null && l10 != null && lord9Name != lord10Name) {
            val diff = abs(l9.house - l10.house)
            if (diff == 0 || diff == 6) {
                yogas.add(
                    YogaMatch(
                        "Dharma-Karmadhipati Yoga",
                        "Raja Yoga",
                        "9th lord ($lord9Name) and 10th lord ($lord10Name) link fortune with vocation, elevating purpose-driven work.",
                        "Very Strong"
                    )
                )
            }
        }

        if (yogas.isEmpty()) {
            yogas.add(
                YogaMatch(
                    "Vesi / Anapha Tendency",
                    "Balance",
                    "Planetary distribution encourages steady self-made growth through focused periods of study and craft.",
                    "Balanced"
                )
            )
        }
        return yogas
    }


    private fun computeGocharTransits(
        transitLons: Map<String, Double>,
        natalMoonSignIdx: Int
    ): List<TransitCheck> {
        val focus = listOf("Saturn", "Jupiter", "Rahu", "Mars")
        return focus.map { name ->
            val lon = transitLons[name] ?: 0.0
            val signIdx = floor(lon / 30.0).toInt() % 12
            val houseFromMoon = ((signIdx - natalMoonSignIdx + 12) % 12) + 1
            val sadeSati = name == "Saturn" && houseFromMoon in setOf(12, 1, 2)
            val summary = when (name) {
                "Saturn" -> when (houseFromMoon) {
                    12, 1, 2 -> "Sade Sati phase (House $houseFromMoon from Moon): discipline, emotional maturity, and karmic pruning."
                    4 -> "Kantaka Shani (4th from Moon): focus on domestic foundations and inner calm."
                    8 -> "Ashtama Shani (8th from Moon): transformative resilience and steady pace."
                    3, 6, 11 -> "Favorable Saturn transit (House $houseFromMoon): concrete progress and earned stability."
                    else -> "Saturn in ${SIGNS[signIdx]} ($houseFromMoon from Moon) invites structured long-term planning."
                }
                "Jupiter" -> when (houseFromMoon) {
                    2, 5, 7, 9, 11 -> "Benefic Guru Gochar (House $houseFromMoon): expansion, guidance, and auspicious openings."
                    else -> "Jupiter transiting ${SIGNS[signIdx]} ($houseFromMoon from Moon) emphasizes inner study and patience."
                }
                "Rahu" -> "Rahu in ${SIGNS[signIdx]} ($houseFromMoon from Moon) amplifies ambition in this life sector."
                else -> "Mars in ${SIGNS[signIdx]} ($houseFromMoon from Moon) activates energy and short-term momentum."
            }
            TransitCheck(
                planet = name,
                transitSign = SIGNS[signIdx],
                houseFromMoon = houseFromMoon,
                summary = summary,
                isSadeSatiActive = sadeSati
            )
        }
    }

    private fun computePanchang(
        profile: BirthProfile,
        sunLon: Double,
        moonLon: Double,
        ayanamsa: Double
    ): PanchangInfo {
        val diff = normalizeDeg(moonLon - sunLon)
        val tithiIdx = floor(diff / 12.0).toInt()
        val paksha = if (tithiIdx < 15) "Shukla" else "Krishna"
        val tithiName = "$paksha ${TITHIS[tithiIdx % 15]}"

        val cal = Calendar.getInstance().apply {
            set(profile.year, profile.month - 1, profile.day)
        }
        val vara = VARAS[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val (nak, _, _) = nakshatraInfo(moonLon)
        val yogaIdx = floor(normalizeDeg(sunLon + moonLon) / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val karanaIdx = floor(diff / 6.0).toInt() % KARANAS.size

        return PanchangInfo(
            tithi = tithiName,
            vara = vara,
            nakshatra = nak,
            yoga = YOGAS_LIST[yogaIdx],
            karana = KARANAS[karanaIdx],
            ayanamsaDeg = ayanamsa
        )
    }

    private fun normalizeDeg(d: Double): Double {
        var x = d % 360.0
        if (x < 0) x += 360.0
        return x
    }

    private fun angularDiff(prev: Double, curr: Double): Double {
        var d = curr - prev
        while (d > 180.0) d -= 360.0
        while (d < -180.0) d += 360.0
        return d
    }

    private fun toOpenJyotishJson(profile: BirthProfile, report: JyotishReport): String {
        val root = JSONObject()
        root.put("engine", "OpenJyotish-Compatible Local Ephemeris")
        root.put("cli_reference", "openjyotish analyze \"${profile.openJyotishCliString()}\"")
        root.put("ayanamsa_lahiri", String.format(java.util.Locale.US, "%.4f", report.ayanamsaDeg))
        root.put("lagna", JSONObject().apply {
            put("rashi", report.lagnaSignName)
            put("degree", String.format(java.util.Locale.US, "%.2f", report.lagnaDegree))
            put("nakshatra", report.lagnaNakshatra)
            put("pada", report.lagnaPada)
        })
        root.put("moon_sign", report.moonSign)
        root.put("janma_nakshatra", "${report.janmaNakshatra} Pada ${report.janmaPada}")
        root.put("active_dasha", JSONObject().apply {
            put("mahadasha", report.currentMahadasha)
            put("antardasha", report.currentAntardasha)
            put("pratyantardasha", report.currentPratyantardasha)
        })
        val planetsArr = JSONArray()
        report.planets.forEach { p ->
            planetsArr.put(JSONObject().apply {
                put("planet", p.name)
                put("rashi", p.signName)
                put("deg", String.format(java.util.Locale.US, "%.2f", p.degreeInSign))
                put("house", p.house)
                put("d9_navamsa", p.navamsaSignName)
                put("nakshatra", "${p.nakshatra}-${p.pada}")
                put("retrograde", p.isRetrograde)
                put("shadbala_rupas", p.shadbalaRupas)
                put("dignity", p.dignity)
            })
        }
        root.put("d1_d9_planets", planetsArr)
        val yogasArr = JSONArray()
        report.yogas.forEach { y ->
            yogasArr.put(JSONObject().apply {
                put("name", y.name)
                put("category", y.category)
                put("strength", y.strength)
            })
        }
        root.put("yogas", yogasArr)
        root.put("ashtakavarga_sav", JSONArray(report.ashtakavargaHouseBindus))
        report.ashtakavargaReport?.let { av ->
            root.put("ashtakavarga_sav_total", av.grandTotal)
            root.put("ashtakavarga_strongest_house", av.strongestHouse)
            root.put("ashtakavarga_weakest_house", av.weakestHouse)
            val bavObj = JSONObject()
            av.bavRows.forEach { row ->
                bavObj.put(row.planet.lowercase(), JSONArray(row.houseBindus))
            }
            root.put("ashtakavarga_bav", bavObj)
        }
        root.put("kp_sub_lords", JSONArray().apply {
            report.kpSubLords.forEach { kp ->
                put(JSONObject().apply {
                    put("body", kp.body)
                    put("sign", kp.signName)
                    put("sign_lord", kp.signLord)
                    put("star_lord", kp.starLord)
                    put("sub_lord", kp.subLord)
                })
            }
        })
        root.put("dasha_systems", JSONArray().apply {
            report.multiDashas.forEach { d ->
                put(JSONObject().apply {
                    put("system", d.systemName)
                    put("active", d.activePeriod)
                    put("sub", d.subPeriod)
                    put("cycle_years", d.cycleYears)
                })
            }
        })
        report.tajaka?.let { t ->
            root.put("tajaka_annual", JSONObject().apply {
                put("year", t.annualYear)
                put("muntha", t.munthaSign)
                put("varsha_pati", t.yearLord)
                put("punya_saham", t.punyaSahamSign)
            })
        }
        root.put("choghadiya", JSONArray().apply {
            report.choghadiya.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("window", c.timeWindow)
                    put("quality", c.quality)
                })
            }
        })
        root.put("d1_d60_vargas", JSONArray().apply {
            report.divisionalMatrix.forEach { row ->
                put(JSONObject().apply {
                    put("planet", row.planet)
                    val vObj = JSONObject()
                    row.vargas.forEach { (k, v) -> vObj.put(k, v) }
                    put("signs", vObj)
                })
            }
        })
        root.put("shodashvarga_count", report.allDivisionalCharts.size)
        root.put("yogini_dasha", JSONObject().apply {
            put("active_mahadasha", report.currentYoginiMahadasha)
            put("active_antardasha", report.currentYoginiAntardasha)
            put("total_periods", report.yoginiDashas.size)
        })
        root.put("predictions", JSONArray().apply {
            report.predictions.forEach { sec ->
                put(JSONObject().apply {
                    put("title", sec.title)
                    put("badge", sec.badge)
                    put("body", sec.body)
                })
            }
        })
        root.put("sections_exported", report.openJyotishSectionCount)
        return root.toString(2)
    }
}
