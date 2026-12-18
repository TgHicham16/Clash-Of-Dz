package com.example.ui.legal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.ui.common.LanguageIconPicker
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.HeritageGold

const val CURRENT_LEGAL_CONSENT_VERSION = "2026.1"

private enum class LegalDocSection { ALL, TERMS, PRIVACY }

private data class LegalClause(
    val title: String,
    val body: String,
    val isPrivacy: Boolean
)

private fun legalClausesFor(language: AppLanguage): List<LegalClause> = when (language) {
    AppLanguage.AR -> listOf(
        LegalClause(
            "1. شروط الاستخدام واللعب النزيه (EULA)",
            "بدخولك إلى لعبة Clash of DZ، فإنك توافق على اللعب النزيه واحترام القوانين الدولية. الذهب والجواهر وعناصر اللعبة هي عناصر افتراضية رقمية لا تحمل قيمة نقدية حقيقية ولا يمكن استبدالها بأموال. يحق لإدارة اللعبة تعليق أو حظر أي حساب يمارس الغش أو التلاعب أو الاختراق.",
            isPrivacy = false
        ),
        LegalClause(
            "2. سياسة الخصوصية العالمية (GDPR / CCPA / القانون 18-07)",
            "نحترم خصوصيتك في جميع الدول (الاتحاد الأوروبي، المملكة المتحدة، الولايات المتحدة، الجزائر والعالم). نجمع فقط بيانات الحساب الضرورية (معرّف Google والبريد الإلكتروني، وتقدمك في اللعبة، والبلد والمعلومات الاختيارية في ملفك). لا نبيع بياناتك الشخصية أبداً، ويمكنك تعديل ملفك أو حذف حسابك نهائياً في أي وقت من صفحة حسابي.",
            isPrivacy = true
        ),
        LegalClause(
            "3. المشتريات داخل التطبيق والإعلانات",
            "تتم عمليات شحن الجواهر حصرياً عبر نظام الدفع الرسمي Google Play Billing وتخضع لسياسة الاسترداد الخاصة بمتجر Google Play. قد تعرض اللعبة إعلانات بمكافأة اختيارية عبر Google AdMob وفق سياسات الخصوصية والإعلان الدولية.",
            isPrivacy = false
        ),
        LegalClause(
            "4. الأهلية العمرية وموافقة الولي (COPPA / GDPR-K)",
            "تُقرّ بأنك بلغت السن القانوني للموافقة الرقمية في بلدك (13 إلى 16 عاماً حسب الدولة) أو أنك تستخدم اللعبة بموافقة وإشراف ولي أمرك القانوني.",
            isPrivacy = true
        ),
        LegalClause(
            "5. الملكية الفكرية وإخلاء المسؤولية",
            "جميع حقوق العلامة والكود والموسيقى التراثية الأصلية الخالية من حقوق الطبع محفوظة لـ Clash of DZ. تُقدَّم اللعبة كما هي (As-Is) دون أي ضمانات غير مباشرة ناتجة عن انقطاع الشبكة أو سوء الاستخدام.",
            isPrivacy = false
        )
    )
    AppLanguage.FR -> listOf(
        LegalClause(
            "1. Conditions d'utilisation & Fair-Play (CLUF)",
            "En accédant à Clash of DZ, vous acceptez un jeu équitable conforme aux lois applicables. L'Or, les Gemmes et objets en jeu sont des biens virtuels sans valeur monétaire réelle et non transférables. L'équipe se réserve le droit de suspendre ou bannir tout compte impliqué dans la triche ou le piratage.",
            isPrivacy = false
        ),
        LegalClause(
            "2. Politique de confidentialité mondiale (RGPD / CCPA / Loi 18-07)",
            "Nous protégeons vos données dans tous les pays (UE/RGPD, Royaume-Uni, États-Unis/CCPA, Algérie/Loi 18-07). Nous collectons uniquement les données nécessaires (compte Google, progression, pays et informations facultatives du profil). Nous ne vendons jamais vos données et vous pouvez supprimer définitivement votre compte depuis l'onglet Profil.",
            isPrivacy = true
        ),
        LegalClause(
            "3. Achats intégrés & Publicités",
            "Les recharges de Gemmes sont traitées exclusivement via Google Play Billing et soumises aux conditions de remboursement de Google Play. Les publicités récompensées optionnelles sont diffusées via Google AdMob.",
            isPrivacy = false
        ),
        LegalClause(
            "4. Âge légal & Accord parental (COPPA / RGPD)",
            "Vous confirmez avoir atteint l'âge minimum requis pour le consentement numérique dans votre pays (13 à 16 ans selon la région) ou disposer de l'autorisation de votre parent ou tuteur légal.",
            isPrivacy = true
        ),
        LegalClause(
            "5. Propriété intellectuelle & Responsabilité",
            "Clash of DZ, son code et ses compositions originales libres de droits sont protégés. Le service est fourni « en l'état » ; dans les limites prévues par la loi, l'éditeur décline toute responsabilité pour les dommages indirects.",
            isPrivacy = false
        )
    )
    AppLanguage.ES -> listOf(
        LegalClause(
            "1. Términos de Servicio y Juego Limpio (EULA)",
            "Al jugar Clash of DZ aceptas cumplir las normas de juego justo. El Oro, las Gemas y objetos virtuales no tienen valor monetario real ni son transferibles. Podemos suspender o bloquear cuentas que hagan trampa o manipulen datos.",
            isPrivacy = false
        ),
        LegalClause(
            "2. Política de Privacidad Global (GDPR / CCPA / Ley 18-07)",
            "Cumplimos con las leyes de privacidad internacionales (UE, Reino Unido, EE. UU., Argelia y resto del mundo). Recopilamos solo datos necesarios (cuenta Google, progreso, país y perfil opcional). Nunca vendemos tus datos y puedes eliminar tu cuenta desde tu Perfil.",
            isPrivacy = true
        ),
        LegalClause(
            "3. Compras dentro de la app y Anuncios",
            "Las recargas de Gemas se procesan únicamente mediante Google Play Billing bajo las políticas de reembolso de Google Play. Los anuncios con recompensa opcionales son gestionados por Google AdMob.",
            isPrivacy = false
        ),
        LegalClause(
            "4. Edad mínima y Consentimiento parental (COPPA / GDPR)",
            "Confirmas que cumples la edad mínima de consentimiento digital en tu país (13 a 16 años) o cuentas con la autorización de tu padre, madre o tutor legal.",
            isPrivacy = true
        ),
        LegalClause(
            "5. Propiedad Intelectual y Responsabilidad",
            "Clash of DZ, su código y su música original libre de derechos pertenecen a su desarrollador. El juego se ofrece «tal cual» sin responsabilidad por daños indirectos.",
            isPrivacy = false
        )
    )
    AppLanguage.EN -> listOf(
        LegalClause(
            "1. Global Terms of Service & Fair Play (EULA)",
            "By entering Clash of DZ, you agree to play fairly and comply with applicable laws. Gold, Gems, and in-game items are virtual goods with no real-world monetary value and are non-transferable. We reserve the right to flag, suspend, or ban accounts engaged in cheating or tampering.",
            isPrivacy = false
        ),
        LegalClause(
            "2. Worldwide Privacy Policy (GDPR / UK GDPR / CCPA / Law 18-07)",
            "We respect player privacy worldwide (EU, UK, US, Algeria, and globally). We collect only essential account data (Google Sign-In UID/email, game progress, country, optional profile info, friends, and clans). We never sell personal data, and you can permanently delete your account anytime from Profile.",
            isPrivacy = true
        ),
        LegalClause(
            "3. In-App Purchases & Rewarded Advertisements",
            "All Gem recharges are processed exclusively through Google Play Billing under Google Play refund policies. Optional rewarded video ads are served via Google AdMob under international privacy standards.",
            isPrivacy = false
        ),
        LegalClause(
            "4. Age Eligibility & Parental Consent (COPPA / GDPR-K)",
            "You confirm that you meet the minimum digital consent age in your country (typically 13–16) or have explicit permission and supervision from a parent or legal guardian.",
            isPrivacy = true
        ),
        LegalClause(
            "5. Intellectual Property & Limitation of Liability",
            "Clash of DZ, its software, and its original royalty-free Algerian heritage soundtrack are protected works. The service is provided \"as is\" without warranty to the maximum extent permitted by law.",
            isPrivacy = false
        )
    )
}

/**
 * Compact, uncluttered Legal Consent Gate.
 * Shows a concise 2-line notice + clickable links to open full Terms of Service or Privacy Policy on demand.
 */
@Composable
fun LegalConsentScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAcceptTerms: () -> Unit
) {
    var acceptedChecked by remember { mutableStateOf(false) }
    var openDocSection by remember { mutableStateOf<LegalDocSection?>(null) }

    val title = when (selectedLanguage) {
        AppLanguage.AR -> "مرحباً بك في Clash of DZ"
        AppLanguage.FR -> "Bienvenue dans Clash of DZ"
        AppLanguage.ES -> "Bienvenido a Clash of DZ"
        AppLanguage.EN -> "Welcome to Clash of DZ"
    }
    val shortSummary = when (selectedLanguage) {
        AppLanguage.AR -> "للمتابعة بأمان، يرجى الموافقة على شروط الاستخدام وسياسة الخصوصية العالمية (GDPR / CCPA / القانون 18-07). يمكنك قراءة التفاصيل بالضغط على الروابط أدناه."
        AppLanguage.FR -> "Pour jouer en toute sécurité, veuillez accepter nos Conditions d'utilisation et notre Politique de confidentialité (RGPD / CCPA). Touchez un lien pour lire le texte complet."
        AppLanguage.ES -> "Para comenzar, acepta los Términos de Servicio y la Política de Privacidad global (GDPR / CCPA). Toca cualquier enlace para leer el texto completo."
        AppLanguage.EN -> "Before entering the arena, please accept our Global Terms of Service and Privacy Policy (GDPR / CCPA / Law 18-07). Tap a link below if you wish to read the full text."
    }
    val termsLinkLabel = when (selectedLanguage) {
        AppLanguage.AR -> "قراءة شروط الاستخدام (EULA)"
        AppLanguage.FR -> "Lire les Conditions (CLUF)"
        AppLanguage.ES -> "Leer Términos (EULA)"
        AppLanguage.EN -> "Read Terms of Service"
    }
    val privacyLinkLabel = when (selectedLanguage) {
        AppLanguage.AR -> "قراءة سياسة الخصوصية"
        AppLanguage.FR -> "Lire la Confidentialité"
        AppLanguage.ES -> "Leer Privacidad"
        AppLanguage.EN -> "Read Privacy Policy"
    }
    val checkboxLabel = when (selectedLanguage) {
        AppLanguage.AR -> "أوافق على الشروط وسياسة الخصوصية وإقرار السن القانوني (v$CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.FR -> "J'accepte les Conditions, la Confidentialité et la notice d'âge (v$CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.ES -> "Acepto los Términos, la Privacidad y el aviso de edad (v$CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.EN -> "I accept the Terms of Service, Privacy Policy & Age Notice (v$CURRENT_LEGAL_CONSENT_VERSION)."
    }
    val acceptBtnLabel = when (selectedLanguage) {
        AppLanguage.AR -> "موافق — ابدأ اللعب"
        AppLanguage.FR -> "Accepter et entrer"
        AppLanguage.ES -> "Aceptar y entrar"
        AppLanguage.EN -> "Accept & Continue"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CasbahDeepNavy, Color(0xFF142A42), MaterialTheme.colorScheme.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Single-icon language picker in top-end corner (zero clutter!)
        LanguageIconPicker(
            selectedLanguage = selectedLanguage,
            onSelectLanguage = onSelectLanguage,
            darkSurface = true,
            testTagPrefix = "legal_lang",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Compact centered legal card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.3.dp, HeritageGold.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AtlasEmerald.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = title,
                        tint = AtlasEmerald,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = shortSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Clickable links that open the full text on demand
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openDocSection = LegalDocSection.TERMS },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CasbahCobalt.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_terms_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = CasbahCobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = termsLinkLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = CasbahCobalt,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    OutlinedButton(
                        onClick = { openDocSection = LegalDocSection.PRIVACY },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AtlasEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_privacy_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = AtlasEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = privacyLinkLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasEmerald,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Explicit consent checkbox
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (acceptedChecked) AtlasEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.2.dp,
                        if (acceptedChecked) AtlasEmerald else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { acceptedChecked = !acceptedChecked }
                        .testTag("legal_consent_checkbox_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = acceptedChecked,
                            onCheckedChange = { acceptedChecked = it },
                            colors = CheckboxDefaults.colors(checkedColor = AtlasEmerald),
                            modifier = Modifier.testTag("legal_consent_checkbox")
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = checkboxLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onAcceptTerms,
                    enabled = acceptedChecked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AtlasEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("accept_legal_terms_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = acceptBtnLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    val section = openDocSection
    if (section != null) {
        LegalTermsReviewDialog(
            language = selectedLanguage,
            filterSection = section,
            onDismiss = { openDocSection = null }
        )
    }
}

@Composable
fun LegalTermsReviewDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    LegalTermsReviewDialog(
        language = language,
        filterSection = LegalDocSection.ALL,
        onDismiss = onDismiss
    )
}

@Composable
private fun LegalTermsReviewDialog(
    language: AppLanguage,
    filterSection: LegalDocSection,
    onDismiss: () -> Unit
) {
    val clauses = remember(language, filterSection) {
        val all = legalClausesFor(language)
        when (filterSection) {
            LegalDocSection.ALL -> all
            LegalDocSection.TERMS -> all.filter { !it.isPrivacy }
            LegalDocSection.PRIVACY -> all.filter { it.isPrivacy }
        }
    }
    val title = when (language) {
        AppLanguage.AR -> when (filterSection) {
            LegalDocSection.TERMS -> "شروط الاستخدام واللعب النزيه"
            LegalDocSection.PRIVACY -> "سياسة الخصوصية العالمية"
            LegalDocSection.ALL -> "البنود القانونية والخصوصية (v$CURRENT_LEGAL_CONSENT_VERSION)"
        }
        AppLanguage.FR -> when (filterSection) {
            LegalDocSection.TERMS -> "Conditions d'utilisation (CLUF)"
            LegalDocSection.PRIVACY -> "Politique de confidentialité"
            LegalDocSection.ALL -> "Conditions & Confidentialité (v$CURRENT_LEGAL_CONSENT_VERSION)"
        }
        AppLanguage.ES -> when (filterSection) {
            LegalDocSection.TERMS -> "Términos de Servicio (EULA)"
            LegalDocSection.PRIVACY -> "Política de Privacidad Global"
            LegalDocSection.ALL -> "Términos y Privacidad (v$CURRENT_LEGAL_CONSENT_VERSION)"
        }
        AppLanguage.EN -> when (filterSection) {
            LegalDocSection.TERMS -> "Global Terms of Service (EULA)"
            LegalDocSection.PRIVACY -> "Worldwide Privacy Policy"
            LegalDocSection.ALL -> "Legal Terms & Privacy (v$CURRENT_LEGAL_CONSENT_VERSION)"
        }
    }
    val closeText = when (language) {
        AppLanguage.AR -> "إغلاق"
        AppLanguage.FR -> "Fermer"
        AppLanguage.ES -> "Cerrar"
        AppLanguage.EN -> "Close"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Shield, contentDescription = title, tint = AtlasEmerald) },
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                clauses.forEach { clause ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = clause.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = clause.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(closeText)
            }
        }
    )
}
