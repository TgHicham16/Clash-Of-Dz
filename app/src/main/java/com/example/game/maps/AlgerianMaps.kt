package com.example.game.maps

import com.example.game.model.DefenseSlot
import com.example.game.model.LandmarkKind
import com.example.game.model.MapConfig
import com.example.game.model.MapLandmark
import com.example.game.model.Point2D

object AlgerianMaps {
    val casbah = MapConfig(
        id = "casbah",
        nameAr = "أزقة القصبة",
        regionAr = "الجزائر العاصمة",
        subtitleAr = "طريق ملتوي بين البيوت البيضاء والأبواب الزرقاء وصولاً إلى قصر الداي",
        modifierBadgeAr = "توازن كلاسيكي",
        durationSec = 85f,
        enemySpeedMultiplier = 1.0f,
        enemyHpMultiplier = 1.6f,
        groundWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.50f, 0.16f),
            Point2D(0.20f, 0.22f),
            Point2D(0.20f, 0.42f),
            Point2D(0.78f, 0.48f),
            Point2D(0.78f, 0.68f),
            Point2D(0.50f, 0.74f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.42f, 0.45f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.36f, 0.31f)),
            DefenseSlot(1, Point2D(0.66f, 0.27f)),
            DefenseSlot(2, Point2D(0.48f, 0.37f)),
            DefenseSlot(3, Point2D(0.30f, 0.59f)),
            DefenseSlot(4, Point2D(0.57f, 0.59f)),
            DefenseSlot(5, Point2D(0.24f, 0.78f)),
            DefenseSlot(6, Point2D(0.76f, 0.81f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.11f, 0.10f), LandmarkKind.CASBAH_HOUSE, 1.0f),
            MapLandmark(Point2D(0.86f, 0.13f), LandmarkKind.CASBAH_HOUSE, 1.1f),
            MapLandmark(Point2D(0.89f, 0.36f), LandmarkKind.BLUE_ARCH_GATE, 0.95f),
            MapLandmark(Point2D(0.10f, 0.54f), LandmarkKind.CASBAH_HOUSE, 1.05f),
            MapLandmark(Point2D(0.11f, 0.84f), LandmarkKind.BLUE_ARCH_GATE, 0.9f),
            MapLandmark(Point2D(0.89f, 0.86f), LandmarkKind.CASBAH_HOUSE, 0.95f)
        ),
        unlockStarsRequired = 0,
        baseRewardGold = 120,
        baseRewardGems = 15
    )

    val constantine = MapConfig(
        id = "constantine",
        nameAr = "جسور قسنطينة",
        regionAr = "قسنطينة • مدينة الجسور",
        subtitleAr = "مسار يلتف فوق وادي الرمال الصخري ويعبر الجسر المعلّق نحو القلعة",
        modifierBadgeAr = "موجات طائرة مكثفة",
        durationSec = 95f,
        enemySpeedMultiplier = 1.04f,
        enemyHpMultiplier = 1.5f,
        groundWaypoints = listOf(
            Point2D(0.22f, 0.04f),
            Point2D(0.22f, 0.24f),
            Point2D(0.76f, 0.24f),
            Point2D(0.76f, 0.50f),
            Point2D(0.24f, 0.50f),
            Point2D(0.24f, 0.72f),
            Point2D(0.50f, 0.76f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.52f, 0.04f),
            Point2D(0.50f, 0.48f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.46f, 0.13f)),
            DefenseSlot(1, Point2D(0.49f, 0.37f)),
            DefenseSlot(2, Point2D(0.88f, 0.37f)),
            DefenseSlot(3, Point2D(0.11f, 0.38f)),
            DefenseSlot(4, Point2D(0.52f, 0.62f)),
            DefenseSlot(5, Point2D(0.78f, 0.69f)),
            DefenseSlot(6, Point2D(0.24f, 0.84f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.50f, 0.24f), LandmarkKind.SUSPENSION_BRIDGE, 1.15f),
            MapLandmark(Point2D(0.50f, 0.50f), LandmarkKind.SUSPENSION_BRIDGE, 1.15f),
            MapLandmark(Point2D(0.84f, 0.12f), LandmarkKind.CANYON_ROCK, 1.1f),
            MapLandmark(Point2D(0.11f, 0.64f), LandmarkKind.CANYON_ROCK, 1.0f),
            MapLandmark(Point2D(0.86f, 0.84f), LandmarkKind.CANYON_ROCK, 1.0f)
        ),
        unlockStarsRequired = 1,
        baseRewardGold = 150,
        baseRewardGems = 20
    )

    val timgad = MapConfig(
        id = "timgad",
        nameAr = "قصر تيمقاد",
        regionAr = "باتنة • الأوراس",
        subtitleAr = "طريق بين الأعمدة الرومانية والرمال الذهبية مع مدرّعين أشداء",
        modifierBadgeAr = "دروع أقوى +14%",
        durationSec = 100f,
        enemySpeedMultiplier = 1.03f,
        enemyHpMultiplier = 2.2f,
        groundWaypoints = listOf(
            Point2D(0.78f, 0.04f),
            Point2D(0.78f, 0.20f),
            Point2D(0.22f, 0.20f),
            Point2D(0.22f, 0.44f),
            Point2D(0.76f, 0.44f),
            Point2D(0.76f, 0.68f),
            Point2D(0.50f, 0.72f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.78f, 0.04f),
            Point2D(0.60f, 0.46f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.50f, 0.11f)),
            DefenseSlot(1, Point2D(0.50f, 0.32f)),
            DefenseSlot(2, Point2D(0.87f, 0.32f)),
            DefenseSlot(3, Point2D(0.48f, 0.56f)),
            DefenseSlot(4, Point2D(0.15f, 0.58f)),
            DefenseSlot(5, Point2D(0.26f, 0.76f)),
            DefenseSlot(6, Point2D(0.76f, 0.81f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.14f, 0.11f), LandmarkKind.ROMAN_COLUMN, 1.05f),
            MapLandmark(Point2D(0.32f, 0.32f), LandmarkKind.ROMAN_COLUMN, 0.95f),
            MapLandmark(Point2D(0.68f, 0.32f), LandmarkKind.ROMAN_COLUMN, 0.95f),
            MapLandmark(Point2D(0.28f, 0.56f), LandmarkKind.ROMAN_COLUMN, 1.0f),
            MapLandmark(Point2D(0.89f, 0.62f), LandmarkKind.ROMAN_COLUMN, 1.05f)
        ),
        unlockStarsRequired = 3,
        baseRewardGold = 180,
        baseRewardGems = 25
    )

    val tassili = MapConfig(
        id = "tassili",
        nameAr = "واحة الطاسيلي",
        regionAr = "تغيت • الصحراء الجزائرية",
        subtitleAr = "كثبان رملية ذهبية ونخيل وقصر طيني حيث تندفع القوافل بسرعة أكبر",
        modifierBadgeAr = "سرعة الأعداء +15%",
        durationSec = 100f,
        enemySpeedMultiplier = 1.15f,
        enemyHpMultiplier = 2.7f,
        groundWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.78f, 0.18f),
            Point2D(0.22f, 0.35f),
            Point2D(0.76f, 0.54f),
            Point2D(0.28f, 0.70f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.54f, 0.45f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.28f, 0.16f)),
            DefenseSlot(1, Point2D(0.56f, 0.28f)),
            DefenseSlot(2, Point2D(0.84f, 0.36f)),
            DefenseSlot(3, Point2D(0.45f, 0.48f)),
            DefenseSlot(4, Point2D(0.16f, 0.54f)),
            DefenseSlot(5, Point2D(0.58f, 0.69f)),
            DefenseSlot(6, Point2D(0.78f, 0.80f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.14f, 0.11f), LandmarkKind.PALM_TREE, 1.1f),
            MapLandmark(Point2D(0.88f, 0.12f), LandmarkKind.SAND_DUNE, 1.1f),
            MapLandmark(Point2D(0.11f, 0.34f), LandmarkKind.SAND_DUNE, 1.0f),
            MapLandmark(Point2D(0.88f, 0.56f), LandmarkKind.PALM_TREE, 1.05f),
            MapLandmark(Point2D(0.15f, 0.80f), LandmarkKind.PALM_TREE, 1.0f)
        ),
        unlockStarsRequired = 5,
        baseRewardGold = 210,
        baseRewardGems = 30
    )

    val djurdjura = MapConfig(
        id = "djurdjura",
        nameAr = "جبال جرجرة الثلجية",
        regionAr = "القبائل • القمم البيضاء",
        subtitleAr = "طريق متعرج وسط الثلوج ومنازل القرميد وأشجار الأرز الأطلسي",
        modifierBadgeAr = "تحدي الزعماء +22%",
        durationSec = 110f,
        enemySpeedMultiplier = 1.08f,
        enemyHpMultiplier = 3.0f,
        groundWaypoints = listOf(
            Point2D(0.26f, 0.04f),
            Point2D(0.74f, 0.16f),
            Point2D(0.74f, 0.32f),
            Point2D(0.24f, 0.42f),
            Point2D(0.24f, 0.58f),
            Point2D(0.74f, 0.66f),
            Point2D(0.50f, 0.77f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.26f, 0.04f),
            Point2D(0.50f, 0.44f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.46f, 0.22f)),
            DefenseSlot(1, Point2D(0.16f, 0.27f)),
            DefenseSlot(2, Point2D(0.52f, 0.45f)),
            DefenseSlot(3, Point2D(0.86f, 0.48f)),
            DefenseSlot(4, Point2D(0.46f, 0.64f)),
            DefenseSlot(5, Point2D(0.22f, 0.76f)),
            DefenseSlot(6, Point2D(0.78f, 0.81f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.86f, 0.10f), LandmarkKind.PINE_TREE, 1.1f),
            MapLandmark(Point2D(0.12f, 0.12f), LandmarkKind.KABYLE_HOUSE, 1.0f),
            MapLandmark(Point2D(0.88f, 0.28f), LandmarkKind.PINE_TREE, 1.0f),
            MapLandmark(Point2D(0.10f, 0.50f), LandmarkKind.PINE_TREE, 1.1f),
            MapLandmark(Point2D(0.87f, 0.68f), LandmarkKind.KABYLE_HOUSE, 1.0f)
        ),
        unlockStarsRequired = 7,
        baseRewardGold = 250,
        baseRewardGems = 40
    )

    val endlessCitadel = MapConfig(
        id = "endless",
        nameAr = "قلعة الصمود اللانهائي",
        regionAr = "التحدي العالمي • موجات بلا توقف",
        subtitleAr = "دافع عن القلعة ضد موجات متصاعدة وسجّل أعلى موجة عالمياً",
        modifierBadgeAr = "موجات لا نهائية • زعيم كل 3 موجات",
        durationSec = 9999f,
        enemySpeedMultiplier = 1.04f,
        enemyHpMultiplier = 1.45f,
        groundWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.22f, 0.16f),
            Point2D(0.22f, 0.36f),
            Point2D(0.78f, 0.42f),
            Point2D(0.78f, 0.62f),
            Point2D(0.26f, 0.70f),
            Point2D(0.50f, 0.78f),
            Point2D(0.50f, 0.87f)
        ),
        airWaypoints = listOf(
            Point2D(0.50f, 0.04f),
            Point2D(0.46f, 0.46f),
            Point2D(0.50f, 0.87f)
        ),
        castlePosition = Point2D(0.50f, 0.89f),
        slots = listOf(
            DefenseSlot(0, Point2D(0.52f, 0.24f)),
            DefenseSlot(1, Point2D(0.38f, 0.30f)),
            DefenseSlot(2, Point2D(0.68f, 0.28f)),
            DefenseSlot(3, Point2D(0.44f, 0.52f)),
            DefenseSlot(4, Point2D(0.16f, 0.54f)),
            DefenseSlot(5, Point2D(0.62f, 0.69f)),
            DefenseSlot(6, Point2D(0.76f, 0.80f))
        ),
        landmarks = listOf(
            MapLandmark(Point2D(0.12f, 0.10f), LandmarkKind.CASBAH_HOUSE, 1.0f),
            MapLandmark(Point2D(0.87f, 0.12f), LandmarkKind.ROMAN_COLUMN, 1.05f),
            MapLandmark(Point2D(0.89f, 0.36f), LandmarkKind.PALM_TREE, 1.0f),
            MapLandmark(Point2D(0.11f, 0.72f), LandmarkKind.BLUE_ARCH_GATE, 0.95f),
            MapLandmark(Point2D(0.89f, 0.78f), LandmarkKind.PINE_TREE, 1.0f)
        ),
        unlockStarsRequired = 0,
        baseRewardGold = 90,
        baseRewardGems = 10,
        isEndless = true
    )

    val all: List<MapConfig> = listOf(casbah, constantine, timgad, tassili, djurdjura)

    fun byId(id: String): MapConfig = if (id == "endless") endlessCitadel else (all.firstOrNull { it.id == id } ?: casbah)
}
