package com.example.data

import com.example.i18n.AppLanguage

/**
 * Authentic Algerian Heritage Lore entry unlocked alongside each campaign arena.
 * Introduces global players to Algeria's UNESCO sites & history while awarding +10 Gems on discovery.
 */
data class HeritageCodexEntry(
    val id: String,
    val mapId: String,
    val unlockStarsRequired: Int,
    val rewardGems: Int = 10,
    val eraBadge: String,
    val titleEn: String,
    val titleFr: String,
    val titleAr: String,
    val titleEs: String,
    val storyEn: String,
    val storyFr: String,
    val storyAr: String,
    val storyEs: String
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> titleEn
        AppLanguage.FR -> titleFr
        AppLanguage.AR -> titleAr
        AppLanguage.ES -> titleEs
    }

    fun story(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> storyEn
        AppLanguage.FR -> storyFr
        AppLanguage.AR -> storyAr
        AppLanguage.ES -> storyEs
    }
}

object HeritageCodexCatalog {
    val entries: List<HeritageCodexEntry> = listOf(
        HeritageCodexEntry(
            id = "codex_casbah",
            mapId = "casbah",
            unlockStarsRequired = 0,
            eraBadge = "UNESCO 1992",
            titleEn = "The Casbah of Algiers",
            titleFr = "La Casbah d'Alger",
            titleAr = "قصبة الجزائر العتيقة",
            titleEs = "La Casbah de Argel",
            storyEn = "Rising like a whitewashed amphitheater above the Mediterranean, the Casbah is a labyrinth of winding alleys, cedarwood doors, and centuries-old palaces built to defend Algiers from sea invasions.",
            storyFr = "Tel un amphithéâtre blanc face à la Méditerranée, la Casbah est un labyrinthe de ruelles sinueuses, de portes en cèdre et de palais historiques conçus pour défendre Alger.",
            storyAr = "تتربع القصبة كمدرج أبيض مطلّ على البحر المتوسط؛ متاهة معمارية من الأزقة المتعرجة والأبواب الزرقاء والقصور العثمانية التي صُمّمت تاريخياً لتكون حصناً منيعاً لمدينة الجزائر.",
            storyEs = "Alzada como un anfiteatro blanco sobre el Mediterráneo, la Casbah es un laberinto de callejuelas, puertas de cedro y palacios históricos construidos para proteger Argel."
        ),
        HeritageCodexEntry(
            id = "codex_constantine",
            mapId = "constantine",
            unlockStarsRequired = 1,
            eraBadge = "Ancient Cirta",
            titleEn = "Bridges of Constantine",
            titleFr = "Les Ponts de Constantine",
            titleAr = "جسور قسنطينة المعلّقة",
            titleEs = "Puentes de Constantina",
            storyEn = "Known in antiquity as Cirta—capital of Numidia—Constantine sits dramatically atop a sheer limestone plateau carved by the Rhumel Gorge, linked across dizzying cliffs by iconic suspension bridges.",
            storyFr = "Connue jadis sous le nom de Cirta, capitale de la Numidie, Constantine domine les gorges vertigineuses du Rhumel, reliées par ses célèbres ponts suspendus.",
            storyAr = "عُرفت قديماً باسم «سيرتا» عاصمة مملكة نوميديا، وتقوم فوق صخرة كلسية شاهقة يشقها وادي الرمال، وتربط ضفافها جسور معلّقة مذهلة جعلتها تُلقّب بمدينة الجسور.",
            storyEs = "Conocida en la antigüedad como Cirta, capital de Numidia, Constantina se alza sobre un abismo tallado por el río Rhumel, unido por legendarios puentes colgantes."
        ),
        HeritageCodexEntry(
            id = "codex_timgad",
            mapId = "timgad",
            unlockStarsRequired = 3,
            eraBadge = "100 AD • UNESCO",
            titleEn = "Thamugadi (Timgad)",
            titleFr = "Timgad la Romaine",
            titleAr = "مدينة تيمقاد الأثرية",
            titleEs = "Ruinas de Timgad",
            storyEn = "Founded in 100 AD in the Aurès foothills, Timgad is one of the best-preserved Roman grid cities in the world, famous for Trajan's Arch, its grand stone theater, and the world's oldest surviving public library.",
            storyFr = "Fondée en l'an 100 dans les Aurès, Timgad est l'une des cités romaines les mieux préservées au monde, célèbre pour l'Arc de Trajan, son théâtre et son antique bibliothèque.",
            storyAr = "أُسّست عام 100 ميلادي عند سفوح الأوراس بباتنة، وتُعد من أكمل المدن الأثرية المخططة في العالم؛ تشتهر بقوس تراجان ومسرحها الضخم ومكتبتها العامة التاريخية.",
            storyEs = "Fundada en el año 100 d. C. en los Montes Aurés, Timgad es una de las ciudades romanas mejor conservadas del mundo, famosa por el Arco de Trajano y su antigua biblioteca."
        ),
        HeritageCodexEntry(
            id = "codex_tassili",
            mapId = "tassili",
            unlockStarsRequired = 5,
            eraBadge = "8,000 BC • UNESCO",
            titleEn = "Tassili n'Ajjer Oasis",
            titleFr = "Plateau du Tassili n'Ajjer",
            titleAr = "طاسيلي ناجر • متحف الصحراء",
            titleEs = "Tassili n'Ajjer",
            storyEn = "Deep in the Algerian Sahara, Tassili n'Ajjer is a vast open-air museum of sculpted sandstone arches and over 15,000 prehistoric rock paintings depicting a lush green Sahara 10,000 years ago.",
            storyFr = "Au cœur du Sahara algérien, le Tassili n'Ajjer est un immense musée à ciel ouvert abritant plus de 15 000 peintures rupestres témoignant d'un Sahara verdoyant il y a 10 000 ans.",
            storyAr = "في قلب الصحراء الجزائرية، يشكّل الطاسيلي أكبر متحف مفتوح في العالم بأقواسه الصخرية وأكثر من 15 ألف نقش ورسوم صخرية توثق حياة الصحراء الخضراء قبل 10 آلاف عام.",
            storyEs = "En el corazón del Sahara argelino, Tassili n'Ajjer es un museo al aire libre con más de 15.000 pinturas rupestres que muestran un Sahara verde hace 10.000 años."
        ),
        HeritageCodexEntry(
            id = "codex_djurdjura",
            mapId = "djurdjura",
            unlockStarsRequired = 7,
            eraBadge = "Atlas Peaks",
            titleEn = "Snowy Peaks of Djurdjura",
            titleFr = "Sommets du Djurdjura",
            titleAr = "قمم جرجرة الشامخة",
            titleEs = "Cumbres de Djurdjura",
            storyEn = "Crowned by Lalla Khedidja at 2,308 meters, the Djurdjura massif shelters ancient Atlas cedars, stone-and-terracotta Kabyle hilltop villages, and a proud legacy of highland resilience.",
            storyFr = "Dominé par Lalla Khedidja à 2 308 mètres, le massif du Djurdjura abrite des cèdres millénaires de l'Atlas, des villages kabyles perchés et une longue histoire de résistance.",
            storyAr = "تتوجها قمة «لالة خديجة» على ارتفاع 2308 أمتار، وتحتضن جبال جرجرة غابات الأرز الأطلسي العريق وقرى القرميد الشامخة التي مثلت عبر التاريخ رمزاً للصمود.",
            storyEs = "Coronada por Lalla Khedidja a 2.308 metros, la cordillera de Djurdjura alberga cedros milenarios del Atlas, aldeas tradicionales y una historia legendaria de resistencia."
        )
    )

    @Suppress("unused")
    val validIds: Set<String> = entries.map { it.id }.toSet()
}

/**
 * Upgradeable Algerian Heritage Hero: Jugurtha, the Numidian Cavalry Commander.
 * Provides passive tower inspiration bonus (+4% per level) + active Numidian Cavalry Charge ultimate.
 */
object NumidianHeroConfig {
    const val MAX_LEVEL = 5

    fun upgradeGoldCost(currentLevel: Int): Long = (currentLevel.coerceIn(1, MAX_LEVEL) * 160L)

    fun passiveTowerBonusPercent(level: Int): Int = ((level.coerceIn(1, MAX_LEVEL) - 1) * 4)

    fun chargeDamage(level: Int): Float = 175f + (level.coerceIn(1, MAX_LEVEL) * 45f)

    fun castleHealPercent(level: Int): Int = 10 + (level.coerceIn(1, MAX_LEVEL) * 3)

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "Jugurtha • Numidian Knight"
        AppLanguage.FR -> "Jugurtha • Chevalier Numide"
        AppLanguage.AR -> "يوغرطة • الفارس النوميدي"
        AppLanguage.ES -> "Yugurta • Caballero Númida"
    }

    @Suppress("unused")
    fun subtitle(lang: AppLanguage, level: Int): String {
        val bonus = passiveTowerBonusPercent(level)
        val heal = castleHealPercent(level)
        return when (lang) {
            AppLanguage.EN -> "+$bonus% Tower Aura • Cavalry Charge heals Castle +$heal%"
            AppLanguage.FR -> "Aura +$bonus% Tours • Charge soigne la citadelle +$heal%"
            AppLanguage.AR -> "هالة أبراج +$bonus% • غارة الفرسان ترمم القلعة +$heal%"
            AppLanguage.ES -> "Aura +$bonus% Torres • Carga sana la fortaleza +$heal%"
        }
    }
}
