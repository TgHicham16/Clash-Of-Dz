package com.example.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.game.model.DefenseType
import com.example.game.model.UltimateSkillType
import java.util.Locale

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    EN("en", "English", false),
    FR("fr", "Français", false),
    AR("ar", "العربية", true),
    ES("es", "Español", false);

    companion object {
        private val FRANCOPHONE_COUNTRIES = setOf(
            "FR", "BE", "CH", "LU", "MC", "SN", "CI", "CM", "ML", "BF", "NE", "TG", "BJ", "GA", "CG", "CD", "MG", "HT", "RE"
        )
        private val ARAB_COUNTRIES = setOf(
            "DZ", "MA", "TN", "EG", "SA", "AE", "QA", "KW", "BH", "OM", "JO", "LB", "IQ", "LY", "SD", "YE", "SY", "PS", "MR"
        )
        private val HISPANOPHONE_COUNTRIES = setOf(
            "ES", "MX", "AR", "CO", "PE", "CL", "VE", "EC", "GT", "CU", "BO", "DO", "HN", "PY", "SV", "NI", "CR", "PA", "UY"
        )

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN

        /**
         * Detects the player's language from device locale & country, defaulting to English (EN).
         * E.g. France -> FR, Spain/LatAm -> ES, Algeria/Arab countries -> AR, others -> EN.
         */
        fun detectFromDeviceLocale(locale: Locale = Locale.getDefault()): AppLanguage {
            val lang = locale.language.lowercase(Locale.US)
            when {
                lang.startsWith("fr") -> return FR
                lang.startsWith("ar") -> return AR
                lang.startsWith("es") -> return ES
                lang.startsWith("en") -> return EN
            }
            val country = locale.country.uppercase(Locale.US)
            return when {
                country in FRANCOPHONE_COUNTRIES -> FR
                country in ARAB_COUNTRIES -> AR
                country in HISPANOPHONE_COUNTRIES -> ES
                else -> EN
            }
        }
    }
}

@Immutable
data class AppStrings(
    val language: AppLanguage,
    // Auth & Welcome
    val tagline: String,
    val featureDefenses: String,
    val featureMaps: String,
    val featureCloudEncrypted: String,
    val signInGoogle: String,
    val signInPhone: String,
    val enterPhoneNumberTitle: String,
    val phoneNumberHint: String,
    val submitPhoneAuth: String,
    val cancel: String,
    val cloudSyncEncryptedNote: String,
    val loadingCastle: String,
    val cloudErrorTitle: String,
    val retrySignIn: String,
    val languageLabel: String,
    // Navigation
    val navMaps: String,
    val navMissions: String,
    val navShop: String,
    val navProfile: String,
    // Maps screen
    val welcomeCommander: (String) -> String,
    val levelAndChooseMap: (Long) -> String,
    val heritageMapsTitle: String,
    val fiveArenasBadge: String,
    val rewardPreview: (Int, Int) -> String,
    val startBattle: String,
    val needsStars: (Int) -> String,
    val defaultCommanderName: String,
    // Optional Guide
    val newToGameTitle: String,
    val newToGameSubtitle: String,
    val showGuideBtn: String,
    val skipBtn: String,
    val guideDialogHeader: String,
    val skipAllBtn: String,
    val prevBtn: String,
    val nextBtn: String,
    val gotItStartBtn: String,
    val guideStep1Title: String,
    val guideStep1Body: String,
    val guideStep2Title: String,
    val guideStep2Body: String,
    val guideStep3Title: String,
    val guideStep3Body: String,
    val guideStep4Title: String,
    val guideStep4Body: String,
    // In-battle live coach tips
    val tipAirdrop: String,
    val tipUltimate: String,
    val tipPlaceFirst: String,
    val tipPlaceSecondOrUpgrade: String,
    val tipUpgradeOrSell: String,
    val tipDoubleEnergy: String,
    // Battle HUD & dialogs
    val energyX2Badge: String,
    val groundAndAir: String,
    val groundOnly: String,
    val meteorShort: String,
    val freezeShort: String,
    val levelPrefix: (Int) -> String,
    val upgradeBtn: (Int) -> String,
    val maxLevelBadge: String,
    val pauseTitle: String,
    val waveSubtitle: (String, Int) -> String,
    val resumeBattle: String,
    val replayStage: String,
    val returnToMaps: String,
    val victoryTitle: String,
    val defeatTitle: String,
    val statKills: String,
    val statCastleHp: String,
    val statGold: String,
    val statGems: String,
    val rescueCastleBtn: String,
    val needGemsForRescue: String,
    val mapsBtn: String,
    val playAgainBtn: String,
    val tryAgainBtn: String,
    // Battle event banners
    val bannerDoubleEnergy: String,
    val bannerBossSpawned: String,
    val bannerAirdropEnergy: String,
    val bannerAirdropBomb: String,
    val bannerCollectedEnergy: String,
    val bannerBombExploded: String,
    val bannerMeteorShower: String,
    val bannerArenaFrozen: String,
    val bannerCastleRescued: String,
    // Missions & Chests
    val missionsScreenTitle: String,
    val dailyLoginTitle: String,
    val dayShort: (Int) -> String,
    val claimTodayReward: String,
    val todayRewardClaimed: String,
    val freeChestTitle: String,
    val everySixHours: String,
    val openNowBtn: String,
    val cooldownFormat: (Long, Long) -> String,
    val rareChestTitle: String,
    val rareChestSubtitle: String,
    val todayMissionsTitle: String,
    val claimBtn: String,
    val mission1Title: String,
    val mission1Desc: String,
    val mission2Title: String,
    val mission2Desc: String,
    val mission3Title: String,
    val mission3Desc: String,
    val mission4Title: String,
    val mission4Desc: String,
    // Shop
    val shopScreenTitle: String,
    val upgradeCardsHeader: String,
    val levelOfFive: (Int) -> String,
    val powerBonus: (Int) -> String,
    val castleSkinsHeader: String,
    val equippedBadge: String,
    val equipBtn: String,
    // Profile & Security
    val statWins: String,
    val statStars: String,
    val newPlayerGuideBtn: String,
    val signOutBtn: String,
    val securityShieldTitle: String,
    val securityShieldDesc: String,
    val recentBattlesTitle: String,
    val noBattlesYet: String,
    val victoryBadge: String,
    val defeatBadge: String,
    val battleRecordMeta: (Long, Long) -> String,
    val editNameTitle: String,
    val editNameLabel: String,
    val saveBtn: String,
    val cancelBtn: String,
    // Feedback messages
    val msgProfileUpdated: String,
    val msgCardUpgraded: String,
    val msgSkinEquipped: (String) -> String,
    val msgDailyReward: (Int, Int) -> String,
    val msgFreeChest: (Int, Int) -> String,
    val msgRareChest: (Int, Int) -> String,
    val msgMissionClaimed: (String) -> String
) {
    fun mapName(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "casbah" -> "أزقة القصبة"
            "constantine" -> "جسور قسنطينة"
            "timgad" -> "قصر تيمقاد"
            "tassili" -> "واحة الطاسيلي"
            "endless" -> "قلعة الصمود اللانهائي"
            else -> "جبال جرجرة الثلجية"
        }
        AppLanguage.EN -> when (id) {
            "casbah" -> "Casbah Alleys"
            "constantine" -> "Bridges of Constantine"
            "timgad" -> "Timgad Ruins"
            "tassili" -> "Tassili Oasis"
            "endless" -> "Endless Survival Citadel"
            else -> "Snowy Djurdjura Peaks"
        }
        AppLanguage.FR -> when (id) {
            "casbah" -> "Ruelles de la Casbah"
            "constantine" -> "Ponts de Constantine"
            "timgad" -> "Cité de Timgad"
            "tassili" -> "Oasis du Tassili"
            "endless" -> "Citadelle Survie Infinie"
            else -> "Monts du Djurdjura"
        }
        AppLanguage.ES -> when (id) {
            "casbah" -> "Callejones de la Casba"
            "constantine" -> "Puentes de Constantina"
            "timgad" -> "Ruinas de Timgad"
            "tassili" -> "Oasis de Tassili"
            "endless" -> "Ciudadela Supervivencia"
            else -> "Montañas de Djurdjura"
        }
    }

    fun mapRegion(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "casbah" -> "الجزائر العاصمة"
            "constantine" -> "قسنطينة • مدينة الجسور"
            "timgad" -> "باتنة • الأوراس"
            "tassili" -> "تغيت • الصحراء الجزائرية"
            else -> "القبائل • القمم البيضاء"
        }
        AppLanguage.EN -> when (id) {
            "casbah" -> "Algiers • Capital"
            "constantine" -> "Constantine • City of Bridges"
            "timgad" -> "Batna • Aurès"
            "tassili" -> "Taghit • Algerian Sahara"
            else -> "Kabylia • White Peaks"
        }
        AppLanguage.FR -> when (id) {
            "casbah" -> "Alger • Capitale"
            "constantine" -> "Constantine • Ville des Ponts"
            "timgad" -> "Batna • Aurès"
            "tassili" -> "Taghit • Sahara Algérien"
            else -> "Kabylie • Sommets Enneigés"
        }
        AppLanguage.ES -> when (id) {
            "casbah" -> "Argel • Capital"
            "constantine" -> "Constantina • Ciudad de Puentes"
            "timgad" -> "Batna • Aurés"
            "tassili" -> "Taghit • Sáhara Argelino"
            else -> "Cabilia • Picos Nevados"
        }
    }

    fun mapSubtitle(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "casbah" -> "طريق ملتوي بين البيوت البيضاء والأبواب الزرقاء وصولاً إلى قصر الداي"
            "constantine" -> "مسار يلتف فوق وادي الرمال الصخري ويعبر الجسر المعلّق نحو القلعة"
            "timgad" -> "طريق بين الأعمدة الرومانية والرمال الذهبية مع مدرّعين أشداء"
            "tassili" -> "كثبان رملية ذهبية ونخيل وقصر طيني حيث تندفع القوافل بسرعة أكبر"
            else -> "طريق متعرج وسط الثلوج ومنازل القرميد وأشجار الأرز الأطلسي"
        }
        AppLanguage.EN -> when (id) {
            "casbah" -> "A winding lane between whitewashed houses and blue doors leading to Palais du Dey."
            "constantine" -> "Winds across the deep Rhumel gorge and suspension bridges as flyers soar overhead."
            "timgad" -> "Classical Roman colonnades and golden sands guarded against heavy armored waves."
            "tassili" -> "Golden dunes, palm groves, and an earthen ksar where raiders charge faster."
            else -> "Snowy mountain switchbacks among tiled Kabyle homes and Atlas cedar trees."
        }
        AppLanguage.FR -> when (id) {
            "casbah" -> "Un chemin sinueux entre maisons blanches et portes bleues vers le Palais du Dey."
            "constantine" -> "Serpente au-dessus des gorges du Rhumel et traverse les ponts suspendus."
            "timgad" -> "Entre colonnes romaines et sable doré face à des vagues blindées."
            "tassili" -> "Dunes dorées, palmiers et ksar en terre où les ennemis avancent plus vite."
            else -> "Sentier enneigé entre maisons en tuiles rouges et cèdres de l'Atlas."
        }
        AppLanguage.ES -> when (id) {
            "casbah" -> "Camino sinuoso entre casas blancas y puertas azules hacia el Palacio del Dey."
            "constantine" -> "Rodea el cañón del Rhumel y cruza puentes colgantes mientras atacan voladores."
            "timgad" -> "Sendero entre columnas romanas y arena dorada frente a enemigos blindados."
            "tassili" -> "Dunas doradas, palmeras y un ksar de adobe donde los enemigos corren más rápido."
            else -> "Camino nevado entre casas de tejas rojas y cedros del Atlas."
        }
    }

    fun mapModifier(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "casbah" -> "توازن كلاسيكي"
            "constantine" -> "موجات طائرة مكثفة"
            "timgad" -> "دروع أقوى +14%"
            "tassili" -> "سرعة الأعداء +15%"
            else -> "تحدي الزعماء +22%"
        }
        AppLanguage.EN -> when (id) {
            "casbah" -> "Classic Balance"
            "constantine" -> "Heavy Air Waves"
            "timgad" -> "Tougher Armor +14%"
            "tassili" -> "Enemy Speed +15%"
            else -> "Boss Challenge +22%"
        }
        AppLanguage.FR -> when (id) {
            "casbah" -> "Équilibre classique"
            "constantine" -> "Vagues aériennes"
            "timgad" -> "Armure +14%"
            "tassili" -> "Vitesse +15%"
            else -> "Défi des Boss +22%"
        }
        AppLanguage.ES -> when (id) {
            "casbah" -> "Equilibrio clásico"
            "constantine" -> "Oleadas aéreas"
            "timgad" -> "Armadura +14%"
            "tassili" -> "Velocidad +15%"
            else -> "Reto de Jefes +22%"
        }
    }

    fun defenseName(type: DefenseType): String = when (language) {
        AppLanguage.AR -> type.nameAr
        AppLanguage.EN -> when (type) {
            DefenseType.ARCHER -> "Archer"
            DefenseType.CANNON -> "Cannon"
            DefenseType.FROST -> "Frost"
            DefenseType.LIGHTNING -> "Tesla"
        }
        AppLanguage.FR -> when (type) {
            DefenseType.ARCHER -> "Archer"
            DefenseType.CANNON -> "Canon"
            DefenseType.FROST -> "Givre"
            DefenseType.LIGHTNING -> "Foudre"
        }
        AppLanguage.ES -> when (type) {
            DefenseType.ARCHER -> "Arquero"
            DefenseType.CANNON -> "Cañón"
            DefenseType.FROST -> "Hielo"
            DefenseType.LIGHTNING -> "Rayo"
        }
    }

    fun defenseRole(type: DefenseType): String = when (language) {
        AppLanguage.AR -> type.shortRoleAr
        AppLanguage.EN -> when (type) {
            DefenseType.ARCHER -> "Fast • Ground & Air"
            DefenseType.CANNON -> "Splash • Ground Only"
            DefenseType.FROST -> "Slow • Ground & Air"
            DefenseType.LIGHTNING -> "High • Armor & Air"
        }
        AppLanguage.FR -> when (type) {
            DefenseType.ARCHER -> "Rapide • Sol & Air"
            DefenseType.CANNON -> "Zone • Sol uniquement"
            DefenseType.FROST -> "Ralentit • Sol & Air"
            DefenseType.LIGHTNING -> "Puissant • Blindés & Air"
        }
        AppLanguage.ES -> when (type) {
            DefenseType.ARCHER -> "Rápido • Tierra y Aire"
            DefenseType.CANNON -> "Explosivo • Solo Tierra"
            DefenseType.FROST -> "Ralentiza • Tierra y Aire"
            DefenseType.LIGHTNING -> "Fuerte • Blindados y Aire"
        }
    }

    fun ultimateName(skill: UltimateSkillType): String = when (language) {
        AppLanguage.AR -> skill.nameAr
        AppLanguage.EN -> when (skill) {
            UltimateSkillType.METEOR_SHOWER -> "Meteor Shower"
            UltimateSkillType.FREEZE_SCREEN -> "Deep Freeze"
            UltimateSkillType.NUMIDIAN_CHARGE -> "Numidian Charge"
        }
        AppLanguage.FR -> when (skill) {
            UltimateSkillType.METEOR_SHOWER -> "Pluie de Météores"
            UltimateSkillType.FREEZE_SCREEN -> "Gel Total"
            UltimateSkillType.NUMIDIAN_CHARGE -> "Charge Numide"
        }
        AppLanguage.ES -> when (skill) {
            UltimateSkillType.METEOR_SHOWER -> "Lluvia de Meteoros"
            UltimateSkillType.FREEZE_SCREEN -> "Congelación"
            UltimateSkillType.NUMIDIAN_CHARGE -> "Carga Númida"
        }
    }

    fun skinName(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "royal_gold" -> "حصن الذهب الملكي"
            "emerald_crescent" -> "قلعة الهلال الزمردي"
            "sahara_sunset" -> "قصر غروب الطاسيلي"
            else -> "قلعة الداي الكلاسيكية"
        }
        AppLanguage.EN -> when (id) {
            "royal_gold" -> "Royal Gold Citadel"
            "emerald_crescent" -> "Emerald Crescent Fort"
            "sahara_sunset" -> "Sahara Sunset Ksar"
            else -> "Classic Dey Castle"
        }
        AppLanguage.FR -> when (id) {
            "royal_gold" -> "Citadelle Or Royal"
            "emerald_crescent" -> "Fort Croissant Émeraude"
            "sahara_sunset" -> "Ksar Couchant Sahara"
            else -> "Château du Dey Classique"
        }
        AppLanguage.ES -> when (id) {
            "royal_gold" -> "Ciudadela Oro Real"
            "emerald_crescent" -> "Fuerte Luna Esmeralda"
            "sahara_sunset" -> "Ksar Atardecer Sáhara"
            else -> "Castillo del Dey Clásico"
        }
    }

    fun skinSubtitle(id: String): String = when (language) {
        AppLanguage.AR -> when (id) {
            "royal_gold" -> "قباب مذهّبة ورايات ملكية متألقة"
            "emerald_crescent" -> "تصميم زمردي مستوحى من التراث الجزائري"
            "sahara_sunset" -> "ألوان الكثبان الدافئة والنحاس الصحراوي"
            else -> "حجر القصبة الذهبي والأبواب الزرقاء"
        }
        AppLanguage.EN -> when (id) {
            "royal_gold" -> "Gilded domes and royal gleaming battlements"
            "emerald_crescent" -> "Emerald fortress inspired by Algerian heritage"
            "sahara_sunset" -> "Warm dune tones and Saharan bronze"
            else -> "Golden Casbah stone and blue arched gate"
        }
        AppLanguage.FR -> when (id) {
            "royal_gold" -> "Dômes dorés et remparts royaux"
            "emerald_crescent" -> "Forteresse émeraude du patrimoine algérien"
            "sahara_sunset" -> "Couleurs chaudes des dunes du Tassili"
            else -> "Pierre dorée de la Casbah et porte bleue"
        }
        AppLanguage.ES -> when (id) {
            "royal_gold" -> "Cúpulas doradas y murallas reales"
            "emerald_crescent" -> "Fortaleza esmeralda de herencia argelina"
            "sahara_sunset" -> "Tonos cálidos de dunas y bronce del Sáhara"
            else -> "Piedra dorada de la Casba y puerta azul"
        }
    }
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.AR -> AppStrings(
        language = AppLanguage.AR,
        tagline = "دافع عن قلاع التراث الجزائري عبر 5 خرائط أسطورية",
        featureDefenses = "4 دفاعات استراتيجية قابلة للترقية وقدرات خارقة",
        featureMaps = "القصبة، قسنطينة، تيمقاد، الطاسيلي، وجرجرة الثلجية",
        featureCloudEncrypted = "حماية وتشفير AES-256 للذهب والجواهر والحساب السحابي",
        signInGoogle = "تسجيل الدخول عبر Gmail / Google",
        signInPhone = "تسجيل الدخول برقم الهاتف",
        enterPhoneNumberTitle = "أدخل رقم الهاتف للبدء",
        phoneNumberHint = "رقم الهاتف (مثال: 0550123456)",
        submitPhoneAuth = "متابعة وتأكيد",
        cancel = "إلغاء",
        cloudSyncEncryptedNote = "تُشفّر بياناتك وتُحفظ سحابياً بأمان تام",
        loadingCastle = "جارٍ تجهيز قلعتك...",
        cloudErrorTitle = "تعذر الاتصال بالسحابة",
        retrySignIn = "إعادة تسجيل الدخول",
        languageLabel = "اللغة",
        navMaps = "الخرائط",
        navMissions = "المهام",
        navShop = "المتجر",
        navProfile = "حسابي",
        welcomeCommander = { "مرحباً يا $it" },
        levelAndChooseMap = { "المستوى $it • اختر خريطتك التراثية ودافع عن القلعة" },
        heritageMapsTitle = "خرائط التراث الجزائري",
        fiveArenasBadge = "5 ساحات",
        rewardPreview = { g, d -> "المكافأة: +$g ذهب • +$d جوهرة" },
        startBattle = "ابدأ المعركة",
        needsStars = { "تحتاج $it نجوم" },
        defaultCommanderName = "قائد القصبة",
        newToGameTitle = "جديد في Clash of DZ؟",
        newToGameSubtitle = "جولة سريعة اختيارية تشرح الدفاعات والطاقة في 30 ثانية.",
        showGuideBtn = "عرض التوجيهات",
        skipBtn = "تخطي",
        guideDialogHeader = "دليل القائد (اختياري)",
        skipAllBtn = "تخطي الكل",
        prevBtn = "السابق",
        nextBtn = "التالي",
        gotItStartBtn = "فهمت، لنبدأ!",
        guideStep1Title = "1. ضع دفاعاتك على الطريق",
        guideStep1Body = "اختر بطاقة دفاع من الشريط السفلي ثم انقر على أي خانة مضيئة (+) لبناء البرج وحماية القلعة.",
        guideStep2Title = "2. طاقة المعركة والدعم الجوي",
        guideStep2Body = "يمتلئ شريط الطاقة (10 نقاط) تلقائياً، وفي آخر 30 ثانية يتضاعف ×2! انقر على المظلات لالتقاط +3 طاقة أو قنبلة.",
        guideStep3Title = "3. اختر الدفاع المناسب لكل عدو",
        guideStep3Body = "المدفع يدمّر مجموعات المشاة فقط، بينما رامي السهام والصواعق والجليد تصيب الطائرين (يمكن تمييزهم بالظل أسفلهم).",
        guideStep4Title = "4. الترقية، التبديل، والقدرة الخارقة",
        guideStep4Body = "انقر على أي دفاع مبني لترقيته حتى المستوى 3 أو بيعه واسترجاع 50% من طاقته، وفعّل النيازك أو التجميد عند امتلاء العداد!",
        tipAirdrop = "توجيه: انقر على المظلة في الساحة للحصول على الدعم الجوي!",
        tipUltimate = "توجيه: القدرة الخارقة جاهزة 100%! اضغط على الزر المضيء بالأسفل.",
        tipPlaceFirst = "توجيه: اختر بطاقة دفاع بالأسفل ثم انقر على أي دائرة مضيئة (+) لبنائه.",
        tipPlaceSecondOrUpgrade = "توجيه: رائع! أضف دفاعاً ثانياً أو انقر على برجك لترقيته (المستوى 2).",
        tipUpgradeOrSell = "توجيه: انقر على أي دفاع مبني لترقيته أو بيعه واسترجاع 50% من الطاقة.",
        tipDoubleEnergy = "توجيه: آخر 30 ثانية! الطاقة تتضاعف ×2 — عزّز دفاعاتك أمام الزعيم!",
        energyX2Badge = "طاقة ×2",
        groundAndAir = "أرضي+جوي",
        groundOnly = "أرضي فقط",
        meteorShort = "نيازك ⇄",
        freezeShort = "تجميد ⇄",
        levelPrefix = { "م$it" },
        upgradeBtn = { "ترقية ($it)" },
        maxLevelBadge = "أقصى مستوى",
        pauseTitle = "إيقاف مؤقت",
        waveSubtitle = { map, w -> "$map • الموجة $w" },
        resumeBattle = "متابعة المعركة",
        replayStage = "إعادة المرحلة",
        returnToMaps = "العودة إلى الخرائط",
        victoryTitle = "انتصار عظيم!",
        defeatTitle = "سقطت القلعة!",
        statKills = "الأعداء",
        statCastleHp = "صمود القلعة",
        statGold = "الذهب",
        statGems = "الجواهر",
        rescueCastleBtn = "إنقاذ القلعة واستعادة 50% HP (20 جوهرة)",
        needGemsForRescue = "تحتاج 20 جوهرة للإنقاذ",
        mapsBtn = "الخرائط",
        playAgainBtn = "لعب مجدداً",
        tryAgainBtn = "حاول مجدداً",
        bannerDoubleEnergy = "آخر 30 ثانية! طاقة مضاعفة ×2",
        bannerBossSpawned = "تحذير! زعيم الموجة دخل الساحة!",
        bannerAirdropEnergy = "حزمة دعم جوي! انقر عليها للحصول على +3 طاقة",
        bannerAirdropBomb = "قنبلة دعم جوي جاهزة! انقر عليها لتفجير الأعداء",
        bannerCollectedEnergy = "دعم جوي! +3 نقاط طاقة",
        bannerBombExploded = "قنبلة الدعم الجوي انفجرت!",
        bannerMeteorShower = "مطر النيازك يدكّ صفوف الأعداء!",
        bannerArenaFrozen = "تم تجميد الساحة لمدة 5 ثوانٍ!",
        bannerCastleRescued = "تم إنقاذ القلعة! استعدت 50% من الطاقة",
        missionsScreenTitle = "المهام اليومية وصناديق الحظ",
        dailyLoginTitle = "مكافأة الدخول اليومي (7 أيام)",
        dayShort = { "ي$it" },
        claimTodayReward = "استلام مكافأة اليوم",
        todayRewardClaimed = "تم استلام مكافأة اليوم ✓",
        freeChestTitle = "صندوق عادي مجاني",
        everySixHours = "كل 6 ساعات",
        openNowBtn = "افتح الآن",
        cooldownFormat = { h, m -> "${h}س ${m}د" },
        rareChestTitle = "صندوق حظ نادر",
        rareChestSubtitle = "ذهب وفير + جواهر",
        todayMissionsTitle = "مهام اليوم",
        claimBtn = "استلام",
        mission1Title = "حامي الأسوار",
        mission1Desc = "اهزم 15 عدواً في المعارك اليوم",
        mission2Title = "انتصار القلعة",
        mission2Desc = "حقق انتصاراً واحداً في أي خريطة جزائرية",
        mission3Title = "تطوير العتاد",
        mission3Desc = "قم بترقية بطاقة دفاع واحدة من المتجر",
        mission4Title = "أسطورة الدفاع",
        mission4Desc = "اهزم 40 عدواً خلال اليوم",
        shopScreenTitle = "المتجر والترقيات",
        upgradeCardsHeader = "ترقية بطاقات الدفاع (بالذهب)",
        levelOfFive = { "مستوى $it/5" },
        powerBonus = { "قوة +$it%" },
        castleSkinsHeader = "مظاهر القلعة الجزائرية (بالجواهر)",
        equippedBadge = "مُجهّز",
        equipBtn = "تجهيز",
        statWins = "الانتصارات",
        statStars = "النجوم",
        newPlayerGuideBtn = "دليل اللاعب الجديد",
        signOutBtn = "خروج",
        securityShieldTitle = "تشفير وحماية الحساب نشطة",
        securityShieldDesc = "الذهب والجواهر والبيانات محمية بتشفير AES-256-GCM وتوقيع HMAC وقواعد تحقق سحابية ضد التلاعب.",
        recentBattlesTitle = "سجل المعارك الأخيرة",
        noBattlesYet = "لم تخض أي معركة بعد. اختر خريطة أزقة القصبة وابدأ الدفاع عن قلعتك!",
        victoryBadge = "انتصار",
        defeatBadge = "هزيمة",
        battleRecordMeta = { k, hp -> "الأعداء: $k • القلعة: $hp%" },
        editNameTitle = "تعديل اسم القائد",
        editNameLabel = "اسم القائد (حتى 30 حرفاً)",
        saveBtn = "حفظ",
        cancelBtn = "إلغاء",
        msgProfileUpdated = "تم تحديث ملف القائد بنجاح!",
        msgCardUpgraded = "تمت ترقية بطاقة الدفاع بنجاح!",
        msgSkinEquipped = { "تم تجهيز مظهر $it!" },
        msgDailyReward = { g, d -> "مكافأة اليوم: +$g ذهب و +$d جوهرة!" },
        msgFreeChest = { g, d -> "الصندوق المجاني: +$g ذهب و +$d جوهرة!" },
        msgRareChest = { g, d -> "صندوق الحظ النادر: +$g ذهب و +$d جوهرة!" },
        msgMissionClaimed = { "تم استلام مكافأة «$it»!" }
    )

    AppLanguage.EN -> AppStrings(
        language = AppLanguage.EN,
        tagline = "Defend Algerian heritage fortresses across 5 iconic arenas",
        featureDefenses = "4 upgradable tactical defenses & ultimate skills",
        featureMaps = "Casbah, Constantine, Timgad, Tassili & Snowy Djurdjura",
        featureCloudEncrypted = "AES-256 encryption & anti-tamper protection for Gold & Gems",
        signInGoogle = "Sign in with Gmail / Google",
        signInPhone = "Sign in with Phone Number",
        enterPhoneNumberTitle = "Enter Phone Number to Start",
        phoneNumberHint = "Phone Number (e.g. 0550123456)",
        submitPhoneAuth = "Continue & Play",
        cancel = "Cancel",
        cloudSyncEncryptedNote = "Your progress and currencies are encrypted & saved in the cloud",
        loadingCastle = "Preparing your fortress...",
        cloudErrorTitle = "Cloud connection issue",
        retrySignIn = "Sign in again",
        languageLabel = "Language",
        navMaps = "Maps",
        navMissions = "Missions",
        navShop = "Shop",
        navProfile = "Profile",
        welcomeCommander = { "Welcome, $it" },
        levelAndChooseMap = { "Level $it • Pick a heritage arena and defend your castle" },
        heritageMapsTitle = "Algerian Heritage Arenas",
        fiveArenasBadge = "5 Arenas",
        rewardPreview = { g, d -> "Reward: +$g Gold • +$d Gems" },
        startBattle = "Battle",
        needsStars = { "Needs $it ★" },
        defaultCommanderName = "Casbah Commander",
        newToGameTitle = "New to Clash of DZ?",
        newToGameSubtitle = "Optional 30-second guide covering defenses, energy, and ultimates.",
        showGuideBtn = "View Guide",
        skipBtn = "Skip",
        guideDialogHeader = "Commander Guide (Optional)",
        skipAllBtn = "Skip All",
        prevBtn = "Back",
        nextBtn = "Next",
        gotItStartBtn = "Got it, let's play!",
        guideStep1Title = "1. Place Defenses Along the Path",
        guideStep1Body = "Select a defense card below, then tap any glowing (+) pad to build your tower and guard the castle.",
        guideStep2Title = "2. Energy Bar & Airdrops",
        guideStep2Body = "Your 10-point energy bar refills automatically and doubles (×2) in the final 30 seconds! Tap parachutes for +3 Energy or a Bomb.",
        guideStep3Title = "3. Counter Every Enemy Type",
        guideStep3Body = "Cannons blast ground infantry clusters only. Archers, Frost, and Tesla hit flyers (spot flyers by their ground shadow!).",
        guideStep4Title = "4. Upgrade, Sell & Ultimate Skills",
        guideStep4Body = "Tap any built tower to upgrade it up to Level 3 or sell it for a 50% energy refund. Unleash Meteors or 5s Freeze at 100%!",
        tipAirdrop = "Tip: Tap the parachute crate on the battlefield for instant support!",
        tipUltimate = "Tip: Ultimate is 100% charged! Tap the glowing skill button below.",
        tipPlaceFirst = "Tip: Pick a defense card below, then tap a glowing (+) circle to build.",
        tipPlaceSecondOrUpgrade = "Tip: Nice! Add a second tower or tap your tower to upgrade to Lv 2.",
        tipUpgradeOrSell = "Tip: Tap any placed defense to upgrade it or sell for 50% energy back.",
        tipDoubleEnergy = "Tip: Final 30s! Energy refills ×2 — reinforce your castle for the Boss!",
        energyX2Badge = "Energy ×2",
        groundAndAir = "Ground+Air",
        groundOnly = "Ground Only",
        meteorShort = "Meteor ⇄",
        freezeShort = "Freeze ⇄",
        levelPrefix = { "Lv $it" },
        upgradeBtn = { "Upgrade ($it)" },
        maxLevelBadge = "MAX LV",
        pauseTitle = "Paused",
        waveSubtitle = { map, w -> "$map • Wave $w" },
        resumeBattle = "Resume Battle",
        replayStage = "Restart Stage",
        returnToMaps = "Back to Maps",
        victoryTitle = "Glorious Victory!",
        defeatTitle = "Castle Fallen!",
        statKills = "Defeated",
        statCastleHp = "Castle HP",
        statGold = "Gold",
        statGems = "Gems",
        rescueCastleBtn = "Rescue Castle +50% HP (20 Gems)",
        needGemsForRescue = "Need 20 Gems to Rescue",
        mapsBtn = "Maps",
        playAgainBtn = "Play Again",
        tryAgainBtn = "Try Again",
        bannerDoubleEnergy = "Final 30s! Double Energy ×2",
        bannerBossSpawned = "Warning! Wave Boss has entered the arena!",
        bannerAirdropEnergy = "Airdrop incoming! Tap it for +3 Energy",
        bannerAirdropBomb = "Airdrop Bomb ready! Tap to blast enemies",
        bannerCollectedEnergy = "Airdrop collected! +3 Energy",
        bannerBombExploded = "Airdrop Bomb detonated!",
        bannerMeteorShower = "Meteor Shower rains down on enemies!",
        bannerArenaFrozen = "Arena frozen for 5 seconds!",
        bannerCastleRescued = "Castle rescued! Restored 50% HP",
        missionsScreenTitle = "Daily Missions & Chests",
        dailyLoginTitle = "7-Day Login Streak",
        dayShort = { "D$it" },
        claimTodayReward = "Claim Today's Reward",
        todayRewardClaimed = "Claimed Today ✓",
        freeChestTitle = "Free Supply Chest",
        everySixHours = "Every 6 hours",
        openNowBtn = "Open Now",
        cooldownFormat = { h, m -> "${h}h ${m}m" },
        rareChestTitle = "Rare Lucky Chest",
        rareChestSubtitle = "Rich Gold + Bonus Gems",
        todayMissionsTitle = "Today's Missions",
        claimBtn = "Claim",
        mission1Title = "Wall Defender",
        mission1Desc = "Defeat 15 enemies in battle today",
        mission2Title = "Castle Triumph",
        mission2Desc = "Win 1 battle on any Algerian map",
        mission3Title = "Forge Upgrade",
        mission3Desc = "Upgrade 1 defense card in the Shop",
        mission4Title = "Defense Legend",
        mission4Desc = "Defeat 40 enemies today",
        shopScreenTitle = "Shop & Upgrades",
        upgradeCardsHeader = "Upgrade Defense Cards (Gold)",
        levelOfFive = { "Level $it/5" },
        powerBonus = { "Power +$it%" },
        castleSkinsHeader = "Algerian Castle Skins (Gems)",
        equippedBadge = "Equipped",
        equipBtn = "Equip",
        statWins = "Wins",
        statStars = "Stars",
        newPlayerGuideBtn = "New Player Guide",
        signOutBtn = "Sign Out",
        securityShieldTitle = "Vault Encryption & Anti-Tamper Active",
        securityShieldDesc = "Gold, Gems, and profile data are protected with AES-256-GCM encryption, HMAC seals, and server-enforced currency rules.",
        recentBattlesTitle = "Recent Battles",
        noBattlesYet = "No battles yet. Pick Casbah Alleys and defend your fortress!",
        victoryBadge = "Victory",
        defeatBadge = "Defeat",
        battleRecordMeta = { k, hp -> "Kills: $k • Castle: $hp%" },
        editNameTitle = "Edit Commander Name",
        editNameLabel = "Commander name (max 30 chars)",
        saveBtn = "Save",
        cancelBtn = "Cancel",
        msgProfileUpdated = "Commander profile updated!",
        msgCardUpgraded = "Defense card upgraded!",
        msgSkinEquipped = { "$it equipped!" },
        msgDailyReward = { g, d -> "Daily streak: +$g Gold & +$d Gems!" },
        msgFreeChest = { g, d -> "Free chest: +$g Gold & +$d Gems!" },
        msgRareChest = { g, d -> "Rare chest: +$g Gold & +$d Gems!" },
        msgMissionClaimed = { "Claimed reward for \"$it\"!" }
    )

    AppLanguage.FR -> AppStrings(
        language = AppLanguage.FR,
        tagline = "Défendez les forteresses du patrimoine algérien sur 5 arènes",
        featureDefenses = "4 défenses tactiques évolutives et compétences ultimes",
        featureMaps = "Casbah, Constantine, Timgad, Tassili et Djurdjura enneigé",
        featureCloudEncrypted = "Chiffrement AES-256 et protection anti-triche pour l'Or et les Gemmes",
        signInGoogle = "Se connecter avec Gmail / Google",
        signInPhone = "Se connecter par Numéro de Téléphone",
        enterPhoneNumberTitle = "Entrez votre Numéro de Téléphone",
        phoneNumberHint = "Numéro de Téléphone (ex. 0550123456)",
        submitPhoneAuth = "Continuer",
        cancel = "Annuler",
        cloudSyncEncryptedNote = "Vos données et monnaies sont chiffrées et sauvegardées dans le cloud",
        loadingCastle = "Préparation de votre forteresse...",
        cloudErrorTitle = "Problème de connexion cloud",
        retrySignIn = "Se reconnecter",
        languageLabel = "Langue",
        navMaps = "Cartes",
        navMissions = "Missions",
        navShop = "Boutique",
        navProfile = "Profil",
        welcomeCommander = { "Bienvenue, $it" },
        levelAndChooseMap = { "Niveau $it • Choisissez une arène et défendez la citadelle" },
        heritageMapsTitle = "Arènes du Patrimoine Algérien",
        fiveArenasBadge = "5 Arènes",
        rewardPreview = { g, d -> "Récompense : +$g Or • +$d Gemmes" },
        startBattle = "Combattre",
        needsStars = { "$it ★ requis" },
        defaultCommanderName = "Commandant Casbah",
        newToGameTitle = "Nouveau sur Clash of DZ ?",
        newToGameSubtitle = "Guide optionnel de 30s sur les défenses, l'énergie et les ultimes.",
        showGuideBtn = "Voir le guide",
        skipBtn = "Passer",
        guideDialogHeader = "Guide du Commandant (Optionnel)",
        skipAllBtn = "Tout passer",
        prevBtn = "Retour",
        nextBtn = "Suivant",
        gotItStartBtn = "Compris, c'est parti !",
        guideStep1Title = "1. Placez vos défenses sur le chemin",
        guideStep1Body = "Sélectionnez une carte ci-dessous puis touchez un socle lumineux (+) pour construire une tour.",
        guideStep2Title = "2. Barre d'énergie et parachutages",
        guideStep2Body = "La barre de 10 points se remplit seule et double (×2) dans les 30 dernières secondes ! Touchez les parachutes pour +3 Énergie ou une Bombe.",
        guideStep3Title = "3. Contrez chaque ennemi",
        guideStep3Body = "Le Canon ne frappe que les troupes au sol. Archers, Givre et Foudre touchent les volants (repérables grâce à leur ombre).",
        guideStep4Title = "4. Améliorer, Vendre et Ultime",
        guideStep4Body = "Touchez une tour pour l'améliorer (Niv. 3) ou la vendre (+50% d'énergie). Lancez Météores ou Gel 5s à 100% !",
        tipAirdrop = "Conseil : Touchez la caisse parachutée sur le terrain !",
        tipUltimate = "Conseil : Ultime prêt à 100% ! Appuyez sur le bouton lumineux en bas.",
        tipPlaceFirst = "Conseil : Choisissez une carte en bas puis touchez un cercle (+).",
        tipPlaceSecondOrUpgrade = "Conseil : Bravo ! Ajoutez une tour ou touchez la vôtre pour Niv. 2.",
        tipUpgradeOrSell = "Conseil : Touchez une défense pour l'améliorer ou la vendre (+50%).",
        tipDoubleEnergy = "Conseil : 30 dernières secondes ! Énergie ×2 face au Boss !",
        energyX2Badge = "Énergie ×2",
        groundAndAir = "Sol+Air",
        groundOnly = "Sol seul.",
        meteorShort = "Météore ⇄",
        freezeShort = "Gel ⇄",
        levelPrefix = { "Niv $it" },
        upgradeBtn = { "Améliorer ($it)" },
        maxLevelBadge = "NIV MAX",
        pauseTitle = "Pause",
        waveSubtitle = { map, w -> "$map • Vague $w" },
        resumeBattle = "Reprendre",
        replayStage = "Recommencer",
        returnToMaps = "Retour aux cartes",
        victoryTitle = "Victoire Éclatante !",
        defeatTitle = "Citadelle Tombée !",
        statKills = "Éliminés",
        statCastleHp = "PV Château",
        statGold = "Or",
        statGems = "Gemmes",
        rescueCastleBtn = "Sauver le château +50% PV (20 Gemmes)",
        needGemsForRescue = "20 Gemmes requises",
        mapsBtn = "Cartes",
        playAgainBtn = "Rejouer",
        tryAgainBtn = "Réessayer",
        bannerDoubleEnergy = "30 dernières secondes ! Énergie ×2",
        bannerBossSpawned = "Alerte ! Le Boss entre sur le champ de bataille !",
        bannerAirdropEnergy = "Parachutage ! Touchez pour +3 Énergie",
        bannerAirdropBomb = "Bombe aérienne prête ! Touchez pour exploser",
        bannerCollectedEnergy = "Soutien récupéré ! +3 Énergie",
        bannerBombExploded = "Bombe aérienne déclenchée !",
        bannerMeteorShower = "Pluie de météores sur les ennemis !",
        bannerArenaFrozen = "Arène gelée pendant 5 secondes !",
        bannerCastleRescued = "Château sauvé ! +50% PV restaurés",
        missionsScreenTitle = "Missions & Coffres",
        dailyLoginTitle = "Série de connexion (7 jours)",
        dayShort = { "J$it" },
        claimTodayReward = "Réclamer la récompense du jour",
        todayRewardClaimed = "Réclamée aujourd'hui ✓",
        freeChestTitle = "Coffre gratuit",
        everySixHours = "Toutes les 6h",
        openNowBtn = "Ouvrir",
        cooldownFormat = { h, m -> "${h}h ${m}m" },
        rareChestTitle = "Coffre rare",
        rareChestSubtitle = "Or abondant + Gemmes",
        todayMissionsTitle = "Missions du jour",
        claimBtn = "Réclamer",
        mission1Title = "Gardien des remparts",
        mission1Desc = "Éliminez 15 ennemis aujourd'hui",
        mission2Title = "Triomphe de la citadelle",
        mission2Desc = "Gagnez 1 bataille sur une carte algérienne",
        mission3Title = "Forge de défense",
        mission3Desc = "Améliorez 1 carte de défense en boutique",
        mission4Title = "Légende défensive",
        mission4Desc = "Éliminez 40 ennemis aujourd'hui",
        shopScreenTitle = "Boutique & Améliorations",
        upgradeCardsHeader = "Améliorer les cartes (Or)",
        levelOfFive = { "Niveau $it/5" },
        powerBonus = { "Puissance +$it%" },
        castleSkinsHeader = "Apparences du Château (Gemmes)",
        equippedBadge = "Équipé",
        equipBtn = "Équiper",
        statWins = "Victoires",
        statStars = "Étoiles",
        newPlayerGuideBtn = "Guide du joueur",
        signOutBtn = "Déconnexion",
        securityShieldTitle = "Chiffrement et anti-triche actifs",
        securityShieldDesc = "L'Or, les Gemmes et votre profil sont protégés par AES-256-GCM, scellement HMAC et règles serveur strictes.",
        recentBattlesTitle = "Historique des batailles",
        noBattlesYet = "Aucune bataille encore. Lancez les Ruelles de la Casbah !",
        victoryBadge = "Victoire",
        defeatBadge = "Défaite",
        battleRecordMeta = { k, hp -> "Éliminés : $k • Château : $hp%" },
        editNameTitle = "Modifier le nom",
        editNameLabel = "Nom du commandant (30 car. max)",
        saveBtn = "Enregistrer",
        cancelBtn = "Annuler",
        msgProfileUpdated = "Profil mis à jour !",
        msgCardUpgraded = "Carte de défense améliorée !",
        msgSkinEquipped = { "$it équipé !" },
        msgDailyReward = { g, d -> "Bonus quotidien : +$g Or et +$d Gemmes !" },
        msgFreeChest = { g, d -> "Coffre gratuit : +$g Or et +$d Gemmes !" },
        msgRareChest = { g, d -> "Coffre rare : +$g Or et +$d Gemmes !" },
        msgMissionClaimed = { "Récompense « $it » réclamée !" }
    )

    AppLanguage.ES -> AppStrings(
        language = AppLanguage.ES,
        tagline = "Defiende fortalezas del patrimonio argelino en 5 escenarios",
        featureDefenses = "4 defensas tácticas mejorables y habilidades definitivas",
        featureMaps = "Casba, Constantina, Timgad, Tassili y Djurdjura nevado",
        featureCloudEncrypted = "Cifrado AES-256 y protección antimanipulación para Oro y Gemas",
        signInGoogle = "Iniciar sesión con Gmail / Google",
        signInPhone = "Iniciar sesión con Número de Teléfono",
        enterPhoneNumberTitle = "Ingrese su Número de Teléfono",
        phoneNumberHint = "Número de Teléfono (ej. 0550123456)",
        submitPhoneAuth = "Continuar",
        cancel = "Cancelar",
        cloudSyncEncryptedNote = "Tus datos y monedas se cifran y guardan de forma segura en la nube",
        loadingCastle = "Preparando tu fortaleza...",
        cloudErrorTitle = "Problema de conexión en la nube",
        retrySignIn = "Iniciar sesión de nuevo",
        languageLabel = "Idioma",
        navMaps = "Mapas",
        navMissions = "Misiones",
        navShop = "Tienda",
        navProfile = "Perfil",
        welcomeCommander = { "Hola, $it" },
        levelAndChooseMap = { "Nivel $it • Elige un escenario histórico y defiende tu castillo" },
        heritageMapsTitle = "Mapas del Patrimonio Argelino",
        fiveArenasBadge = "5 Arenas",
        rewardPreview = { g, d -> "Premio: +$g Oro • +$d Gemas" },
        startBattle = "Batallar",
        needsStars = { "Requiere $it ★" },
        defaultCommanderName = "Comandante Casba",
        newToGameTitle = "¿Nuevo en Clash of DZ?",
        newToGameSubtitle = "Guía opcional de 30s sobre defensas, energía y definitivas.",
        showGuideBtn = "Ver guía",
        skipBtn = "Omitir",
        guideDialogHeader = "Guía del Comandante (Opcional)",
        skipAllBtn = "Omitir todo",
        prevBtn = "Atrás",
        nextBtn = "Siguiente",
        gotItStartBtn = "¡Entendido, a jugar!",
        guideStep1Title = "1. Coloca defensas en el camino",
        guideStep1Body = "Elige una carta abajo y toca un círculo brillante (+) para construir tu torre y proteger el castillo.",
        guideStep2Title = "2. Barra de energía y suministros",
        guideStep2Body = "La barra de 10 puntos se recarga sola y se duplica (×2) en los últimos 30s. Toca los paracaídas para +3 Energía o Bomba.",
        guideStep3Title = "3. Contrarresta a cada enemigo",
        guideStep3Body = "El Cañón solo ataca tierra. Arquero, Hielo y Rayo golpean voladores (distínguelos por su sombra en el suelo).",
        guideStep4Title = "4. Mejora, vende y usa tu Definitiva",
        guideStep4Body = "Toca una torre para mejorarla (Niv. 3) o venderla (+50% energía). ¡Lanza Meteoros o Congelación al 100%!",
        tipAirdrop = "Consejo: ¡Toca la caja en paracaídas para recibir apoyo!",
        tipUltimate = "Consejo: ¡Definitiva al 100%! Pulsa el botón brillante abajo.",
        tipPlaceFirst = "Consejo: Elige una carta abajo y toca un círculo (+) brillante.",
        tipPlaceSecondOrUpgrade = "Consejo: ¡Genial! Añade otra torre o toca la tuya para subirla a Niv. 2.",
        tipUpgradeOrSell = "Consejo: Toca una torre para mejorarla o venderla (+50% energía).",
        tipDoubleEnergy = "Consejo: ¡Últimos 30s! Energía ×2 — ¡refuerza frente al Jefe!",
        energyX2Badge = "Energía ×2",
        groundAndAir = "Tierra+Aire",
        groundOnly = "Solo Tierra",
        meteorShort = "Meteoro ⇄",
        freezeShort = "Hielo ⇄",
        levelPrefix = { "Nv $it" },
        upgradeBtn = { "Mejorar ($it)" },
        maxLevelBadge = "NV MÁX",
        pauseTitle = "Pausa",
        waveSubtitle = { map, w -> "$map • Oleada $w" },
        resumeBattle = "Continuar",
        replayStage = "Reiniciar fase",
        returnToMaps = "Volver a mapas",
        victoryTitle = "¡Victoria Gloriosa!",
        defeatTitle = "¡El Castillo Cayó!",
        statKills = "Derrotados",
        statCastleHp = "Vida Castillo",
        statGold = "Oro",
        statGems = "Gemas",
        rescueCastleBtn = "Rescatar castillo +50% Vida (20 Gemas)",
        needGemsForRescue = "Necesitas 20 Gemas",
        mapsBtn = "Mapas",
        playAgainBtn = "Jugar de nuevo",
        tryAgainBtn = "Reintentar",
        bannerDoubleEnergy = "¡Últimos 30s! Energía doble ×2",
        bannerBossSpawned = "¡Alerta! ¡El Jefe de la oleada ha llegado!",
        bannerAirdropEnergy = "¡Suministro aéreo! Tócalo para +3 Energía",
        bannerAirdropBomb = "¡Bomba aérea lista! Tócala para detonar",
        bannerCollectedEnergy = "¡Suministro recogido! +3 Energía",
        bannerBombExploded = "¡Bomba aérea detonada!",
        bannerMeteorShower = "¡Lluvia de meteoros sobre los enemigos!",
        bannerArenaFrozen = "¡Arena congelada por 5 segundos!",
        bannerCastleRescued = "¡Castillo rescatado! +50% Vida",
        missionsScreenTitle = "Misiones y Cofres",
        dailyLoginTitle = "Racha diaria (7 días)",
        dayShort = { "D$it" },
        claimTodayReward = "Reclamar premio de hoy",
        todayRewardClaimed = "Reclamado hoy ✓",
        freeChestTitle = "Cofre gratuito",
        everySixHours = "Cada 6 horas",
        openNowBtn = "Abrir ahora",
        cooldownFormat = { h, m -> "${h}h ${m}m" },
        rareChestTitle = "Cofre raro",
        rareChestSubtitle = "Mucho Oro + Gemas",
        todayMissionsTitle = "Misiones de hoy",
        claimBtn = "Reclamar",
        mission1Title = "Guardia de murallas",
        mission1Desc = "Derrota a 15 enemigos hoy",
        mission2Title = "Triunfo del castillo",
        mission2Desc = "Gana 1 batalla en cualquier mapa argelino",
        mission3Title = "Forja de defensa",
        mission3Desc = "Mejora 1 carta de defensa en la Tienda",
        mission4Title = "Leyenda defensiva",
        mission4Desc = "Derrota a 40 enemigos hoy",
        shopScreenTitle = "Tienda y Mejoras",
        upgradeCardsHeader = "Mejorar cartas (Oro)",
        levelOfFive = { "Nivel $it/5" },
        powerBonus = { "Poder +$it%" },
        castleSkinsHeader = "Aspectos de Castillo (Gemas)",
        equippedBadge = "Equipado",
        equipBtn = "Equipar",
        statWins = "Victorias",
        statStars = "Estrellas",
        newPlayerGuideBtn = "Guía para nuevos",
        signOutBtn = "Salir",
        securityShieldTitle = "Cifrado y protección antitrampas activos",
        securityShieldDesc = "Oro, Gemas y perfil protegidos con cifrado AES-256-GCM, sellos HMAC y reglas estrictas en servidor.",
        recentBattlesTitle = "Batallas recientes",
        noBattlesYet = "Aún no hay batallas. ¡Elige Callejones de la Casba y defiende!",
        victoryBadge = "Victoria",
        defeatBadge = "Derrota",
        battleRecordMeta = { k, hp -> "Bajas: $k • Castillo: $hp%" },
        editNameTitle = "Editar nombre",
        editNameLabel = "Nombre de comandante (máx. 30)",
        saveBtn = "Guardar",
        cancelBtn = "Cancelar",
        msgProfileUpdated = "¡Perfil actualizado!",
        msgCardUpgraded = "¡Carta de defensa mejorada!",
        msgSkinEquipped = { "¡$it equipado!" },
        msgDailyReward = { g, d -> "Premio diario: +$g Oro y +$d Gemas!" },
        msgFreeChest = { g, d -> "Cofre gratis: +$g Oro y +$d Gemas!" },
        msgRareChest = { g, d -> "Cofre raro: +$g Oro y +$d Gemas!" },
        msgMissionClaimed = { "¡Premio de «$it» reclamado!" }
    )
}

val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.AR) }
