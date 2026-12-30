package com.nitinjugal.sutraveda.data

/**
 * Bundled classical Shastra knowledge corpus organized across all 4 domains.
 * Stored in Room on first launch so the local RAG vector/TF-IDF index works 100% offline.
 */
object SeedKnowledgeBase {

    val initialChunks: List<KnowledgeChunkEntity> = listOf(
        // === VEDIC ASTROLOGY (/kb/jyotish/) ===
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Brihat Parashara Hora Shastra • Lagna Principles",
            tags = "lagna ascendant aries leo sagittarius fire",
            content = "Fire Lagnas (Aries, Leo, Sagittarius) grant pioneering resolve, natural presence, and direct vitality. Their dharma flourishes when passion is anchored in daily discipline and mentorship rather than impulsive bursts."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Brihat Parashara Hora Shastra • Lagna Principles",
            tags = "lagna ascendant taurus virgo capricorn earth",
            content = "Earth Lagnas (Taurus, Virgo, Capricorn) endow pragmatic endurance, stewardship, and tactile craftsmanship. Sustained wealth and mastery accumulate steadily through patient systems and reliable promises."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Brihat Parashara Hora Shastra • Lagna Principles",
            tags = "lagna ascendant gemini libra aquarius air",
            content = "Air Lagnas (Gemini, Libra, Aquarius) awaken analytical curiosity, diplomacy, and network synthesis. Clarity emerges when restless ideation is refined into structured writing, design, or civic dialogue."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Brihat Parashara Hora Shastra • Lagna Principles",
            tags = "lagna ascendant cancer scorpio pisces water",
            content = "Water Lagnas (Cancer, Scorpio, Pisces) deepen emotional perception, restorative memory, and quiet resilience. Protecting energetic boundaries transforms heightened empathy into wise intuition."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Vimshottari Mahadasha",
            tags = "saturn shani mahadasha antardasha karma discipline",
            content = "Saturn Mahadasha demands patience, integrity, and deliberate masonry over shortcuts. It strips away hollow commitments while rewarding sustained craftsmanship, service, and resilient maturity with lasting authority."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Vimshottari Mahadasha",
            tags = "jupiter guru mahadasha antardasha wisdom expansion",
            content = "Jupiter Mahadasha expands dharmic vision, higher learning, advisory leadership, and meaningful alliances. Humility and ethical generosity amplify Guru's blessings into multi-year prosperity."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Vimshottari Mahadasha",
            tags = "mercury budha mahadasha intellect commerce communication",
            content = "Mercury Mahadasha accelerates skill acquisition, writing, trade, analytical modeling, and agile partnerships. Focus on depth over fragmentation to turn rapid ideas into tangible assets."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Vimshottari Mahadasha",
            tags = "venus shukra mahadasha harmony arts comfort",
            content = "Venus Mahadasha highlights refinement, relational balance, aesthetic design, and collaborative grace. Sustainable joy arises when sensory appreciation walks beside inner equanimity."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Vimshottari Mahadasha",
            tags = "rahu ketu mahadasha transformation intuition",
            content = "Rahu Mahadasha intensifies worldly ambition, innovation, and cross-cultural reach, urging grounded ethics. Ketu Mahadasha turns awareness inward toward research, spiritual refinement, and releasing outdated attachments."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Saravali • Classical Yogas & Strengths",
            tags = "gajakesari budhaditya yoga kendra strength",
            content = "Gajakesari Yoga unites Moon and Jupiter in angular houses, cultivating poised judgment and resilient esteem across changing cycles. Budhaditya Yoga links Sun and Mercury to sharpen articulate intellect and executive synthesis."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Phaladeepika • Gochar & Sade Sati",
            tags = "gochar transit saturn sade sati moon ashtama",
            content = "When Saturn transits the 12th, 1st, or 2nd house from natal Moon (Sade Sati), emotional routines are tempered for long-term strength. Steady sleep, truthful speech, and structured responsibility harmonize the cycle."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Convention Guide • Lahiri Sidereal vs Tropical",
            tags = "lahiri chitrapaksha sidereal nirayana tropical whole-sign ayanamsha",
            content = "Vedic Jyotish uses the Sidereal (Nirayana) zodiac corrected by Lahiri/Chitrapaksha ayanamsha (~24° offset from Western Tropical). Always tag ayanamsha, house system (whole-sign), and ephemeris source so retrieved passages never mix tropical and sidereal placements."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core Rules • Combustion, Vakri & Dignity",
            tags = "combustion asta retrograde vakri exaltation debilitation dosha graha",
            content = "In BPHS core rules: Exaltation amplifies a planet's constructive dignity while debilitation tests it unless Neecha Bhanga cancels it. Retrograde (Vakri) planets exert strong inward focus and Cheshta Bala. Combustion (Asta) near the Sun internalizes outer expression without destroying the house lordship."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core Rules • 12 Bhavas & Whole-Sign",
            tags = "bhava house lordship kendra trikona dusthana 12 houses",
            content = "Whole-sign houses assign each complete 30° sidereal sign to a Bhava from Lagna. Kendras (1,4,7,10) provide action and pillars; Trikonas (1,5,9) grant dharma and fortune; Upachayas (3,6,10,11) grow stronger with effort; Dusthanas (6,8,12) focus on adaptation, research, and release."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Rectification & Sensitivity • D1, D9, D10 & D60",
            tags = "birth time sensitivity rectification margin minutes lagna navamsa d9 d10 d60",
            content = "Always test how many minutes shift key cusps: D1 Lagna flips every ~2 hours, D9 Navamsa every ~13 minutes, D10 Dashamsha every ~12 minutes, and D60 Shashtiamsha every ~2 minutes. When birth time is rounded, emphasize stable planetary facts over sensitive varga claims."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Research Protocol • Facts vs Interpretation",
            tags = "facts interpretation vedastro libreyotish confounding bias dataset",
            content = "Separate verified astronomical JSON facts (longitudes, nakshatra padas, dasha dates, 337 bindu totals) from classical Shastra commentary. Real birth-time and life-event datasets carry time-rounding, geographic, and survivorship bias—treat classifiers as exploratory research, never deterministic proof."
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • 9 Grahas Dignity & Exaltation",
            tags = "graha sun moon mars mercury jupiter venus saturn rahu ketu exaltation debilitation combustion",
            content = "Q: What are classical BPHS exaltation/debilitation signs and combustion orbs for the Grahas? A: Sun exalts in Aries (deb. Libra); Moon Taurus (deb. Scorpio); Mars Capricorn (deb. Cancer, asta 17°); Mercury Virgo (deb. Pisces, asta 14°/12° Rx); Jupiter Cancer (deb. Capricorn, asta 11°); Venus Pisces (deb. Virgo, asta 10°/8° Rx); Saturn Libra (deb. Aries, asta 15°); Rahu/Ketu follow sign lord dispositors in Parashari whole-sign analysis.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • 27 Nakshatras (Band 1–9)",
            tags = "nakshatra ashwini bharani krittika rohini mrigashira ardra punarvasu pushya ashlesha pada",
            content = "Q: What rulers govern Nakshatras 1–9 in Vimshottari? A: Ashwini (Ketu, Aries), Bharani (Venus, Aries), Krittika (Sun, Aries–Taurus), Rohini (Moon, Taurus), Mrigashira (Mars, Taurus–Gemini), Ardra (Rahu, Gemini), Punarvasu (Jupiter, Gemini–Cancer), Pushya (Saturn, Cancer), Ashlesha (Mercury, Cancer). Each spans 13°20' with 4 padas of 3°20'.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • 27 Nakshatras (Band 10–18)",
            tags = "nakshatra magha phalguni hasta chitra swati vishakha anuradha jyeshtha pada",
            content = "Q: What rulers govern Nakshatras 10–18? A: Magha (Ketu, Leo), Purva Phalguni (Venus, Leo), Uttara Phalguni (Sun, Leo–Virgo), Hasta (Moon, Virgo), Chitra (Mars, Virgo–Libra), Swati (Rahu, Libra), Vishakha (Jupiter, Libra–Scorpio), Anuradha (Saturn, Scorpio), Jyeshtha (Mercury, Scorpio). Nakshatra ruler defines the starting Mahadasha lord.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • 27 Nakshatras (Band 19–27)",
            tags = "nakshatra mula ashadha shravana dhanishta shatabhisha bhadrapada revati pada",
            content = "Q: What rulers govern Nakshatras 19–27? A: Mula (Ketu, Sagittarius), Purva Ashadha (Venus, Sagittarius), Uttara Ashadha (Sun, Sagittarius–Capricorn), Shravana (Moon, Capricorn), Dhanishta (Mars, Capricorn–Aquarius), Shatabhisha (Rahu, Aquarius), Purva Bhadrapada (Jupiter, Aquarius–Pisces), Uttara Bhadrapada (Saturn, Pisces), Revati (Mercury, Pisces). Each pada maps directly to a D9 Navamsa sign.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • Doshas & Classical Bhanga",
            tags = "dosha mangal kuja kala sarpa kemadruma pitra cancellation bhanga",
            content = "Q: How should classical doshas be assessed without fear-mongering? A: Always check cancellations (Bhanga) before interpreting a dosha: Mangal/Kuja Dosha (Mars in 1,2,4,7,8,12) is neutralized by own/exalted sign, Jupiter aspect, or mutual chart matching. Kemadruma Yoga (no planets flanking Moon) is cancelled if planets occupy Kendras from Lagna or Moon. Kala Sarpa checks require verifying strict degree inclusion inside Rahu–Ketu.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "OurNakshatra Core QA • Ephemeris & Ayanamsha Tags",
            tags = "ayanamsha lahiri raman kp tropical whole-sign sripati placidus ephemeris",
            content = "Q: Why tag ayanamsha and chart system on every RAG passage? A: Mixing Western Tropical (0° Aries at vernal equinox) with Vedic Sidereal (Lahiri/Chitrapaksha, ~24° precession shift) corrupts sign lordship, exaltation, and transit interpretation. KP uses Krishnamurti ayanamsha + Placidus cusps; Parashari uses Lahiri + whole-sign Bhavas.",
            sourceDataset = "OurNakshatra Core QA"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Deva Keralam / Chandra Kala Nadi • 150 Nadi Amshas (D150)",
            tags = "nadi amsha d150 deva keralam chandra kala vasudha parameshwari poorva uttara bhaga 12 arcmin",
            content = "Deva Keralam divides every 30° sign into 150 Nadi Amshas of 12 arc-minutes (each split into 6' Poorva & Uttara Bhaga = 300 micro-divisions per sign). Movable (Chara) signs count 1→150 (Vasudha to Parameshwari); Fixed (Sthira) signs count reverse 150→1; Dual (Dwiswabhava) signs begin at 15° as #76→150 and wrap 0°→15° as #1→75.",
            sourceDataset = "Deva Keralam / Nadi Corpus"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Bhrigu Nandi Nadi (R.G. Rao) • Trines, Enclosures & Retrograde",
            tags = "bhrigu nandi nadi bnn rg rao jeeva jupiter karma saturn 1-5-9 trine 2nd 12th retrograde vakri",
            content = "In Bhrigu Nandi Nadi, Jupiter is Jeeva (self/life force) and Saturn is Karma (career/work). Planets in 1-5-9 elemental trines merge as conjunct in ascending degree order; 2nd sign shows future/support and 12th shows past/root. Retrograde (Vakri) planets link backward into the previous sign. Jupiter (12y) and Saturn (30y) transits trigger events.",
            sourceDataset = "Bhrigu Nandi Nadi Corpus"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Nakshatra Nadi • 12-House Event Combinations",
            tags = "nakshatra nadi stellar marriage 2 7 11 career 2 6 10 11 education 4 9 11 travel 3 9 12 property",
            content = "Nakshatra Nadi checks active Dasha/Bhukti Star Lords against canonical house combinations: Marriage = 2-7-11 (obstacles 1-6-10); Salaried Career = 2-6-10-11; Business = 2-7-10-11; Education = 4-9-11; Foreign Travel = 3-9-12; Property = 4-11-12; Wealth = 2-6-11; Vitality/Recovery = 1-5-11.",
            sourceDataset = "Nakshatra Nadi Corpus"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Vaitheeswaran Koil / Agastya Nadi • 16 Kandams & 108 Thumbprints",
            tags = "agastya nadi kandam vaitheeswaran koil shanti diksha aushadha gnana thumbprint shankha chakra padma matsya",
            content = "Traditional palm-leaf Nadi archives index manuscripts by 108 thumbprint categories (Angushta Rekha: Right thumb Surya Nadi for men, Left thumb Chandra Nadi for women; Chakra/whorl, Shankha/conch loop, Padma/arch, Matsya/twin loop). The 16 Kandams span 1–12 life chapters plus Shanti (13, karma parihara), Diksha (14, mantra/raksha), Aushadha (15, Siddha wellness), and Dasa-Bhukti/Gnana (16).",
            sourceDataset = "Agastya Nadi Corpus"
        ),
        KnowledgeChunkEntity(
            domain = "jyotish",
            sourceTitle = "Muhurtha Chintamani • Adi, Madhya, Antya Nadi & Dosha Parihara",
            tags = "nadi dosha adi madhya antya vata pitta kapha ashwini bharani krittika cancellation parihara ashtakoota",
            content = "The 27 Nakshatras map 9-9-9 to Adi (Vata), Madhya (Pitta), and Antya (Kapha) Nadis. Same Nadi triggers Nadi Dosha (0/8 pts), but classical Parihara cancels/restores it if: (1) Same Moon Rashi with different Nakshatras, (2) Same Nakshatra in different Rashis, (3) Same Nakshatra with different Padas, or (4) Same/friendly Moon-sign lordship.",
            sourceDataset = "Muhurtha Chintamani / Nadi Corpus"
        ),

        // === NUMEROLOGY (/kb/numerology/) ===
        KnowledgeChunkEntity(
            domain = "numerology",
            sourceTitle = "Vedic Anka Jyotish • Moolank & Bhagyank",
            tags = "moolank 1 9 3 bhagyank sun mars jupiter leadership",
            content = "Numbers 1 (Sun), 3 (Jupiter), and 9 (Mars) form the dynamic dharmic triad. When paired with balanced effort, they elevate independent leadership, expressive teaching, and principled courage."
        ),
        KnowledgeChunkEntity(
            domain = "numerology",
            sourceTitle = "Vedic Anka Jyotish • Moolank & Bhagyank",
            tags = "moolank 2 6 7 bhagyank moon venus ketu intuition",
            content = "Numbers 2 (Moon), 6 (Venus), and 7 (Ketu) anchor harmony, aesthetics, and reflective discernment. Pairing creative empathy with calm written plans converts subtle intuition into durable harmony."
        ),
        KnowledgeChunkEntity(
            domain = "numerology",
            sourceTitle = "Vedic Anka Jyotish • Moolank & Bhagyank",
            tags = "moolank 4 5 8 bhagyank rahu mercury saturn systems",
            content = "Numbers 4 (Rahu), 5 (Mercury), and 8 (Saturn) govern systems architecture, communication speed, and material endurance. Consistency unlocks their compounding rewards after early tests."
        ),
        KnowledgeChunkEntity(
            domain = "numerology",
            sourceTitle = "Chaldean Anka Shastra • Compound Numbers",
            tags = "chaldean compound name vibration 14 23 32 19 24",
            content = "Chaldean compound totals reflect the outer magnetic frequency of a spoken name. Fortunate compounds such as 19, 23, 24, and 32 favor collaborative openings, graceful persuasion, and creative honor."
        ),
        KnowledgeChunkEntity(
            domain = "numerology",
            sourceTitle = "Lo Shu Grid • Planes & Remedies",
            tags = "loshu grid mental emotional practical plane missing remedy",
            content = "The Lo Shu 3x3 grid reveals elemental density across Mind (4-9-2), Heart (3-5-7), and Earthly Execution (8-1-6). Center digit 5 acts as the stabilizing bridge; missing numbers are harmonized through simple daily habits and mindful environment cues."
        ),

        // === PALMISTRY (/kb/samudrika_palm/) ===
        KnowledgeChunkEntity(
            domain = "palmistry",
            sourceTitle = "Hasta Samudrika • Hand Elements",
            tags = "fire earth air water hand palm ratio element",
            content = "Fire hands (oblong palm, shorter fingers) radiate initiative and inspiration. Earth hands (square palm, shorter fingers) excel at grounded building. Air hands (square palm, longer fingers) synthesize ideas, while Water hands (oblong palm, longer fingers) attune to emotion and artistry."
        ),
        KnowledgeChunkEntity(
            domain = "palmistry",
            sourceTitle = "Hasta Samudrika • Mount Prominence",
            tags = "jupiter saturn sun mercury venus moon mount dominant",
            content = "A prominent Sun (Surya) mount signals creative radiance and recognition through authentic craft. Jupiter strengthens leadership and optimism, Saturn deepens accountability, Mercury sharpens negotiation, Venus expands vitality, and Moon nourishes imagination."
        ),
        KnowledgeChunkEntity(
            domain = "palmistry",
            sourceTitle = "Hasta Samudrika • Major Lines",
            tags = "heart head life fate line break depth curvature",
            content = "Deep unbroken Heart and Head lines signify emotional clarity paired with steady reasoning. A wide Life line embracing Venus indicates robust resilience, while shifts or breaks along the Fate line mark conscious career pivots toward self-authored direction."
        ),

        // === FACE READING (/kb/samudrika_face/) ===
        KnowledgeChunkEntity(
            domain = "face_reading",
            sourceTitle = "Mukh Samudrika • Facial Thirds",
            tags = "upper middle lower thirds forehead nose jaw balanced",
            content = "In Mukh Samudrika, the Upper third (forehead) governs conceptual foresight and early life, the Middle third (eyes and nose) governs executive action and prime career years, and the Lower third (jaw and chin) anchors vitality, recovery, and later stability."
        ),
        KnowledgeChunkEntity(
            domain = "face_reading",
            sourceTitle = "Mukh Samudrika • Symmetry & Proportions",
            tags = "symmetry score eye spacing nose jaw archetype",
            content = "High bilateral facial symmetry reflects harmonious integration between inner temperament and outward expression. Balanced eye spacing favors calm strategic perception, while a well-defined jaw contour supports persistence under prolonged pressure."
        ),
        KnowledgeChunkEntity(
            domain = "face_reading",
            sourceTitle = "Mukh Samudrika • Sacred Marks & Planes",
            tags = "ajna netra hanu mark forehead brow chin",
            content = "Clear space at the Ajna region between the brows correlates with unobstructed mental concentration. A grounded Hanu (chin) paired with steady Netra (eye) alignment reflects a calm negotiator who persuades through composure."
        )
    )
}
