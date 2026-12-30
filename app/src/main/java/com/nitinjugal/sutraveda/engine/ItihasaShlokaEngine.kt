package com.nitinjugal.sutraveda.engine

import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

val LocalShowShlokaVerses = compositionLocalOf { true }
val LocalShowHindiShlokaMeaning = compositionLocalOf { false }

/**
 * Curated open-source & public-domain Itihasa Shloka Library
 * (Mahabharata, Bhagavad Gita, Vidura Niti, Yaksha Prashna, Valmiki Ramayana, & Vedic Mangala).
 *
 * Selects context-matched, non-repeating verses connected to every app feature
 * and Oracle reading — plus optional online refresh from the open-source
 * Bhagavad Gita JSON archive (vedicscriptures.github.io) when requested by the user.
 */
object ItihasaShlokaEngine {

    data class ShlokaEntry(
        val id: String,
        val epic: String, // "Mahabharata", "Ramayana", "Vedic Mangala"
        val sourceTitle: String,
        val topicTags: Set<String>,
        val devanagari: String,
        val transliteration: String,
        val meaning: String,
        val lifeLesson: String
    )

    private val rotationCounter = AtomicInteger(0)

    val ALL_SHLOKAS: List<ShlokaEntry> = listOf(
        // === OPENING / AUSPICIOUS / DHARMA ===
        ShlokaEntry(
            "ram_dharma_1", "Ramayana", "Vālmīki Rāmāyaṇa • Ayodhya 18.33",
            setOf("opening", "dharma", "overview", "nadi"),
            "धर्मो हि परमो लोके धर्मे सत्यं प्रतिष्ठितम्।",
            "Dharmo hi paramo loke dharme satyaṁ pratiṣṭhitam.",
            "Righteousness (Dharma) is the highest strength in the world; truth rests firmly inside Dharma.",
            "Begin every chapter of life anchored in honesty and kindness."
        ),
        ShlokaEntry(
            "ram_dharma_2", "Ramayana", "Vālmīki Rāmāyaṇa • Ayodhya 109.12",
            setOf("opening", "dharma", "truth", "remedy"),
            "धर्मः सत्यं परो लोके मूलं स्वर्गस्य चोच्यते।",
            "Dharmaḥ satyaṁ paro loke mūlaṁ svargasya cocyate.",
            "Truthful living and right action are celebrated as the root of lasting peace and joy.",
            "Small truthful choices today build serene tomorrows."
        ),
        ShlokaEntry(
            "gita_18_78", "Mahabharata", "Mahābhārata • Bhagavad Gītā 18.78",
            setOf("opening", "closing", "overview", "victory"),
            "यत्र योगेश्वरः कृष्णो यत्र पार्थो धनुर्धरः।\nतत्र श्रीर्विजयो भूतिर्ध्रुवा नीतिर्मतिर्मम॥",
            "Yatra yogeśvaraḥ kṛṣṇo yatra pārtho dhanurdharaḥ,\ntatra śrīr vijayo bhūtir dhruvā nītir matir mama.",
            "Wherever clear wisdom unites with sincere effort, prosperity, harmony, and steady triumph naturally dwell.",
            "Pair thoughtful guidance from your chart with brave, steady action."
        ),
        ShlokaEntry(
            "vedic_asato", "Vedic Mangala", "Bṛhadāraṇyaka Upaniṣad • 1.3.28",
            setOf("opening", "study", "wisdom", "mind"),
            "असतो मा सद्गमय। तमसो मा ज्योतिर्गमय।",
            "Asato mā sadgamaya, tamaso mā jyotirgamaya.",
            "Lead us from illusion toward truth; lead us from darkness toward clear light.",
            "Astrology is the lamp of light (Jyotisha) — use it for clarity, never fear."
        ),

        // === CAREER / KARMA / ENTHUSIASM ===
        ShlokaEntry(
            "gita_2_47", "Mahabharata", "Mahābhārata • Bhagavad Gītā 2.47",
            setOf("career", "karma", "wealth", "dasha"),
            "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन।",
            "Karmaṇyevādhikāraste mā phaleṣu kadācana.",
            "Your power lies in wholehearted action today — let go of anxious worry about the exact reward.",
            "Give your cleanest focus to today's task; results ripen on their right Dasha."
        ),
        ShlokaEntry(
            "gita_3_19", "Mahabharata", "Mahābhārata • Bhagavad Gītā 3.19",
            setOf("career", "karma", "friends"),
            "तस्मादसक्तः सततं कार्यं कर्म समाचर।",
            "Tasmād asaktaḥ satataṁ kāryaṁ karma samācara.",
            "Perform your responsibilities steadily and sincerely without clinging to ego — that brings real mastery.",
            "Steady, humble follow-through wins lasting trust in any team."
        ),
        ShlokaEntry(
            "ram_utsaha", "Ramayana", "Vālmīki Rāmāyaṇa • Kishkindha 1.121",
            setOf("career", "courage", "dasha", "overview", "opening"),
            "उत्साहो बलवान् आर्य नास्त्युत्साहात् परं बलम्।\nसोत्साहस्य हि लोकेषु न किञ्चिदपि दुर्लभम्॥",
            "Utsāho balavān ārya nāsty utsāhāt paraṁ balam,\nsotsāhasya hi lokeṣu na kiñcid api durlabham.",
            "Enthusiasm is the greatest strength of all — for one who acts with joyful spirit, nothing in this world is out of reach.",
            "Keep your spark alive; cheerful persistence opens doors faster than worry."
        ),

        // === STUDY / WISDOM / LEARNING ===
        ShlokaEntry(
            "gita_4_38", "Mahabharata", "Mahābhārata • Bhagavad Gītā 4.38",
            setOf("study", "wisdom", "mind", "nadi"),
            "न हि ज्ञानेन सदृशं पवित्रमिह विद्यते।",
            "Na hi jñānena sadṛśaṁ pavitram iha vidyate.",
            "In this world, nothing is more purifying and uplifting than clear, truthful knowledge.",
            "Curiosity and learning turn every planetary cycle into wisdom."
        ),
        ShlokaEntry(
            "gita_6_5", "Mahabharata", "Mahābhārata • Bhagavad Gītā 6.5",
            setOf("study", "mind", "health", "self"),
            "उद्धरेदात्मनात्मानं नात्मानमवसादयेत्।\nआत्मैव ह्यात्मनो बन्धुरात्मैव रिपुरात्मनः॥",
            "Uddhared ātmanātmānaṁ nātmānam avasādayet,\nātmaiva hy ātmano bandhur ātmaiva ripur ātmanaḥ.",
            "Lift yourself up with your own mind — never put yourself down. A calm mind is your very best friend.",
            "Speak kindly to yourself; self-encouragement changes your trajectory."
        ),
        ShlokaEntry(
            "mbh_vidura_1", "Mahabharata", "Mahābhārata • Vidura Nīti (Udyoga Parva)",
            setOf("study", "career", "patience", "wisdom"),
            "आत्मज्ञानं समारम्भः तितिक्षा धर्मनित्यता।\nयमर्थान्नापकर्षन्ति स वै पण्डित उच्यते॥",
            "Ātmajñānaṁ samārambhaḥ titikṣā dharmanityatā,\nyam arthān nāpakarṣanti sa vai paṇḍita ucyate.",
            "Knowing your strengths, beginning boldly, staying patient under stress, and holding to Dharma mark the truly wise.",
            "Plan clearly, start small, stay patient — wisdom grows by practice."
        ),

        // === FRIENDS / FAMILY / MARRIAGE / PARTNERSHIP ===
        ShlokaEntry(
            "mbh_yaksha_friend", "Mahabharata", "Mahābhārata • Yakṣa Praśna (Vana Parva)",
            setOf("marriage", "family", "friends", "love"),
            "सार्थः सुहृत्प्रवासेषु भार्या मित्रं गृहे सतः।\nआतुरस्य भिषङ्मित्रं दानं मित्रं म्रियतश्च सः॥",
            "Sārthaḥ suhṛt pravāseṣu bhāryā mitraṁ gṛhe sataḥ,\nāturasya bhiṣaṅ mitraṁ dānaṁ mitraṁ mriyataśca saḥ.",
            "Companions guide the traveler, a spouse is the heart's truest friend at home, care restores the weary, and generosity stays with us forever.",
            "Cherish your family, partner, and loyal friends as life's brightest wealth."
        ),
        ShlokaEntry(
            "ram_sundara_guard", "Ramayana", "Vālmīki Rāmāyaṇa • Sundara Kanda 55.23",
            setOf("marriage", "love", "family", "remedy"),
            "न हि धर्मत्मनः तस्य भार्याम् अमिततेजसः।\nस्वचारित्राभिगुप्तां तां स्पृष्टुमर्हति पावकः॥",
            "Na hi dharmātmanas tasya bhāryām amitatejasaḥ,\nsvacāritrābhiguptāṁ tāṁ spṛṣṭum arhati pāvakaḥ.",
            "Purity of character, mutual devotion, and noble conduct shield a home like sacred armor.",
            "Gentle respect and honesty protect every close relationship."
        ),
        ShlokaEntry(
            "gita_12_13", "Mahabharata", "Mahābhārata • Bhagavad Gītā 12.13",
            setOf("friends", "family", "love", "closing"),
            "अद्वेष्टा सर्वभूतानां मैत्रः करुण एव च।",
            "Adveṣṭā sarvabhūtānāṁ maitraḥ karuṇa eva ca.",
            "Free from ill-will, friendly and compassionate toward every living being — that is the mark of a luminous heart.",
            "Kindness is the simplest remedy for every relationship and house."
        ),

        // === HEALTH / VITALITY / BALANCE ===
        ShlokaEntry(
            "gita_6_17", "Mahabharata", "Mahābhārata • Bhagavad Gītā 6.17",
            setOf("health", "vitality", "remedy"),
            "युक्ताहारविहारस्य युक्तचेष्टस्य कर्मसु।\nयुक्तस्वप्नावबोधस्य योगो भवति दुःखहा॥",
            "Yuktāhāra-vihārasya yukta-ceṣṭasya karmasu,\nyukta-svapnāvabodhasya yogo bhavati duḥkhahā.",
            "Balanced food, joyful recreation, steady effort, and restful sleep naturally lift away heaviness and restore vitality.",
            "Your finest Ayurdaya remedy is simple rhythm: good meals, movement, and sleep."
        ),
        ShlokaEntry(
            "gita_2_14", "Mahabharata", "Mahābhārata • Bhagavad Gītā 2.14",
            setOf("dasha", "patience", "health", "transit"),
            "मात्रास्पर्शास्तु कौन्तेय शीतोष्णसुखदुःखदाः।\nआगमापायिनोऽनित्यास्तांस्तितिक्षस्व भारत॥",
            "Mātrāsparśāstu kaunteya śītoṣṇa-sukha-duḥkhadāḥ,\nāgamāpāyino 'nityās tāṁs titikṣasva bhārata.",
            "Passing seasons bring heat and coolness, highs and lows — they come and go. Meet every cycle with calm steadiness.",
            "Every challenging transit or Dasha passes; stay centered and patient."
        ),

        // === WEALTH / STEADINESS / GENEROSITY ===
        ShlokaEntry(
            "gita_2_48", "Mahabharata", "Mahābhārata • Bhagavad Gītā 2.48",
            setOf("wealth", "career", "dasha", "mind"),
            "योगस्थः कुरु कर्माणि सङ्गं त्यक्त्वा धनञ्जय।\nसिद्ध्यसिद्ध्योः समो भूत्वा समत्वं योग उच्यते॥",
            "Yogasthaḥ kuru karmāṇi saṅgaṁ tyaktvā dhanañjaya,\nsiddhy-asiddhyoḥ samo bhūtvā samatvaṁ yoga ucyate.",
            "Stay balanced inside whether results are fast or slow — true mastery (Yoga) is evenness of mind.",
            "Smart wealth grows calmly when decisions come from balance, not haste."
        ),
        ShlokaEntry(
            "mbh_yaksha_steadiness", "Mahabharata", "Mahābhārata • Yakṣa Praśna (Vana Parva)",
            setOf("wealth", "patience", "remedy", "nadi"),
            "स्वधर्मे स्थिरता स्थैर्यं धैर्यमिन्द्रियनिग्रहः।\nस्नानं मनोमलत्यागो दानं वै भूतरक्षणम्॥",
            "Svadharme sthiratā sthairyaṁ dhairyam indriyanigrahaḥ,\nsnānaṁ manomalatyāgo dānaṁ vai bhūtarakṣaṇam.",
            "Steadiness is staying true to your path; courage is self-control; purity is clearing stale thoughts; true charity is protecting others.",
            "Every honest Lal Kitab & Vedic remedy begins with kindness and self-discipline."
        ),

        // === NADI / PROTECTION / GRACE / REMEDY ===
        ShlokaEntry(
            "gita_9_22", "Mahabharata", "Mahābhārata • Bhagavad Gītā 9.22",
            setOf("nadi", "remedy", "closing", "dharma"),
            "अनन्याश्चिन्तयन्तो मां ये जनाः पर्युपासते।\nतेषां नित्याभियुक्तानां योगक्षेमं वहाम्यहम्॥",
            "Ananyāś cintayanto māṁ ye janāḥ paryupāsate,\nteṣāṁ nityābhiyuktānāṁ yogakṣemaṁ vahāmyaham.",
            "When the heart holds steadfast faith and sincere devotion, grace lovingly nurtures both new growth (Yoga) and protection (Kshema).",
            "Trust the unfolding timing of your life with quiet devotion."
        ),
        ShlokaEntry(
            "gita_4_7", "Mahabharata", "Mahābhārata • Bhagavad Gītā 4.7",
            setOf("nadi", "dharma", "dasha", "opening"),
            "यदा यदा हि धर्मस्य ग्लानिर्भवति भारत।\nअभ्युत्थानमधर्मस्य तदात्मानं सृजाम्यहम्॥",
            "Yadā yadā hi dharmasya glānir bhavati bhārata,\nabhyutthānam adharmasya tadātmānaṁ sṛjāmyaham.",
            "Whenever balance fades and goodness feels tired, renewing grace rises to restore harmony.",
            "Even tough chapters prepare the ground for brighter renewal."
        ),

        // === CLOSING BLESSINGS (ASHIRVADA) ===
        ShlokaEntry(
            "vedic_sarve_bhavantu", "Vedic Mangala", "Vedic Śānti Mantra • Brihadaranyaka Tradition",
            setOf("closing", "health", "family", "love", "overview"),
            "सर्वे भवन्तु सुखिनः सर्वे सन्तु निरामयाः।\nसर्वे भद्राणि पश्यन्तु मा कश्चिद्दुःखभाग्भवेत्॥",
            "Sarve bhavantu sukhinaḥ, sarve santu nirāmayāḥ,\nsarve bhadrāṇi paśyantu, mā kaścid duḥkhabhāg bhavet.",
            "May all beings be happy, healthy, and surrounded by goodness; may peace touch every home.",
            "Carry this blessing into your day and share kindness with someone near you."
        ),
        ShlokaEntry(
            "vedic_saha_navavatu", "Vedic Mangala", "Taittirīya Upaniṣad • Śānti Pāṭha",
            setOf("closing", "study", "friends", "career"),
            "ॐ सह नाववतु। सह नौ भुनक्तु।\nसह वीर्यं करवावहै। तेजस्वि नावधीतमस्तु॥",
            "Om saha nāvavatu, saha nau bhunaktu,\nsaha vīryaṁ karavāvahai, tejasvi nāvadhītam astu.",
            "May we be protected together, learn joyfully together, act with shared strength, and let our wisdom shine bright.",
            "Great families and teams flourish when everyone grows together."
        ),
        ShlokaEntry(
            "vedic_lokah", "Vedic Mangala", "Mangala Śloka • Universal Peace",
            setOf("closing", "dharma", "remedy", "nadi"),
            "लोकाः समस्ताः सुखिनो भवन्तु॥",
            "Lokāḥ samastāḥ sukhino bhavantu.",
            "May all worlds and every living being dwell in joy, harmony, and peace.",
            "End each day with gratitude and a wish of peace for all."
        )
    )

    /**
     * Intelligently picks a context-matched shloka that rotates cleanly across
     * day-of-year, topic, Mahadasha lord, and caller seed so users continually
     * discover fresh uplifting wisdom without repetition.
     */
    fun selectShloka(
        topic: String,
        mahadashaPlanet: String = "",
        seedOffset: Int = 0
    ): ShlokaEntry {
        val cleanTopic = topic.lowercase().trim()
        val matched = ALL_SHLOKAS.filter { s ->
            cleanTopic in s.topicTags ||
                (cleanTopic.contains("career") && "career" in s.topicTags) ||
                (cleanTopic.contains("marriage") && "marriage" in s.topicTags) ||
                (cleanTopic.contains("love") && "love" in s.topicTags) ||
                (cleanTopic.contains("family") && "family" in s.topicTags) ||
                (cleanTopic.contains("friend") && "friends" in s.topicTags) ||
                (cleanTopic.contains("wealth") && "wealth" in s.topicTags) ||
                (cleanTopic.contains("vital") && "health" in s.topicTags) ||
                (cleanTopic.contains("health") && "health" in s.topicTags) ||
                (cleanTopic.contains("nadi") && "nadi" in s.topicTags) ||
                (cleanTopic.contains("dasha") && "dasha" in s.topicTags) ||
                (cleanTopic.contains("study") && "study" in s.topicTags) ||
                (cleanTopic.contains("mind") && "mind" in s.topicTags)
        }.ifEmpty { ALL_SHLOKAS }

        val doy = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val planetHash = mahadashaPlanet.lowercase().sumOf { it.code }
        val idx = ((doy + planetHash + seedOffset).coerceAtLeast(0)) % matched.size
        return matched[idx]
    }

    fun selectOpeningAndClosing(
        topic: String,
        mahadashaPlanet: String = ""
    ): Pair<ShlokaEntry, ShlokaEntry> {
        val tick = rotationCounter.getAndIncrement()
        val opening = selectShloka(topic, mahadashaPlanet, tick)
        val closings = ALL_SHLOKAS.filter { "closing" in it.topicTags && it.id != opening.id }
            .ifEmpty { ALL_SHLOKAS.filter { it.id != opening.id } }
        val closing = closings[(tick + Calendar.getInstance().get(Calendar.DAY_OF_YEAR)) % closings.size]
        return opening to closing
    }

    /**
     * Maps technical tool/mode IDs into serene, dignified Jyotisha terminology
     * so users never see raw code identifiers in the reading interface.
     */
    fun friendlyJyotishaLabel(raw: String?): String {
        val key = raw?.trim().orEmpty()
        return when {
            key.isBlank() -> "Vedic Wisdom"
            key.equals("Local RAG", ignoreCase = true) -> "Vedic Shastra Wisdom"
            key.equals("Ollama Local", ignoreCase = true) -> "Synthesized Jyotisha"
            key.equals("Text", ignoreCase = true) -> "Your Question"
            key.equals("Voice STT", ignoreCase = true) -> "Spoken Question"
            key.contains("cross_domain_rag_router", true) -> "Chatur-Vidya Synthesis"
            key.contains("circle_relationship", true) -> "Kula & Mitra Synastry"
            key.contains("nadi_jyotish", true) -> "Nadi Grantha • D150 & BNN"
            key.contains("career_synthesis", true) -> "Karma Bhava (Career)"
            key.contains("relationship_synthesis", true) -> "Kalatra Bhava (Love)"
            key.contains("wealth_synthesis", true) -> "Dhana Bhava (Wealth)"
            key.contains("health_guidance", true) -> "Ayurdaya (Wellness)"
            key.contains("holistic_remedies", true) -> "Vedic Upāya (Remedies)"
            key.contains("inspect_shodashvarga", true) -> "Shodashvarga (D1–D60)"
            key.contains("get_yogas_panchang", true) -> "Yogas & Panchang"
            key.contains("check_gochar_transits", true) -> "Gochar Transit Drishti"
            key.contains("get_active_dasha", true) -> "Vimshottari Dasha"
            key.contains("get_ashtakavarga", true) -> "Sarvashtakavarga (337)"
            key.contains("loshu_remedies", true) -> "Anka Jyotish • Lo Shu"
            key.contains("analyze_mounts", true) -> "Hasta Samudrika"
            key.contains("face_reading", true) || key.contains("mukh_samudrika", true) -> "Mukha Samudrika"
            key.contains("calculation_audit_trail", true) -> "Ganita Proof & Ayanamsha"
            key.contains("birth_time_sensitivity", true) -> "Janma-Kala Margin"
            key.startsWith("acharya.planet_", true) -> "${key.substringAfter("planet_").replaceFirstChar { it.uppercase(java.util.Locale.US) }} Graha Deep-Dive"
            key.startsWith("acharya.year_", true) -> "${key.substringAfter("year_")} Varshphal Forecast"
            key.equals("acharya.career", true) -> "Karma Bhava (Career)"
            key.equals("acharya.marriage", true) -> "Kalatra Bhava (Love)"
            key.equals("acharya.wealth", true) -> "Dhana Bhava (Wealth)"
            key.equals("acharya.health", true) -> "Ayurdaya (Wellness)"
            key.equals("acharya.study", true) -> "Vidya & Buddhi (Study)"
            key.equals("acharya.lalkitab", true) -> "Lal Kitab & Karmic Rin"
            key.equals("acharya.remedy", true) -> "Vedic Upāya & Remedies"
            else -> key
        }
    }

    /**
     * Optional open-source live verse fetcher using public-domain Bhagavad Gita JSON
     * (https://vedicscriptures.github.io/slok/{ch}/{v}/) when the user explicitly taps
     * "Fetch Fresh Verse". Fails gracefully back to our curated offline Itihasa library.
     */
    private val CURATED_GITA_REFS = listOf(
        2 to 47, 2 to 48, 2 to 14, 3 to 19, 3 to 27, 4 to 7, 4 to 38,
        6 to 5, 6 to 17, 6 to 26, 9 to 22, 12 to 13, 12 to 15, 16 to 3, 18 to 66, 18 to 78
    )

    private val HINDI_MEANINGS: Map<String, String> = mapOf(
        "ram_dharma_1" to "संसार में धर्म ही सबसे बड़ा बल है; सत्य सदैव धर्म में ही प्रतिष्ठित रहता है।",
        "ram_dharma_2" to "सत्य और धर्म का पालन ही स्थायी शांति और आनंद का मूल है।",
        "gita_18_78" to "जहाँ स्पष्ट ज्ञान और सच्चा पुरुषार्थ मिलते हैं, वहाँ समृद्धि, विजय और स्थिर नीति निवास करती है।",
        "vedic_asato" to "हमें असत्य से सत्य की ओर और अंधकार से प्रकाश की ओर ले चलो।",
        "gita_2_47" to "तुम्हारा अधिकार केवल सच्चे कर्म पर है; फल की चिंता में उलझे बिना अपना सर्वोत्तम दो।",
        "gita_3_19" to "अहंकार से मुक्त होकर निरंतर अपने कर्तव्य का पालन करने से ही सच्ची सफलता मिलती है।",
        "ram_utsaha" to "उत्साह ही सबसे बड़ी शक्ति है — प्रसन्न मन से प्रयास करने वाले के लिए कुछ भी असंभव नहीं।",
        "gita_4_38" to "इस संसार में सत्य ज्ञान के समान पवित्र और उन्नत करने वाला कुछ भी नहीं है।",
        "gita_6_5" to "अपने मन से स्वयं का उद्धार करो; शांत मन तुम्हारा सबसे अच्छा मित्र है।",
        "mbh_vidura_1" to "आत्मज्ञान, साहस से आरंभ, धैर्य और धर्मनिष्ठा ही सच्चे बुद्धिमान की पहचान हैं।",
        "mbh_yaksha_friend" to "परिवार, जीवनसाथी और सच्चे मित्र ही जीवन की सबसे बड़ी संपदा हैं।",
        "ram_sundara_guard" to "पवित्र आचरण और परस्पर सम्मान घर की सबसे मजबूत रक्षा करते हैं।",
        "gita_12_13" to "सब जीवों के प्रति द्वेष से रहित, मित्रवत और करुणापूर्ण हृदय ही सच्चा प्रकाश है।",
        "gita_6_17" to "संतुलित भोजन, कार्य, विश्राम और नींद से जीवन के दुख स्वतः शांत होते हैं।",
        "gita_2_14" to "सुख-दुख और अच्छे-बुरे समय आते-जाते रहते हैं; हर परिस्थिति में शांत बने रहो।",
        "gita_2_48" to "फल की जल्दबाज़ी छोड़कर मन में समभाव रखकर कर्म करो — यही सच्चा योग है।",
        "mbh_yaksha_steadiness" to "अपने धर्म पर स्थिरता, धैर्य, मन की स्वच्छता और दान ही जीवन को सुदृढ़ बनाते हैं।",
        "gita_9_22" to "सच्चे विश्वास और लगन से चलने वालों के योग और क्षेम की रक्षा स्वयं कृपा करती है।",
        "gita_4_7" to "जब भी संतुलन डगमगाता है, तब नया प्रकाश उठकर धर्म की पुनर्स्थापना करता है।",
        "vedic_sarve_bhavantu" to "सभी सुखी हों, सभी निरोग हों, सभी मंगल देखें और किसी को दुख न मिले।",
        "vedic_saha_navavatu" to "हम सब साथ बढ़ें, साथ सीखें, मिलकर कर्म करें और हमारा ज्ञान उज्ज्वल हो।",
        "vedic_lokah" to "संपूर्ण लोकों के सभी प्राणी सुखी, शांत और प्रसन्न रहें।"
    )

    fun meaningFor(entry: ShlokaEntry, preferHindi: Boolean): String =
        if (preferHindi) HINDI_MEANINGS[entry.id] ?: entry.meaning else entry.meaning

    suspend fun fetchFreshGitaVerseOrFallback(
        seedOffset: Int,
        preferHindi: Boolean = false
    ): ShlokaEntry = withContext(Dispatchers.IO) {
        val (ch, v) = CURATED_GITA_REFS[(seedOffset.coerceAtLeast(0)) % CURATED_GITA_REFS.size]
        runCatching {
            val conn = URI("https://vedicscriptures.github.io/slok/$ch/$v/").toURL().openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "GET"
                conn.connectTimeout = 3500
                conn.readTimeout = 3500
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val obj = JSONObject(body)
                    val slok = obj.optString("slok").trim()
                    val translit = obj.optString("transliteration").trim()
                    val meaning = if (preferHindi) {
                        obj.optJSONObject("tej")?.optString("ht")
                            ?: obj.optJSONObject("siva")?.optString("et")
                            ?: ""
                    } else {
                        obj.optJSONObject("siva")?.optString("et")
                            ?: obj.optJSONObject("adi")?.optString("et")
                            ?: obj.optJSONObject("tej")?.optString("ht")
                            ?: ""
                    }
                    if (slok.isNotBlank() && meaning.isNotBlank()) {
                        return@withContext ShlokaEntry(
                            id = "live_bg_${ch}_$v",
                            epic = "Mahabharata",
                            sourceTitle = "Bhagavad Gītā $ch.$v (Live Open Source)",
                            topicTags = setOf("dharma", "wisdom", "opening"),
                            devanagari = slok,
                            transliteration = translit,
                            meaning = meaning.trim(),
                            lifeLesson = if (preferHindi) "ओपन-सोर्स भगवद्गीता संग्रह से प्राप्त।" else "Freshly fetched from the open-source Bhagavad Gītā archive."
                        )
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        selectShloka("opening", seedOffset = seedOffset)
    }
}
