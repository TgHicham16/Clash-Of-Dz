package com.example.data

import com.example.i18n.AppLanguage
import java.util.Locale

data class WorldCountry(
    val code: String,
    val flag: String,
    val nameEn: String,
    val nameFr: String,
    val nameAr: String,
    val nameEs: String
) {
    fun localizedName(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> nameEn
        AppLanguage.FR -> nameFr
        AppLanguage.AR -> nameAr
        AppLanguage.ES -> nameEs
    }
}

/**
 * Curated global country directory for Clash of DZ's international leaderboards & clans.
 * Keeps Algerian heritage front-and-center while welcoming players worldwide.
 */
object WorldCountries {
    val all: List<WorldCountry> = listOf(
        WorldCountry("DZ", "🇩🇿", "Algeria", "Algérie", "الجزائر", "Argelia"),
        WorldCountry("FR", "🇫🇷", "France", "France", "فرنسا", "Francia"),
        WorldCountry("GB", "🇬🇧", "United Kingdom", "Royaume-Uni", "بريطانيا", "Reino Unido"),
        WorldCountry("US", "🇺🇸", "United States", "États-Unis", "أمريكا", "Estados Unidos"),
        WorldCountry("CA", "🇨🇦", "Canada", "Canada", "كندا", "Canadá"),
        WorldCountry("ES", "🇪🇸", "Spain", "Espagne", "إسبانيا", "España"),
        WorldCountry("DE", "🇩🇪", "Germany", "Allemagne", "ألمانيا", "Alemania"),
        WorldCountry("IT", "🇮🇹", "Italy", "Italie", "إيطاليا", "Italia"),
        WorldCountry("BE", "🇧🇪", "Belgium", "Belgique", "بلجيكا", "Bélgica"),
        WorldCountry("CH", "🇨🇭", "Switzerland", "Suisse", "سويسرا", "Suiza"),
        WorldCountry("MA", "🇲🇦", "Morocco", "Maroc", "المغرب", "Marruecos"),
        WorldCountry("TN", "🇹🇳", "Tunisia", "Tunisie", "تونس", "Túnez"),
        WorldCountry("EG", "🇪🇬", "Egypt", "Égypte", "مصر", "Egipto"),
        WorldCountry("SA", "🇸🇦", "Saudi Arabia", "Arabie Saoudite", "السعودية", "Arabia Saudita"),
        WorldCountry("AE", "🇦🇪", "UAE", "Émirats", "الإمارات", "Emiratos"),
        WorldCountry("QA", "🇶🇦", "Qatar", "Qatar", "قطر", "Catar"),
        WorldCountry("TR", "🇹🇷", "Turkey", "Turquie", "تركيا", "Turquía"),
        WorldCountry("BR", "🇧🇷", "Brazil", "Brésil", "البرازيل", "Brasil"),
        WorldCountry("JP", "🇯🇵", "Japan", "Japon", "اليابان", "Japón"),
        WorldCountry("KR", "🇰🇷", "South Korea", "Corée du Sud", "كوريا الجنوبية", "Corea del Sur"),
        WorldCountry("AU", "🇦🇺", "Australia", "Australie", "أستراليا", "Australia"),
        WorldCountry("NL", "🇳🇱", "Netherlands", "Pays-Bas", "هولندا", "Países Bajos"),
        WorldCountry("SE", "🇸🇪", "Sweden", "Suède", "السويد", "Suecia"),
        WorldCountry("GL", "🌍", "Global", "Monde", "عالمي", "Global")
    )

    val validCodes: Set<String> = all.map { it.code }.toSet()

    fun byCode(code: String): WorldCountry =
        all.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: all.last()

    fun flagFor(code: String): String = byCode(code).flag

    /**
     * Detects the player's country from device Locale, falling back to Global ("GL")
     * if not in the curated list.
     */
    fun detectFromDeviceLocale(locale: Locale = Locale.getDefault()): String {
        val iso = locale.country.uppercase(Locale.US)
        return if (iso in validCodes) iso else "GL"
    }
}
