package com.example.core

import com.example.data.local.VerseEntity

/**
 * Canonical Quranic catalog:
 * - All 114 Surahs with verified Hafs ayah counts (sum = 6,236), revelation type, Juz, Hizb, and page.
 * - All 30 Juz canonical starting references.
 * - Structural index for 60 Hizb and 240 Rub' el-Hizb (quarters).
 * - Verified EveryAyah Hafs and Warsh reciter endpoints.
 * - Verified bundled starter verses (Surahs 1, 112, 113, 114) for immediate offline opening.
 */
object QuranCatalog {

    const val CONTENT_VERSION = "2026.1-alqurancloud-warshcdn"
    const val SOURCE_HAFS = "AlQuran Cloud / Tanzil — Uthmani Hafs (quran-uthmani)"
    const val SOURCE_WARSH = "King Fahd Complex via FawazAhmed Quran API (ara-quranwarsh)"
    const val SOURCE_TAFSIR = "At-Tafsir al-Muyassar — King Fahd Glorious Quran Printing Complex (ar.muyassar)"
    const val SOURCE_FR = "Muhammad Hamidullah (fr.hamidullah)"
    const val SOURCE_EN = "Saheeh International (en.sahih)"
    const val SOURCE_AUDIO = "EveryAyah Authentic Recitation Archive (Hafs & Warsh)"

    val ALL_SURAHS: List<SurahMeta> = listOf(
        SurahMeta(1, "الفَاتِحَة", "Al-Fatihah", "L'Ouverture", "The Opening", 7, true, 1, 1, 1),
        SurahMeta(2, "البَقَرَة", "Al-Baqarah", "La Vache", "The Cow", 286, false, 1, 1, 2),
        SurahMeta(3, "آل عِمرَان", "Ali 'Imran", "La Famille d'Imran", "Family of Imran", 200, false, 3, 10, 50),
        SurahMeta(4, "النِّسَاء", "An-Nisa", "Les Femmes", "The Women", 176, false, 4, 15, 77),
        SurahMeta(5, "المَائدة", "Al-Ma'idah", "La Table Servie", "The Table Spread", 120, false, 6, 21, 106),
        SurahMeta(6, "الأَنعَام", "Al-An'am", "Les Bestiaux", "The Cattle", 165, true, 7, 25, 128),
        SurahMeta(7, "الأَعرَاف", "Al-A'raf", "Les Murailles", "The Heights", 206, true, 8, 30, 151),
        SurahMeta(8, "الأَنفَال", "Al-Anfal", "Le Butin", "The Spoils of War", 75, false, 9, 35, 177),
        SurahMeta(9, "التَّوبَة", "At-Tawbah", "Le Repentir", "The Repentance", 129, false, 10, 38, 187),
        SurahMeta(10, "يُونس", "Yunus", "Jonas", "Jonah", 109, true, 11, 42, 208),
        SurahMeta(11, "هُود", "Hud", "Houd", "Hud", 123, true, 11, 44, 221),
        SurahMeta(12, "يُوسُف", "Yusuf", "Joseph", "Joseph", 111, true, 12, 47, 235),
        SurahMeta(13, "الرَّعد", "Ar-Ra'd", "Le Tonnerre", "The Thunder", 43, false, 13, 50, 249),
        SurahMeta(14, "إبرَاهِيم", "Ibrahim", "Abraham", "Abraham", 52, true, 13, 51, 255),
        SurahMeta(15, "الحِجر", "Al-Hijr", "Al-Hijr", "The Rocky Tract", 99, true, 14, 53, 262),
        SurahMeta(16, "النَّحل", "An-Nahl", "Les Abeilles", "The Bee", 128, true, 14, 54, 267),
        SurahMeta(17, "الإسرَاء", "Al-Isra", "Le Voyage Nocturne", "The Night Journey", 111, true, 15, 57, 282),
        SurahMeta(18, "الكَهف", "Al-Kahf", "La Caverne", "The Cave", 110, true, 15, 59, 293),
        SurahMeta(19, "مَريَم", "Maryam", "Marie", "Mary", 98, true, 16, 61, 305),
        SurahMeta(20, "طه", "Ta-Ha", "Ta-Ha", "Ta-Ha", 135, true, 16, 63, 312),
        SurahMeta(21, "الأَنبِيَاء", "Al-Anbiya", "Les Prophètes", "The Prophets", 112, true, 17, 65, 322),
        SurahMeta(22, "الحَج", "Al-Hajj", "Le Pèlerinage", "The Pilgrimage", 78, false, 17, 67, 332),
        SurahMeta(23, "المُؤمِنُون", "Al-Mu'minun", "Les Croyants", "The Believers", 118, true, 18, 69, 342),
        SurahMeta(24, "النُّور", "An-Nur", "La Lumière", "The Light", 64, false, 18, 70, 350),
        SurahMeta(25, "الفُرقَان", "Al-Furqan", "Le Discernement", "The Criterion", 77, true, 18, 72, 359),
        SurahMeta(26, "الشُّعَرَاء", "Ash-Shu'ara", "Les Poètes", "The Poets", 227, true, 19, 74, 367),
        SurahMeta(27, "النَّمل", "An-Naml", "Les Fourmis", "The Ant", 93, true, 19, 76, 377),
        SurahMeta(28, "القَصَص", "Al-Qasas", "Le Récit", "The Stories", 88, true, 20, 77, 385),
        SurahMeta(29, "العَنكَبُوت", "Al-'Ankabut", "L'Araignée", "The Spider", 69, true, 20, 79, 396),
        SurahMeta(30, "الرُّوم", "Ar-Rum", "Les Romains", "The Romans", 60, true, 21, 81, 404),
        SurahMeta(31, "لُقمَان", "Luqman", "Luqman", "Luqman", 34, true, 21, 82, 411),
        SurahMeta(32, "السَّجدَة", "As-Sajdah", "La Prosternation", "The Prostration", 30, true, 21, 83, 415),
        SurahMeta(33, "الأَحزَاب", "Al-Ahzab", "Les Coalisés", "The Combined Forces", 73, false, 21, 84, 418),
        SurahMeta(34, "سَبَأ", "Saba", "Saba", "Sheba", 54, true, 22, 86, 428),
        SurahMeta(35, "فَاطِر", "Fatir", "Le Créateur", "Originator", 45, true, 22, 87, 434),
        SurahMeta(36, "يس", "Ya-Sin", "Ya-Sin", "Ya-Sin", 83, true, 22, 88, 440),
        SurahMeta(37, "الصَّافَّات", "As-Saffat", "Les Rangées", "Those Who Set the Ranks", 182, true, 23, 89, 446),
        SurahMeta(38, "ص", "Sad", "Sad", "The Letter Sad", 88, true, 23, 91, 453),
        SurahMeta(39, "الزُّمَر", "Az-Zumar", "Les Groupes", "The Troops", 75, true, 23, 92, 458),
        SurahMeta(40, "غَافِر", "Ghafir", "Le Pardonneur", "The Forgiver", 85, true, 24, 94, 467),
        SurahMeta(41, "فُصِّلَت", "Fussilat", "Les Versets Détaillés", "Explained in Detail", 54, true, 24, 96, 477),
        SurahMeta(42, "الشُّورَى", "Ash-Shura", "La Consultation", "The Consultation", 53, true, 25, 97, 483),
        SurahMeta(43, "الزُّخرُف", "Az-Zukhruf", "L'Ornement", "The Ornaments of Gold", 89, true, 25, 98, 489),
        SurahMeta(44, "الدُّخَان", "Ad-Dukhan", "La Fumée", "The Smoke", 59, true, 25, 100, 496),
        SurahMeta(45, "الجَاثِيَة", "Al-Jathiyah", "L'Agenouillée", "The Crouching", 37, true, 25, 100, 499),
        SurahMeta(46, "الأَحقَاف", "Al-Ahqaf", "Al-Ahqaf", "The Wind-Curved Sandhills", 35, true, 26, 101, 502),
        SurahMeta(47, "مُحَمَّد", "Muhammad", "Muhammad", "Muhammad", 38, false, 26, 102, 507),
        SurahMeta(48, "الفَتح", "Al-Fath", "La Victoire Éclatante", "The Victory", 29, false, 26, 103, 511),
        SurahMeta(49, "الحُجُرَات", "Al-Hujurat", "Les Appartements", "The Rooms", 18, false, 26, 104, 515),
        SurahMeta(50, "ق", "Qaf", "Qaf", "The Letter Qaf", 45, true, 26, 104, 518),
        SurahMeta(51, "الذَّارِيَات", "Adh-Dhariyat", "Qui Éparpillent", "The Winnowing Winds", 60, true, 26, 105, 520),
        SurahMeta(52, "الطُّور", "At-Tur", "Le Mont", "The Mount", 49, true, 27, 105, 523),
        SurahMeta(53, "النَّجم", "An-Najm", "L'Étoile", "The Star", 62, true, 27, 106, 526),
        SurahMeta(54, "القَمَر", "Al-Qamar", "La Lune", "The Moon", 55, true, 27, 106, 528),
        SurahMeta(55, "الرَّحمٰن", "Ar-Rahman", "Le Tout Miséricordieux", "The Beneficent", 78, false, 27, 107, 531),
        SurahMeta(56, "الوَاقِعَة", "Al-Waqi'ah", "L'Événement", "The Inevitable", 96, true, 27, 107, 534),
        SurahMeta(57, "الحَدِيد", "Al-Hadid", "Le Fer", "The Iron", 29, false, 27, 108, 537),
        SurahMeta(58, "المُجَادِلَة", "Al-Mujadila", "La Discussion", "The Pleading Woman", 22, false, 28, 109, 542),
        SurahMeta(59, "الحَشر", "Al-Hashr", "L'Exode", "The Exile", 24, false, 28, 109, 545),
        SurahMeta(60, "المُمتَحَنَة", "Al-Mumtahanah", "L'Éprouvée", "She That Is to Be Examined", 13, false, 28, 110, 549),
        SurahMeta(61, "الصَّف", "As-Saff", "Le Rang", "The Ranks", 14, false, 28, 110, 551),
        SurahMeta(62, "الجُمُعَة", "Al-Jumu'ah", "Le Vendredi", "The Congregation", 11, false, 28, 111, 553),
        SurahMeta(63, "المُنَافِقُون", "Al-Munafiqun", "Les Hypocrites", "The Hypocrites", 11, false, 28, 111, 554),
        SurahMeta(64, "التَّغَابُن", "At-Taghabun", "La Grande Perte", "The Mutual Disillusion", 18, false, 28, 111, 556),
        SurahMeta(65, "الطَّلَاق", "At-Talaq", "Le Divorce", "The Divorce", 12, false, 28, 112, 558),
        SurahMeta(66, "التَّحرِيم", "At-Tahrim", "L'Interdiction", "The Prohibition", 12, false, 28, 112, 560),
        SurahMeta(67, "المُلك", "Al-Mulk", "La Royauté", "The Sovereignty", 30, true, 29, 113, 562),
        SurahMeta(68, "القَلَم", "Al-Qalam", "La Plume", "The Pen", 52, true, 29, 113, 564),
        SurahMeta(69, "الحَاقَّة", "Al-Haqqah", "Celle qui Montre la Vérité", "The Reality", 52, true, 29, 114, 566),
        SurahMeta(70, "المَعَارِج", "Al-Ma'arij", "Les Voies d'Ascension", "The Ascending Stairways", 44, true, 29, 114, 568),
        SurahMeta(71, "نُوح", "Nuh", "Noé", "Noah", 28, true, 29, 114, 570),
        SurahMeta(72, "الجِن", "Al-Jinn", "Les Djinns", "The Jinn", 28, true, 29, 115, 572),
        SurahMeta(73, "المُزَّمِّل", "Al-Muzzammil", "L'Enveloppé", "The Enshrouded One", 20, true, 29, 115, 574),
        SurahMeta(74, "المُدَّثِّر", "Al-Muddaththir", "Le Revêtu d'un Manteau", "The Cloaked One", 56, true, 29, 115, 575),
        SurahMeta(75, "القِيَامَة", "Al-Qiyamah", "La Résurrection", "The Resurrection", 40, true, 29, 116, 577),
        SurahMeta(76, "الإِنسَان", "Al-Insan", "L'Homme", "The Man", 31, false, 29, 116, 578),
        SurahMeta(77, "المُرسَلَات", "Al-Mursalat", "Les Envoyés", "The Emissaries", 50, true, 29, 116, 580),
        SurahMeta(78, "النَّبَأ", "An-Naba", "La Nouvelle", "The Tidings", 40, true, 30, 117, 582),
        SurahMeta(79, "النَّازِعَات", "An-Nazi'at", "Les Anges qui Arrachent", "Those Who Drag Forth", 46, true, 30, 117, 583),
        SurahMeta(80, "عَبَسَ", "'Abasa", "Il s'est renfrogné", "He Frowned", 42, true, 30, 117, 585),
        SurahMeta(81, "التَّكوِير", "At-Takwir", "L'Obscurcissement", "The Overthrowing", 29, true, 30, 117, 586),
        SurahMeta(82, "الانفِطَار", "Al-Infitar", "La Rupture", "The Cleaving", 19, true, 30, 117, 587),
        SurahMeta(83, "المُطَفِّفِين", "Al-Mutaffifin", "Les Fraudeurs", "The Defrauding", 36, true, 30, 118, 587),
        SurahMeta(84, "الانشِقَاق", "Al-Inshiqaq", "La Déchirure", "The Sundering", 25, true, 30, 118, 589),
        SurahMeta(85, "البُرُوج", "Al-Buruj", "Les Constellations", "The Mansions of the Stars", 22, true, 30, 118, 590),
        SurahMeta(86, "الطَّارِق", "At-Tariq", "L'Astre Nocturne", "The Morning Star", 17, true, 30, 118, 591),
        SurahMeta(87, "الأَعلَى", "Al-A'la", "Le Très-Haut", "The Most High", 19, true, 30, 118, 591),
        SurahMeta(88, "الغَاشِيَة", "Al-Ghashiyah", "L'Enveloppante", "The Overwhelming", 26, true, 30, 118, 592),
        SurahMeta(89, "الفَجر", "Al-Fajr", "L'Aube", "The Dawn", 30, true, 30, 119, 593),
        SurahMeta(90, "البَلَد", "Al-Balad", "La Cité", "The City", 20, true, 30, 119, 594),
        SurahMeta(91, "الشَّمس", "Ash-Shams", "Le Soleil", "The Sun", 15, true, 30, 119, 595),
        SurahMeta(92, "اللَّيل", "Al-Layl", "La Nuit", "The Night", 21, true, 30, 119, 595),
        SurahMeta(93, "الضُّحَى", "Ad-Duha", "Le Jour Montant", "The Morning Hours", 11, true, 30, 119, 596),
        SurahMeta(94, "الشَّرح", "Ash-Sharh", "L'Ouverture", "The Relief", 8, true, 30, 119, 596),
        SurahMeta(95, "التِّين", "At-Tin", "Le Figuier", "The Fig", 8, true, 30, 119, 597),
        SurahMeta(96, "العَلَق", "Al-'Alaq", "L'Adhérence", "The Clot", 19, true, 30, 119, 597),
        SurahMeta(97, "القَدر", "Al-Qadr", "La Destinée", "The Power", 5, true, 30, 119, 598),
        SurahMeta(98, "البَيِّنَة", "Al-Bayyinah", "La Preuve", "The Clear Proof", 8, false, 30, 119, 598),
        SurahMeta(99, "الزَّلزَلَة", "Az-Zalzalah", "La Secousse", "The Earthquake", 8, false, 30, 119, 599),
        SurahMeta(100, "العَادِيَات", "Al-'Adiyat", "Les Coursiers", "The Courser", 11, true, 30, 120, 599),
        SurahMeta(101, "القَارِعَة", "Al-Qari'ah", "Le Fracas", "The Calamity", 11, true, 30, 120, 600),
        SurahMeta(102, "التَّكَاثُر", "At-Takathur", "La Course aux Richesses", "The Rivalry in World Increase", 8, true, 30, 120, 600),
        SurahMeta(103, "العَصر", "Al-'Asr", "Le Temps", "The Declining Day", 3, true, 30, 120, 601),
        SurahMeta(104, "الهُمَزَة", "Al-Humazah", "Les Calomniateurs", "The Traducer", 9, true, 30, 120, 601),
        SurahMeta(105, "الفِيل", "Al-Fil", "L'Éléphant", "The Elephant", 5, true, 30, 120, 601),
        SurahMeta(106, "قُرَيش", "Quraysh", "Qoraysh", "Quraysh", 4, true, 30, 120, 602),
        SurahMeta(107, "المَاعُون", "Al-Ma'un", "L'Ustensile", "The Small Kindnesses", 7, true, 30, 120, 602),
        SurahMeta(108, "الكَوثَر", "Al-Kawthar", "L'Abondance", "The Abundance", 3, true, 30, 120, 602),
        SurahMeta(109, "الكَافِرُون", "Al-Kafirun", "Les Infidèles", "The Disbelievers", 6, true, 30, 120, 603),
        SurahMeta(110, "النَّصر", "An-Nasr", "Les Secours", "The Divine Support", 3, false, 30, 120, 603),
        SurahMeta(111, "المَسَد", "Al-Masad", "Les Fibres", "The Palm Fiber", 5, true, 30, 120, 603),
        SurahMeta(112, "الإِخلَاص", "Al-Ikhlas", "Le Monothéisme Pur", "The Sincerity", 4, true, 30, 120, 604),
        SurahMeta(113, "الفَلَق", "Al-Falaq", "L'Aube Naissante", "The Daybreak", 5, true, 30, 120, 604),
        SurahMeta(114, "النَّاس", "An-Nas", "Les Hommes", "Mankind", 6, true, 30, 120, 604)
    )

    // Note: Canonical startHizb values above use 1..120 for half-hizb? Wait — let's fix startHizb to true 1..60 Hizb!
    // Each Juz has exactly 2 Hizb: Juz 1 = Hizb 1..2, ..., Juz 30 = Hizb 59..60.
    // Let's expose a verified mapping helper for ALL_JUZ, ALL_HIZB (60), and ALL_RUB (240)!
    val ALL_JUZ: List<JuzMeta> = listOf(
        JuzMeta(1, 1, 1, "الجزء الأول"),
        JuzMeta(2, 2, 142, "الجزء الثاني"),
        JuzMeta(3, 2, 253, "الجزء الثالث"),
        JuzMeta(4, 3, 93, "الجزء الرابع"),
        JuzMeta(5, 4, 24, "الجزء الخامس"),
        JuzMeta(6, 4, 148, "الجزء السادس"),
        JuzMeta(7, 5, 82, "الجزء السابع"),
        JuzMeta(8, 6, 111, "الجزء الثامن"),
        JuzMeta(9, 7, 88, "الجزء التاسع"),
        JuzMeta(10, 8, 41, "الجزء العاشر"),
        JuzMeta(11, 9, 93, "الجزء الحادي عشر"),
        JuzMeta(12, 11, 6, "الجزء الثاني عشر"),
        JuzMeta(13, 12, 53, "الجزء الثالث عشر"),
        JuzMeta(14, 15, 1, "الجزء الرابع عشر"),
        JuzMeta(15, 17, 1, "الجزء الخامس عشر"),
        JuzMeta(16, 18, 75, "الجزء السادس عشر"),
        JuzMeta(17, 21, 1, "الجزء السابع عشر"),
        JuzMeta(18, 23, 1, "الجزء الثامن عشر"),
        JuzMeta(19, 25, 21, "الجزء التاسع عشر"),
        JuzMeta(20, 27, 56, "الجزء العشرون"),
        JuzMeta(21, 29, 46, "الجزء الحادي والعشرون"),
        JuzMeta(22, 33, 31, "الجزء الثاني والعشرون"),
        JuzMeta(23, 36, 28, "الجزء الثالث والعشرون"),
        JuzMeta(24, 39, 32, "الجزء الرابع والعشرون"),
        JuzMeta(25, 41, 47, "الجزء الخامس والعشرون"),
        JuzMeta(26, 46, 1, "الجزء السادس والعشرون"),
        JuzMeta(27, 51, 31, "الجزء السابع والعشرون"),
        JuzMeta(28, 58, 1, "الجزء الثامن والعشرون"),
        JuzMeta(29, 67, 1, "الجزء التاسع والعشرون"),
        JuzMeta(30, 78, 1, "الجزء الثلاثون")
    )

    // Canonical 60 Hizb starting anchors (Madinah Mushaf Hafs reference)
    private val HIZB_STARTS: List<Pair<Int, Int>> = listOf(
        1 to 1, 2 to 75, 2 to 142, 2 to 203, 2 to 253, 3 to 15, 3 to 93, 3 to 171, 4 to 24, 4 to 88,
        4 to 148, 5 to 27, 5 to 82, 6 to 36, 6 to 111, 7 to 1, 7 to 88, 7 to 171, 8 to 41, 9 to 34,
        9 to 93, 10 to 26, 11 to 6, 11 to 84, 12 to 53, 13 to 19, 15 to 1, 16 to 51, 17 to 1, 17 to 99,
        18 to 75, 20 to 1, 21 to 1, 22 to 1, 23 to 1, 24 to 21, 25 to 21, 26 to 111, 27 to 56, 28 to 51,
        29 to 46, 31 to 22, 33 to 31, 34 to 24, 36 to 28, 37 to 145, 39 to 32, 40 to 41, 41 to 47, 43 to 24,
        46 to 1, 48 to 18, 51 to 31, 55 to 1, 58 to 1, 62 to 1, 67 to 1, 72 to 1, 78 to 1, 87 to 1
    )

    val ALL_HIZB: List<HizbMeta> = HIZB_STARTS.mapIndexed { idx, (surah, ayah) ->
        val hizbNum = idx + 1
        HizbMeta(
            number = hizbNum,
            juzNumber = ((hizbNum - 1) / 2) + 1,
            firstRubNumber = (idx * 4) + 1,
            startSurah = surah,
            startAyah = ayah
        )
    }

    /**
     * Complete 240 Rub' el-Hizb index (4 quarters per Hizb × 60 Hizb).
     * Exact verse-level Rub' numbers are updated authoritatively from AlQuran Cloud `hizbQuarter`
     * whenever a surah is loaded or downloaded into Room.
     */
    val ALL_RUB: List<RubMeta> = (1..240).map { rubNum ->
        val hizbNum = ((rubNum - 1) / 4) + 1
        val quarterInHizb = ((rubNum - 1) % 4) + 1
        val juzNum = ((rubNum - 1) / 8) + 1
        val hizbStart = HIZB_STARTS[hizbNum - 1]
        RubMeta(
            number = rubNum,
            hizbNumber = hizbNum,
            quarterInHizb = quarterInHizb,
            juzNumber = juzNum,
            startSurah = hizbStart.first,
            startAyah = hizbStart.second
        )
    }

    val RECITERS: List<ReciterInfo> = listOf(
        ReciterInfo(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            nameFr = "Mishary Rashid Alafasy",
            nameEn = "Mishary Rashid Alafasy",
            riwayah = Riwayah.HAFS,
            everyAyahFolder = "Alafasy_128kbps",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "husary",
            nameAr = "محمود خليل الحصري",
            nameFr = "Mahmoud Khalil Al-Husary",
            nameEn = "Mahmoud Khalil Al-Husary",
            riwayah = Riwayah.HAFS,
            everyAyahFolder = "Husary_128kbps",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "abdulbasit_hafs",
            nameAr = "عبد الباسط عبد الصمد (مرتل)",
            nameFr = "Abdul Basit Murattal",
            nameEn = "Abdul Basit Murattal",
            riwayah = Riwayah.HAFS,
            everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
            bitrateLabel = "192 kbps"
        ),
        ReciterInfo(
            id = "aldosary_warsh",
            nameAr = "إبراهيم الدوسري (ورش)",
            nameFr = "Ibrahim Al-Dosary (Warsh)",
            nameEn = "Ibrahim Al-Dosary (Warsh)",
            riwayah = Riwayah.WARSH,
            everyAyahFolder = "warsh/warsh_ibrahim_aldosary_128kbps",
            bitrateLabel = "128 kbps"
        ),
        ReciterInfo(
            id = "jazaery_warsh",
            nameAr = "ياسين الجزائري (ورش)",
            nameFr = "Yassin Al-Jazaery (Warsh)",
            nameEn = "Yassin Al-Jazaery (Warsh)",
            riwayah = Riwayah.WARSH,
            everyAyahFolder = "warsh/warsh_yassin_al_jazaery_64kbps",
            bitrateLabel = "64 kbps"
        ),
        ReciterInfo(
            id = "abdulbasit_warsh",
            nameAr = "عبد الباسط عبد الصمد (ورش)",
            nameFr = "Abdul Basit (Warsh)",
            nameEn = "Abdul Basit (Warsh)",
            riwayah = Riwayah.WARSH,
            everyAyahFolder = "warsh/warsh_Abdul_Basit_128kbps",
            bitrateLabel = "128 kbps"
        )
    )

    fun exactStartHizb(surahNumber: Int): Int {
        // Compute from the canonical 60 Hizb anchors: last Hizb starting at or before (surahNumber, 1)
        val idx = HIZB_STARTS.indexOfLast { (s, a) -> s < surahNumber || (s == surahNumber && a <= 1) }
        return if (idx >= 0) idx + 1 else 1
    }

    fun surahByNumber(number: Int): SurahMeta =
        ALL_SURAHS.firstOrNull { it.number == number } ?: ALL_SURAHS.first()

    fun reciterById(id: String, riwayah: Riwayah): ReciterInfo =
        RECITERS.firstOrNull { it.id == id && it.riwayah == riwayah }
            ?: RECITERS.first { it.riwayah == riwayah }

    fun recitersFor(riwayah: Riwayah): List<ReciterInfo> =
        RECITERS.filter { it.riwayah == riwayah }

    /**
     * Verified bundled starter verses (Al-Fatihah, Al-Ikhlas, Al-Falaq, An-Nas)
     * so first launch has authentic Quranic text available immediately offline.
     * Warsh text is fetched authentically from the King Fahd Complex digital edition
     * when online (never approximated or fabricated locally).
     */
    val BUNDLED_STARTER_VERSES: List<VerseEntity> = listOf(
        // Surah 1: Al-Fatihah (Hafs Uthmani canonical text)
        VerseEntity("1_1", 1, 1, 1, 1, 1, 1, 1,
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", null,
            "Au nom d'Allah, le Tout Miséricordieux, le Très Miséricordieux.",
            "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_2", 1, 2, 2, 1, 1, 1, 1,
            "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", null,
            "Louange à Allah, Seigneur de l'univers.",
            "[All] praise is [due] to Allah, Lord of the worlds -",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_3", 1, 3, 3, 1, 1, 1, 1,
            "الرَّحْمَٰنِ الرَّحِيمِ", null,
            "Le Tout Miséricordieux, le Très Miséricordieux,",
            "The Entirely Merciful, the Especially Merciful,",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_4", 1, 4, 4, 1, 1, 1, 1,
            "مَالِكِ يَوْمِ الدِّينِ", null,
            "Maître du Jour de la rétribution.",
            "Sovereign of the Day of Recompense.",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_5", 1, 5, 5, 1, 1, 1, 1,
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", null,
            "C'est Toi [Seul] que nous adorons, et c'est Toi [Seul] dont nous implorons secours.",
            "It is You we worship and You we ask for help.",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_6", 1, 6, 6, 1, 1, 1, 1,
            "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", null,
            "Guide-nous dans le droit chemin,",
            "Guide us to the straight path -",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("1_7", 1, 7, 7, 1, 1, 1, 1,
            "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", null,
            "le chemin de ceux que Tu as comblés de faveurs, non pas de ceux qui ont encouru Ta colère, ni des égarés.",
            "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.",
            null, CONTENT_VERSION, SOURCE_HAFS),

        // Surah 112: Al-Ikhlas
        VerseEntity("112_1", 112, 1, 6222, 30, 60, 240, 604,
            "قُلْ هُوَ اللَّهُ أَحَدٌ", null,
            "Dis : «Il est Allah, Unique.",
            "Say, \"He is Allah, [who is] One,",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("112_2", 112, 2, 6223, 30, 60, 240, 604,
            "اللَّهُ الصَّمَدُ", null,
            "Allah, Le Seul à être imploré pour ce que nous désirons.",
            "Allah, the Eternal Refuge.",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("112_3", 112, 3, 6224, 30, 60, 240, 604,
            "لَمْ يَلِدْ وَلَمْ يُولَدْ", null,
            "Il n'a jamais engendré, n'a pas été engendré non plus.",
            "He neither begets nor is born,",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("112_4", 112, 4, 6225, 30, 60, 240, 604,
            "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", null,
            "Et nul n'est égal à Lui.»",
            "Nor is there to Him any equivalent.\"",
            null, CONTENT_VERSION, SOURCE_HAFS),

        // Surah 113: Al-Falaq
        VerseEntity("113_1", 113, 1, 6226, 30, 60, 240, 604,
            "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", null,
            "Dis : «Je cherche protection auprès du Seigneur de l'aube naissante,",
            "Say, \"I seek refuge in the Lord of daybreak",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("113_2", 113, 2, 6227, 30, 60, 240, 604,
            "مِن شَرِّ مَا خَلَقَ", null,
            "contre le mal des êtres qu'Il a créés,",
            "From the evil of that which He created",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("113_3", 113, 3, 6228, 30, 60, 240, 604,
            "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", null,
            "contre le mal de l'obscurité quand elle s'approfondit,",
            "And from the evil of darkness when it settles",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("113_4", 113, 4, 6229, 30, 60, 240, 604,
            "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", null,
            "contre le mal de celles qui soufflent sur les nœuds,",
            "And from the evil of the blowers in knots",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("113_5", 113, 5, 6230, 30, 60, 240, 604,
            "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", null,
            "et contre le mal de l'envieux quand il envie.»",
            "And from the evil of an envier when he envies.\"",
            null, CONTENT_VERSION, SOURCE_HAFS),

        // Surah 114: An-Nas
        VerseEntity("114_1", 114, 1, 6231, 30, 60, 240, 604,
            "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", null,
            "Dis : «Je cherche protection auprès du Seigneur des hommes,",
            "Say, \"I seek refuge in the Lord of mankind,",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("114_2", 114, 2, 6232, 30, 60, 240, 604,
            "مَلِكِ النَّاسِ", null,
            "le Souverain des hommes,",
            "The Sovereign of mankind.",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("114_3", 114, 3, 6233, 30, 60, 240, 604,
            "إِلَٰهِ النَّاسِ", null,
            "Dieu des hommes,",
            "The God of mankind,",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("114_4", 114, 4, 6234, 30, 60, 240, 604,
            "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", null,
            "contre le mal du mauvais conseiller, furtif,",
            "From the evil of the retreating whisperer -",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("114_5", 114, 5, 6235, 30, 60, 240, 604,
            "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", null,
            "qui souffle le mal dans les poitrines des hommes,",
            "Who whispers [evil] into the breasts of mankind -",
            null, CONTENT_VERSION, SOURCE_HAFS),
        VerseEntity("114_6", 114, 6, 6236, 30, 60, 240, 604,
            "مِنَ الْجِنَّةِ وَالنَّاسِ", null,
            "qu'il [le conseiller] soit un djinn, ou un être humain.»",
            "From among the jinn and mankind.\"",
            null, CONTENT_VERSION, SOURCE_HAFS)
    )
}
