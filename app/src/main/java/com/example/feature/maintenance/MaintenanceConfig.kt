package com.example.feature.maintenance

import com.example.i18n.AppLanguage

data class MaintenanceConfig(
    val enabled: Boolean = false,
    val messageAr: String = "",
    val messageEn: String = "",
    val messageFr: String = "",
    val messageEs: String = "",
    val updatedByEmail: String = ""
) {
    fun messageFor(language: AppLanguage): String {
        val custom = when (language) {
            AppLanguage.AR -> messageAr
            AppLanguage.EN -> messageEn
            AppLanguage.FR -> messageFr
            AppLanguage.ES -> messageEs
        }.trim()
        if (custom.isNotEmpty()) return custom
        return defaultMessageFor(language)
    }

    companion object {
        fun defaultTitleFor(language: AppLanguage): String = when (language) {
            AppLanguage.AR -> "اللعبة في وضع الصيانة"
            AppLanguage.EN -> "Under Maintenance"
            AppLanguage.FR -> "Maintenance en cours"
            AppLanguage.ES -> "En mantenimiento"
        }

        fun defaultMessageFor(language: AppLanguage): String = when (language) {
            AppLanguage.AR -> "نقوم حالياً بتحديث وتحسين Clash of DZ لتقديم تجربة أفضل. يرجى العودة بعد قليل!"
            AppLanguage.EN -> "We are currently upgrading Clash of DZ for a better battle experience. Please check back shortly!"
            AppLanguage.FR -> "Nous améliorons actuellement Clash of DZ pour une meilleure expérience. Revenez très vite !"
            AppLanguage.ES -> "Estamos mejorando Clash of DZ para ofrecerte una mejor experiencia. ¡Vuelve pronto!"
        }

        @Suppress("unused")
        fun ownerBypassNoteFor(language: AppLanguage): String = when (language) {
            AppLanguage.AR -> "وضع الصيانة مفعّل حالياً (أنت متصل بصفتك المالك)"
            AppLanguage.EN -> "Maintenance mode is active (Owner access enabled)"
            AppLanguage.FR -> "Mode maintenance actif (Accès propriétaire)"
            AppLanguage.ES -> "Modo mantenimiento activo (Acceso de propietario)"
        }
    }
}
