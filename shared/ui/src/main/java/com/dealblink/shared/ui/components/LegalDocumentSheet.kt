package com.dealblink.shared.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealblink.shared.core.config.AppConfig

enum class LegalDocType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE
}

private data class LegalSection(
    val heading: String,
    val body: String
)

/**
 * In-app legal policy viewer for Privacy Policy and Terms of Service with 1-tap handoff
 * to the hosted web document (`AppConfig.PRIVACY_POLICY_URL` / `TERMS_OF_SERVICE_URL`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    docType: LegalDocType,
    onOpenWeb: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPrivacy = docType == LegalDocType.PRIVACY_POLICY
    val title = if (isPrivacy) "Privacy Policy" else "Terms of Service"
    val webUrl = if (isPrivacy) AppConfig.PRIVACY_POLICY_URL else AppConfig.TERMS_OF_SERVICE_URL
    val sections = if (isPrivacy) privacyPolicySections() else termsOfServiceSections()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPrivacy) Icons.Outlined.PrivacyTip else Icons.Outlined.Gavel,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${AppConfig.APP_BRAND_NAME} & ${AppConfig.PARTNER_BRAND_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { section ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppPrimaryButton(
                    text = "Open Full Document on Web",
                    onClick = { onOpenWeb(webUrl) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.AutoMirrored.Outlined.OpenInNew
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun privacyPolicySections(): List<LegalSection> {
    val brand = AppConfig.APP_BRAND_NAME
    val partner = AppConfig.PARTNER_BRAND_NAME
    val email = AppConfig.SUPPORT_EMAIL
    return listOf(
        LegalSection(
            heading = "1. Data We Collect",
            body = "$brand and $partner collect only the information needed to power nearby deal discovery and partner storefronts: account details (name, email, phone), foreground approximate or precise location while you use the app, saved browsing areas and bookmarks, partner storefront details/photos/optional business registration IDs (GSTIN/Shop Act/Udyam), and anonymized crash diagnostics."
        ),
        LegalSection(
            heading = "2. Foreground Location Only",
            body = "We NEVER track your location in the background. Location is accessed strictly while the app is open to measure distances to nearby shops and live deals. You can browse as a guest or pick any area manually without granting GPS permission."
        ),
        LegalSection(
            heading = "3. How Data Is Used & Trusted Processors",
            body = "We never sell your personal data. Core infrastructure is powered by Google Firebase (Authentication, Cloud Firestore, Storage, Crashlytics) and Google Maps & Places API. Verified shop listings, hours, and active promotions are publicly visible to shoppers."
        ),
        LegalSection(
            heading = "4. Your Rights (DPDP Act 2023) & Account Deletion",
            body = "You can access, update, or permanently delete your account anytime inside Profile -> Delete Account (with password re-authentication) or via ${AppConfig.ACCOUNT_DELETION_INFO_URL}. Deletion permanently removes your profile, saved addresses, and bookmarks, and deactivates partner storefronts and listings."
        ),
        LegalSection(
            heading = "5. Grievance & Privacy Support",
            body = "For privacy requests, data erasure, or grievance redressal under India's Digital Personal Data Protection Act, 2023, contact our Grievance Officer at $email."
        )
    )
}

private fun termsOfServiceSections(): List<LegalSection> {
    val brand = AppConfig.APP_BRAND_NAME
    val partner = AppConfig.PARTNER_BRAND_NAME
    val email = AppConfig.SUPPORT_EMAIL
    return listOf(
        LegalSection(
            heading = "1. Role of $brand (O2O Discovery Platform)",
            body = "$brand connects walk-in shoppers with independent local shops, malls, and service providers. $brand is strictly a discovery platform—we do not sell merchandise, process payments, or provide delivery. All purchases occur directly in-store with the merchant."
        ),
        LegalSection(
            heading = "2. Shopper Guidelines",
            body = "Offers, flash sales, stock availability, and store hours are published directly by local partners. Please check deal validity, expiry countdowns, and in-store terms before visiting."
        ),
        LegalSection(
            heading = "3. Partner Obligations & Shop Verification",
            body = "Merchants using $partner must publish accurate prices, genuine discounts, lawful business details, and authentic media. New shops start in Pending Review and appear publicly only after moderation approval (Verified). Misleading promotions or policy violations may result in Rejection or Suspension."
        ),
        LegalSection(
            heading = "4. Acceptable Use & Account Deletion",
            body = "Abusive scraping, impersonation, fraudulent offers, or attempts to bypass platform security are prohibited. You may delete your account permanently at any time from in-app Profile settings."
        ),
        LegalSection(
            heading = "5. Governing Law & Contact",
            body = "These terms are governed by the laws of India. Questions, merchant support, or legal notices can be sent to $email."
        )
    )
}
