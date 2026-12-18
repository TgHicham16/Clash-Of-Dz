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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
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
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.HeritageGold

const val CURRENT_LEGAL_CONSENT_VERSION = "2026.1"

private data class LegalClause(
    val title: String,
    val body: String
)

private fun legalClausesFor(language: AppLanguage): List<LegalClause> = when (language) {
    AppLanguage.AR -> listOf(
        LegalClause(
            "1. شروط الاستخدام واللعب النزيه (EULA)",
            "بدخولك إلى لعبة Clash of DZ، فإنك توافق على اللعب النزيه واحترام القوانين الدولية. الذهب والجواهر وعناصر اللعبة هي عناصر افتراضية رقمية لا تحمل قيمة نقدية حقيقية ولا يمكن استبدالها بأموال. يحق لإدارة اللعبة تعليق أو حظر أي حساب يمارس الغش أو التلاعب أو الاختراق."
        ),
        LegalClause(
            "2. سياسة الخصوصية العالمية (GDPR / CCPA / القانون 18-07)",
            "نحترم خصوصيتك في جميع الدول (الاتحاد الأوروبي، المملكة المتحدة، الولايات المتحدة، الجزائر والعالم). نجمع فقط بيانات الحساب الضرورية (معرّف Google والبريد الإلكتروني، وتقدمك في اللعبة، والمعلومات الاختيارية التي تضيفها في ملفك مثل الاسم، اللقب، العمر، الجنس، الصورة، والأصدقاء). لا نبيع بياناتك الشخصية أبداً، ويمكنك تعديل ملفك أو حذف حسابك نهائياً في أي وقت من صفحة حسابي."
        ),
        LegalClause(
            "3. المشتريات داخل التطبيق والإعلانات",
            "تتم عمليات شحن الجواهر حصرياً عبر نظام الدفع الرسمي Google Play Billing وتخضع لسياسة الاسترداد الخاصة بمتجر Google Play. قد تعرض اللعبة إعلانات بمكافأة اختيارية عبر Google AdMob وفق سياسات الخصوصية والإعلان الدولية."
        ),
        LegalClause(
            "4. الأهلية العمرية وموافقة الولي (COPPA / GDPR-K)",
            "تُقرّ بأنك بلغت السن القانوني للموافقة الرقمية في بلدك (13 إلى 16 عاماً حسب الدولة) أو أنك تستخدم اللعبة بموافقة وإشراف ولي أمرك القانوني."
        ),
        LegalClause(
            "5. الملكية الفكرية وإخلاء المسؤولية",
            "جميع حقوق العلامة والكود والموسيقى التراثية الأصلية الخالية من حقوق الطبع محفوظة لـ Clash of DZ. تُقدَّم اللعبة كما هي (As-Is) مع سعينا الدائم لاستقرار الخدمة، ولا يتحمل المطور أي أضرار غير مباشرة ناتجة عن انقطاع الشبكة أو سوء الاستخدام."
        )
    )
    AppLanguage.FR -> listOf(
        LegalClause(
            "1. Conditions d'utilisation & Fair-Play (CLUF)",
            "En accédant à Clash of DZ, vous acceptez un jeu équitable conforme aux lois applicables. L'Or, les Gemmes et objets en jeu sont des biens virtuels sans valeur monétaire réelle et non transférables. L'équipe se réserve le droit de suspendre ou bannir tout compte impliqué dans la triche, le piratage ou des abus."
        ),
        LegalClause(
            "2. Politique de confidentialité mondiale (RGPD / CCPA / Loi 18-07)",
            "Nous protégeons vos données dans tous les pays (UE/RGPD, Royaume-Uni, États-Unis/CCPA, Algérie/Loi 18-07 et international). Nous collectons uniquement les données nécessaires (identifiant/e-mail Google, progression, informations facultatives du profil, amis et succès). Nous ne vendons jamais vos données. Vous pouvez modifier ou supprimer définitivement votre compte à tout moment depuis l'onglet Profil."
        ),
        LegalClause(
            "3. Achats intégrés & Publicités",
            "Les recharges de Gemmes sont traitées exclusivement via Google Play Billing et soumises aux conditions de remboursement de Google Play. Les publicités récompensées optionnelles sont diffusées via Google AdMob."
        ),
        LegalClause(
            "4. Âge légal & Accord parental (COPPA / RGPD)",
            "Vous confirmez avoir atteint l'âge minimum requis pour le consentement numérique dans votre pays (13 à 16 ans selon la région) ou disposer de l'autorisation de votre parent ou tuteur légal."
        ),
        LegalClause(
            "5. Propriété intellectuelle & Limitation de responsabilité",
            "Clash of DZ, son code et ses compositions originales libres de droits sont protégés. Le service est fourni « en l'état » ; dans les limites prévues par la loi, l'éditeur décline toute responsabilité pour les dommages indirects ou interruptions réseau."
        )
    )
    AppLanguage.ES -> listOf(
        LegalClause(
            "1. Términos de Servicio y Juego Limpio (EULA)",
            "Al jugar Clash of DZ aceptas cumplir las normas de juego justo. El Oro, las Gemas y objetos virtuales no tienen valor monetario real ni son transferibles. Podemos suspender o bloquear cuentas que hagan trampa, manipulen datos o incumplan estas normas."
        ),
        LegalClause(
            "2. Política de Privacidad Global (GDPR / CCPA / Ley 18-07)",
            "Cumplimos con las leyes de privacidad internacionales (UE, Reino Unido, EE. UU., Argelia y resto del mundo). Recopilamos solo los datos necesarios (cuenta de Google, progreso, datos opcionales del perfil, amigos y logros). Nunca vendemos tus datos personales y puedes editar o eliminar tu cuenta definitivamente desde tu Perfil."
        ),
        LegalClause(
            "3. Compras dentro de la app y Anuncios",
            "Las recargas de Gemas se procesan únicamente mediante Google Play Billing bajo las políticas de reembolso de Google Play. Los anuncios con recompensa opcionales son gestionados por Google AdMob."
        ),
        LegalClause(
            "4. Edad mínima y Consentimiento parental (COPPA / GDPR)",
            "Confirmas que cumples la edad mínima de consentimiento digital en tu país (13 a 16 años según jurisdicción) o cuentas con la autorización de tu padre, madre o tutor legal."
        ),
        LegalClause(
            "5. Propiedad Intelectual y Limitación de Responsabilidad",
            "Clash of DZ, su código y su música original libre de derechos pertenecen a su desarrollador. El juego se ofrece «tal cual» y el desarrollador no responde por daños indirectos o cortes de conexión."
        )
    )
    AppLanguage.EN -> listOf(
        LegalClause(
            "1. Global Terms of Service & Fair Play (EULA)",
            "By entering Clash of DZ, you agree to play fairly and comply with applicable laws. Gold, Gems, and in-game items are virtual digital goods with no real-world monetary value and are non-transferable. We reserve the right to flag, suspend, or ban accounts engaged in cheating, tampering, or abuse."
        ),
        LegalClause(
            "2. Worldwide Privacy Policy (GDPR / UK GDPR / CCPA / Law 18-07)",
            "We respect player privacy across all jurisdictions (EU, UK, US, Algeria, and worldwide). We collect only necessary account data (Google Sign-In UID/email, game progress, optional profile details you enter, friends list, and achievements). We never sell personal data. You may edit your details or permanently delete your account and cloud data anytime from Profile."
        ),
        LegalClause(
            "3. In-App Purchases & Rewarded Advertisements",
            "All Gem recharges are processed exclusively through Google Play Billing and governed by Google Play's refund terms. Optional rewarded video ads are served via Google AdMob under international ad-privacy standards."
        ),
        LegalClause(
            "4. Age Eligibility & Parental Consent (COPPA / GDPR-K)",
            "You confirm that you meet the minimum digital consent age in your country (typically 13–16 depending on jurisdiction) or have explicit permission and supervision from a parent or legal guardian."
        ),
        LegalClause(
            "5. Intellectual Property & Limitation of Liability",
            "Clash of DZ, its software, and its original royalty-free Algerian heritage soundtrack are protected works. The service is provided \"as is\" without warranty; to the maximum extent permitted by law, the developer is not liable for indirect damages or network outages."
        )
    )
}

@Composable
fun LegalConsentScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAcceptTerms: () -> Unit
) {
    var acceptedChecked by remember { mutableStateOf(false) }
    val clauses = remember(selectedLanguage) { legalClausesFor(selectedLanguage) }

    val title = when (selectedLanguage) {
        AppLanguage.AR -> "الشروط العامة وسياسة الخصوصية"
        AppLanguage.FR -> "Conditions Générales & Confidentialité"
        AppLanguage.ES -> "Términos Globales y Privacidad"
        AppLanguage.EN -> "Global Terms & Privacy Policy"
    }
    val subtitle = when (selectedLanguage) {
        AppLanguage.AR -> "مطلوب الموافقة قبل بدء اللعب — متوافق مع القوانين الدولية (GDPR / CCPA / القانون 18-07)"
        AppLanguage.FR -> "Acceptation requise avant de jouer — Conforme aux lois internationales (RGPD / CCPA)"
        AppLanguage.ES -> "Aceptación requerida antes de jugar — Cumple leyes globales (GDPR / CCPA)"
        AppLanguage.EN -> "Required before playing — Worldwide compliance (GDPR / CCPA / COPPA / Law 18-07)"
    }
    val checkboxLabel = when (selectedLanguage) {
        AppLanguage.AR -> "قرأت وأوافق على الشروط العامة وسياسة الخصوصية العالمية وإقرار السن القانوني (الإصدار $CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.FR -> "J'ai lu et j'accepte les Conditions Générales, la Politique de Confidentialité et la notice d'âge (v$CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.ES -> "He leído y acepto los Términos Globales, la Política de Privacidad y el aviso de edad (v$CURRENT_LEGAL_CONSENT_VERSION)."
        AppLanguage.EN -> "I have read and agree to the Global Terms of Service, Privacy Policy, and Age Notice (v$CURRENT_LEGAL_CONSENT_VERSION)."
    }
    val acceptBtnLabel = when (selectedLanguage) {
        AppLanguage.AR -> "أوافق وأدخل اللعبة"
        AppLanguage.FR -> "Accepter et jouer"
        AppLanguage.ES -> "Aceptar y jugar"
        AppLanguage.EN -> "Accept & Enter Clash of DZ"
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
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top language selector so global players can read in EN / FR / AR / ES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    val active = lang == selectedLanguage
                    Surface(
                        onClick = { onSelectLanguage(lang) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) HeritageGold else Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(
                            1.dp,
                            if (active) HeritageGold else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("legal_lang_${lang.code}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) CasbahDeepNavy else Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Header Crest
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, HeritageGold.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(AtlasEmerald.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = title,
                                tint = AtlasEmerald,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = CasbahCobalt,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Scrollable clauses
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        clauses.forEach { clause ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = clause.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = clause.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Explicit Legal Consent Checkbox
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (acceptedChecked) AtlasEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
    }
}

@Composable
fun LegalTermsReviewDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val clauses = remember(language) { legalClausesFor(language) }
    val title = when (language) {
        AppLanguage.AR -> "البنود القانونية والخصوصية (v$CURRENT_LEGAL_CONSENT_VERSION)"
        AppLanguage.FR -> "Conditions & Confidentialité (v$CURRENT_LEGAL_CONSENT_VERSION)"
        AppLanguage.ES -> "Términos y Privacidad (v$CURRENT_LEGAL_CONSENT_VERSION)"
        AppLanguage.EN -> "Legal Terms & Privacy (v$CURRENT_LEGAL_CONSENT_VERSION)"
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
