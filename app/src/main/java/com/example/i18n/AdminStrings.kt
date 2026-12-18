package com.example.i18n

import com.example.security.AnomalyCode

val AppStrings.navAdmin: String
    get() = when (language) {
        AppLanguage.AR -> "التحكم"
        AppLanguage.EN -> "Admin"
        AppLanguage.FR -> "Admin"
        AppLanguage.ES -> "Admin"
    }

val AppStrings.adminPanelTitle: String
    get() = when (language) {
        AppLanguage.AR -> "لوحة تحكم المالك والأمن"
        AppLanguage.EN -> "Owner & Security Panel"
        AppLanguage.FR -> "Panneau Contrôle & Sécurité"
        AppLanguage.ES -> "Panel de Control y Seguridad"
    }

val AppStrings.adminRoleOwnerBadge: String
    get() = when (language) {
        AppLanguage.AR -> "صاحب اللعبة"
        AppLanguage.EN -> "GAME OWNER"
        AppLanguage.FR -> "PROPRIÉTAIRE"
        AppLanguage.ES -> "PROPIETARIO"
    }

val AppStrings.adminRoleModeratorBadge: String
    get() = when (language) {
        AppLanguage.AR -> "مشرف (أدمين)"
        AppLanguage.EN -> "ADMIN"
        AppLanguage.FR -> "ADMIN"
        AppLanguage.ES -> "ADMIN"
    }

val AppStrings.adminTabBot: String
    get() = when (language) {
        AppLanguage.AR -> "بوت الفحص"
        AppLanguage.EN -> "Sentinel Bot"
        AppLanguage.FR -> "Bot Anti-Triche"
        AppLanguage.ES -> "Bot Antitrampas"
    }

val AppStrings.adminTabPlayers: String
    get() = when (language) {
        AppLanguage.AR -> "اللاعبون"
        AppLanguage.EN -> "Players"
        AppLanguage.FR -> "Joueurs"
        AppLanguage.ES -> "Jugadores"
    }

val AppStrings.adminTabTeam: String
    get() = when (language) {
        AppLanguage.AR -> "المشرفون"
        AppLanguage.EN -> "Admins"
        AppLanguage.FR -> "Équipe"
        AppLanguage.ES -> "Equipo"
    }

val AppStrings.adminMetricPlayers: String
    get() = when (language) {
        AppLanguage.AR -> "الحسابات"
        AppLanguage.EN -> "Accounts"
        AppLanguage.FR -> "Comptes"
        AppLanguage.ES -> "Cuentas"
    }

val AppStrings.adminMetricFlagged: String
    get() = when (language) {
        AppLanguage.AR -> "مشبوهة"
        AppLanguage.EN -> "Flagged"
        AppLanguage.FR -> "Suspects"
        AppLanguage.ES -> "Sospechosos"
    }

val AppStrings.adminMetricBanned: String
    get() = when (language) {
        AppLanguage.AR -> "محظورة"
        AppLanguage.EN -> "Banned"
        AppLanguage.FR -> "Bannis"
        AppLanguage.ES -> "Baneados"
    }

val AppStrings.adminMetricScans: String
    get() = when (language) {
        AppLanguage.AR -> "الفحوصات"
        AppLanguage.EN -> "Scans"
        AppLanguage.FR -> "Analyses"
        AppLanguage.ES -> "Escaneos"
    }

val AppStrings.adminBotActiveTitle: String
    get() = when (language) {
        AppLanguage.AR -> "بوت DZ Sentinel لمكافحة الغش والاختراقات"
        AppLanguage.EN -> "DZ Sentinel Anti-Cheat Bot"
        AppLanguage.FR -> "Bot Anti-Triche DZ Sentinel"
        AppLanguage.ES -> "Bot Antitrampas DZ Sentinel"
    }

val AppStrings.adminBotEnabledLabel: String
    get() = when (language) {
        AppLanguage.AR -> "تشغيل الفحص الدوري التلقائي"
        AppLanguage.EN -> "Periodic automatic scanning"
        AppLanguage.FR -> "Analyse périodique automatique"
        AppLanguage.ES -> "Escaneo periódico automático"
    }

val AppStrings.adminBotIntervalLabel: String
    get() = when (language) {
        AppLanguage.AR -> "الفترة الدورية للفحص (دقيقة):"
        AppLanguage.EN -> "Periodic scan interval (minutes):"
        AppLanguage.FR -> "Intervalle d'analyse (minutes) :"
        AppLanguage.ES -> "Intervalo periódico (minutos):"
    }

val AppStrings.adminBotAutoBanLabel: String
    get() = when (language) {
        AppLanguage.AR -> "حظر تلقائي للحالات الحرجة (خطورة ≥ 85)"
        AppLanguage.EN -> "Auto-ban critical cheats (Risk ≥ 85)"
        AppLanguage.FR -> "Bannissement auto critique (Risque ≥ 85)"
        AppLanguage.ES -> "Baneo automático crítico (Riesgo ≥ 85)"
    }

val AppStrings.adminRunScanNow: String
    get() = when (language) {
        AppLanguage.AR -> "فحص جميع الحسابات الآن"
        AppLanguage.EN -> "Scan All Accounts Now"
        AppLanguage.FR -> "Analyser tous les comptes"
        AppLanguage.ES -> "Escanear cuentas ahora"
    }

val AppStrings.adminScanningNow: String
    get() = when (language) {
        AppLanguage.AR -> "جارٍ فحص الحسابات..."
        AppLanguage.EN -> "Scanning accounts..."
        AppLanguage.FR -> "Analyse en cours..."
        AppLanguage.ES -> "Escaneando cuentas..."
    }

val AppStrings.adminSaveBotSettings: String
    get() = when (language) {
        AppLanguage.AR -> "حفظ إعدادات البوت"
        AppLanguage.EN -> "Save Bot Schedule"
        AppLanguage.FR -> "Enregistrer le bot"
        AppLanguage.ES -> "Guardar ajustes del bot"
    }

fun AppStrings.adminNextScanIn(mins: Long, secs: Long): String = when (language) {
    AppLanguage.AR -> "الفحص الدوري القادم خلال: %02d:%02d".format(mins, secs)
    AppLanguage.EN -> "Next periodic scan in: %02d:%02d".format(mins, secs)
    AppLanguage.FR -> "Prochaine analyse dans : %02d:%02d".format(mins, secs)
    AppLanguage.ES -> "Próximo escaneo en: %02d:%02d".format(mins, secs)
}

val AppStrings.adminBotPausedNote: String
    get() = when (language) {
        AppLanguage.AR -> "الفحص الدوري متوقف مؤقتاً"
        AppLanguage.EN -> "Periodic bot scanning paused"
        AppLanguage.FR -> "Analyse périodique en pause"
        AppLanguage.ES -> "Escaneo periódico en pausa"
    }

val AppStrings.adminScanLogsHeader: String
    get() = when (language) {
        AppLanguage.AR -> "سجل فحوصات البوت (غير قابل للتعديل)"
        AppLanguage.EN -> "Immutable Bot Audit Log"
        AppLanguage.FR -> "Journal immuable du bot"
        AppLanguage.ES -> "Registro inmutable del bot"
    }

val AppStrings.adminNoScansYet: String
    get() = when (language) {
        AppLanguage.AR -> "لم يتم تشغيل أي فحص بعد. اضغط على «فحص جميع الحسابات الآن» للبدء."
        AppLanguage.EN -> "No scans yet. Tap \"Scan All Accounts Now\" to run the first audit."
        AppLanguage.FR -> "Aucune analyse encore. Lancez la première inspection ci-dessus."
        AppLanguage.ES -> "Aún no hay escaneos. Pulsa \"Escanear cuentas ahora\"."
    }

fun AppStrings.adminTriggerLabel(type: String): String = when (language) {
    AppLanguage.AR -> when (type) {
        "periodic_auto" -> "فحص دوري تلقائي"
        "background_job" -> "فحص خلفي دوري"
        else -> "فحص يدوي"
    }
    AppLanguage.EN -> when (type) {
        "periodic_auto" -> "Auto Periodic"
        "background_job" -> "Background Job"
        else -> "Manual Scan"
    }
    AppLanguage.FR -> when (type) {
        "periodic_auto" -> "Périodique auto"
        "background_job" -> "Tâche arrière-plan"
        else -> "Manuel"
    }
    AppLanguage.ES -> when (type) {
        "periodic_auto" -> "Periódico auto"
        "background_job" -> "Segundo plano"
        else -> "Manual"
    }
}

val AppStrings.adminFilterAll: String
    get() = when (language) {
        AppLanguage.AR -> "الكل"
        AppLanguage.EN -> "All"
        AppLanguage.FR -> "Tous"
        AppLanguage.ES -> "Todos"
    }

val AppStrings.adminFilterFlagged: String
    get() = when (language) {
        AppLanguage.AR -> "مشبوه"
        AppLanguage.EN -> "Suspicious"
        AppLanguage.FR -> "Suspects"
        AppLanguage.ES -> "Sospechosos"
    }

val AppStrings.adminFilterBanned: String
    get() = when (language) {
        AppLanguage.AR -> "محظور"
        AppLanguage.EN -> "Banned"
        AppLanguage.FR -> "Bannis"
        AppLanguage.ES -> "Baneados"
    }

fun AppStrings.adminStatusBadge(status: String): String = when (language) {
    AppLanguage.AR -> when (status) {
        "banned" -> "محظور"
        "flagged" -> "تحت المراقبة"
        else -> "نشط"
    }
    AppLanguage.EN -> when (status) {
        "banned" -> "Banned"
        "flagged" -> "Flagged"
        else -> "Active"
    }
    AppLanguage.FR -> when (status) {
        "banned" -> "Banni"
        "flagged" -> "Signalé"
        else -> "Actif"
    }
    AppLanguage.ES -> when (status) {
        "banned" -> "Baneado"
        "flagged" -> "Marcado"
        else -> "Activo"
    }
}

val AppStrings.adminActionFlag: String
    get() = when (language) {
        AppLanguage.AR -> "مراقبة"
        AppLanguage.EN -> "Flag"
        AppLanguage.FR -> "Signaler"
        AppLanguage.ES -> "Marcar"
    }

val AppStrings.adminActionBan: String
    get() = when (language) {
        AppLanguage.AR -> "حظر"
        AppLanguage.EN -> "Ban"
        AppLanguage.FR -> "Bannir"
        AppLanguage.ES -> "Banear"
    }

val AppStrings.adminActionRestore: String
    get() = when (language) {
        AppLanguage.AR -> "تفعيل"
        AppLanguage.EN -> "Restore"
        AppLanguage.FR -> "Rétablir"
        AppLanguage.ES -> "Restaurar"
    }

val AppStrings.adminBanDialogTitle: String
    get() = when (language) {
        AppLanguage.AR -> "حظر حساب اللاعب"
        AppLanguage.EN -> "Suspend Player Account"
        AppLanguage.FR -> "Bannir le joueur"
        AppLanguage.ES -> "Suspender cuenta"
    }

val AppStrings.adminBanReasonLabel: String
    get() = when (language) {
        AppLanguage.AR -> "سبب الحظر (مثال: تعديل الجواهر أو غش)"
        AppLanguage.EN -> "Ban reason (e.g. currency hack detected)"
        AppLanguage.FR -> "Motif du bannissement"
        AppLanguage.ES -> "Motivo del baneo"
    }

val AppStrings.adminAddAdminTitle: String
    get() = when (language) {
        AppLanguage.AR -> "إضافة مشرف (أدمين) جديد"
        AppLanguage.EN -> "Assign New Admin"
        AppLanguage.FR -> "Ajouter un administrateur"
        AppLanguage.ES -> "Añadir administrador"
    }

val AppStrings.adminEmailInputLabel: String
    get() = when (language) {
        AppLanguage.AR -> "بريد Google للمشرف (مثال: friend@gmail.com)"
        AppLanguage.EN -> "Admin Google email"
        AppLanguage.FR -> "E-mail Google de l'admin"
        AppLanguage.ES -> "Correo de Google del admin"
    }

val AppStrings.adminNameInputLabel: String
    get() = when (language) {
        AppLanguage.AR -> "اسم المشرف"
        AppLanguage.EN -> "Admin name / label"
        AppLanguage.FR -> "Nom de l'admin"
        AppLanguage.ES -> "Nombre del admin"
    }

val AppStrings.adminAddAdminBtn: String
    get() = when (language) {
        AppLanguage.AR -> "منح صلاحية الأدمين"
        AppLanguage.EN -> "Grant Admin Access"
        AppLanguage.FR -> "Accorder l'accès Admin"
        AppLanguage.ES -> "Dar acceso de Admin"
    }

val AppStrings.adminOwnerOnlyNote: String
    get() = when (language) {
        AppLanguage.AR -> "صاحب اللعبة فقط يمكنه إضافة أو إزالة المشرفين."
        AppLanguage.EN -> "Only the Game Owner can assign or revoke admins."
        AppLanguage.FR -> "Seul le propriétaire peut ajouter ou retirer des admins."
        AppLanguage.ES -> "Solo el propietario puede añadir o quitar admins."
    }

val AppStrings.adminRevokeBtn: String
    get() = when (language) {
        AppLanguage.AR -> "سحب"
        AppLanguage.EN -> "Revoke"
        AppLanguage.FR -> "Retirer"
        AppLanguage.ES -> "Revocar"
    }

fun AppStrings.anomalyLabel(code: AnomalyCode): String = when (language) {
    AppLanguage.AR -> when (code) {
        AnomalyCode.HIGH_GEMS_ANOMALY -> "تضخم جواهر مشبوه"
        AnomalyCode.HIGH_GOLD_ANOMALY -> "تضخم ذهب مشبوه"
        AnomalyCode.STAR_SUM_MISMATCH -> "تلاعب بعدد النجوم"
        AnomalyCode.CARD_LEVEL_INFLATION -> "ترقية بطاقات غير منطقية"
        AnomalyCode.UNOWNED_SKIN_EXPLOIT -> "مظهر غير مملوك"
        AnomalyCode.VAULT_SEAL_ANOMALY -> "خلل في ختم التشفير"
        AnomalyCode.BOT_FARMING_SPIKE -> "نشاط آلي مفرط"
        AnomalyCode.DEVICE_DEBUG_TAMPER -> "بيئة تصحيح/اختبار"
    }
    AppLanguage.EN -> when (code) {
        AnomalyCode.HIGH_GEMS_ANOMALY -> "Abnormal Gems"
        AnomalyCode.HIGH_GOLD_ANOMALY -> "Abnormal Gold"
        AnomalyCode.STAR_SUM_MISMATCH -> "Star Mismatch"
        AnomalyCode.CARD_LEVEL_INFLATION -> "Card Inflation"
        AnomalyCode.UNOWNED_SKIN_EXPLOIT -> "Unowned Skin"
        AnomalyCode.VAULT_SEAL_ANOMALY -> "Vault Seal Error"
        AnomalyCode.BOT_FARMING_SPIKE -> "Bot Spike"
        AnomalyCode.DEVICE_DEBUG_TAMPER -> "Debug Env"
    }
    AppLanguage.FR -> when (code) {
        AnomalyCode.HIGH_GEMS_ANOMALY -> "Gemmes anormales"
        AnomalyCode.HIGH_GOLD_ANOMALY -> "Or anormal"
        AnomalyCode.STAR_SUM_MISMATCH -> "Étoiles incohérentes"
        AnomalyCode.CARD_LEVEL_INFLATION -> "Cartes suspectes"
        AnomalyCode.UNOWNED_SKIN_EXPLOIT -> "Skin non possédé"
        AnomalyCode.VAULT_SEAL_ANOMALY -> "Sceau coffre invalide"
        AnomalyCode.BOT_FARMING_SPIKE -> "Pic de farming"
        AnomalyCode.DEVICE_DEBUG_TAMPER -> "Mode debug"
    }
    AppLanguage.ES -> when (code) {
        AnomalyCode.HIGH_GEMS_ANOMALY -> "Gemas anómalas"
        AnomalyCode.HIGH_GOLD_ANOMALY -> "Oro anómalo"
        AnomalyCode.STAR_SUM_MISMATCH -> "Estrellas alteradas"
        AnomalyCode.CARD_LEVEL_INFLATION -> "Cartas infladas"
        AnomalyCode.UNOWNED_SKIN_EXPLOIT -> "Aspecto no adquirido"
        AnomalyCode.VAULT_SEAL_ANOMALY -> "Fallo de sello HMAC"
        AnomalyCode.BOT_FARMING_SPIKE -> "Actividad bot"
        AnomalyCode.DEVICE_DEBUG_TAMPER -> "Entorno debug"
    }
}

fun AppStrings.adminScanSuccess(scanned: Int, suspicious: Int): String = when (language) {
    AppLanguage.AR -> "اكتمل الفحص: $scanned حسابات • مشبوهة: $suspicious"
    AppLanguage.EN -> "Scan complete: $scanned accounts • Suspicious: $suspicious"
    AppLanguage.FR -> "Analyse terminée : $scanned comptes • Suspects : $suspicious"
    AppLanguage.ES -> "Escaneo listo: $scanned cuentas • Sospechosas: $suspicious"
}

val AppStrings.adminBotSaved: String
    get() = when (language) {
        AppLanguage.AR -> "تم حفظ إعدادات بوت مكافحة الغش بنجاح!"
        AppLanguage.EN -> "Anti-Cheat Bot schedule saved!"
        AppLanguage.FR -> "Paramètres du bot enregistrés !"
        AppLanguage.ES -> "¡Ajustes del bot guardados!"
    }

val AppStrings.adminPlayerStatusUpdated: String
    get() = when (language) {
        AppLanguage.AR -> "تم تحديث حالة حساب اللاعب!"
        AppLanguage.EN -> "Player account status updated!"
        AppLanguage.FR -> "Statut du joueur mis à jour !"
        AppLanguage.ES -> "¡Estado del jugador actualizado!"
    }

fun AppStrings.adminAddedSuccess(email: String): String = when (language) {
    AppLanguage.AR -> "تمت إضافة المشرف $email بنجاح!"
    AppLanguage.EN -> "Admin access granted to $email!"
    AppLanguage.FR -> "Accès admin accordé à $email !"
    AppLanguage.ES -> "¡Acceso admin otorgado a $email!"
}

fun AppStrings.adminRemovedSuccess(email: String): String = when (language) {
    AppLanguage.AR -> "تم سحب صلاحية المشرف من $email."
    AppLanguage.EN -> "Admin access revoked for $email."
    AppLanguage.FR -> "Accès admin retiré pour $email."
    AppLanguage.ES -> "Acceso admin revocado para $email."
}

val AppStrings.bannedScreenTitle: String
    get() = when (language) {
        AppLanguage.AR -> "تم تعليق الحساب"
        AppLanguage.EN -> "Account Suspended"
        AppLanguage.FR -> "Compte suspendu"
        AppLanguage.ES -> "Cuenta suspendida"
    }

val AppStrings.bannedScreenSubtitle: String
    get() = when (language) {
        AppLanguage.AR -> "تم إيقاف هذا الحساب بواسطة نظام مكافحة الغش أو إدارة Clash of DZ."
        AppLanguage.EN -> "This account has been suspended by Clash of DZ Anti-Cheat or moderation."
        AppLanguage.FR -> "Ce compte a été suspendu par le système anti-triche ou la modération."
        AppLanguage.ES -> "Esta cuenta ha sido suspendida por el sistema antitrampas o moderación."
    }
