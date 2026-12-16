package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.VoxTheme

object LegalPolicyConfig {
    const val CURRENT_POLICY_VERSION = "1.0"
    const val VOX_POLICY_URL = "https://daj18801-lab.github.io/vox-legal/"
}

enum class LegalPolicyType {
    TERMS_OF_SERVICE,
    PRIVACY_POLICY
}

object PolicyAcceptancePrefs {
    private const val PREFS_NAME = "vox_legal_policy_prefs"
    private const val KEY_PENDING_POLICY_VERSION = "pending_accepted_policy_version"

    fun markPendingAcceptance(context: Context, version: String = LegalPolicyConfig.CURRENT_POLICY_VERSION) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PENDING_POLICY_VERSION, version)
                .apply()
        }
    }

    fun getPendingAcceptanceVersion(context: Context): String {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PENDING_POLICY_VERSION, "")
                .orEmpty()
        }.getOrDefault("")
    }

    fun clearPendingAcceptance(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_PENDING_POLICY_VERSION)
                .apply()
        }
    }
}

fun openVoxPolicyWebsite(context: Context) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LegalPolicyConfig.VOX_POLICY_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Unable to open VOX Policy page right now.", Toast.LENGTH_SHORT).show()
    }
}

private data class PolicySection(
    val heading: String,
    val body: String
)

private val termsOfServiceSections = listOf(
    PolicySection(
        heading = "1. Acceptance & Age Requirement (13+)",
        body = "By creating an account or using VOX, you confirm that you are at least 13 years of age (or the minimum age required in your country) and agree to be bound by these Terms of Service and our Privacy Policy. Certain age-restricted areas or features may require 18+ verification."
    ),
    PolicySection(
        heading = "2. Account Security & Responsibility",
        body = "You are responsible for all activity under your signed-in Google account and any profile, handle, messages, voice broadcasts, or media you share on VOX. Do not impersonate others, attempt to bypass bans or suspensions, or share account credentials."
    ),
    PolicySection(
        heading = "3. Community Conduct & Live Audio/Video",
        body = "VOX provides Push-to-Talk (PTT), voice calls, video streams, chat rooms, private messages, posts, and stories. You agree not to post, transmit, or broadcast unlawful, abusive, harassing, hateful, sexually explicit non-consensual, violent, threatening, or spam content. Respect room moderators, hosts, and other members at all times."
    ),
    PolicySection(
        heading = "4. Safety, Moderation & Enforcement",
        body = "VOX enforces community safety rules to protect users. Accounts that violate these Terms may be warned, muted, bounced from rooms, restricted from specific features, suspended, or permanently banned (including device-level enforcement for severe or repeated violations). You can report abusive content or block users directly inside the app."
    ),
    PolicySection(
        heading = "5. Virtual Points, Memberships & Digital Features",
        body = "Optional memberships, minute packs, boosts, themes, and virtual points enhance your VOX experience and have no cash value outside the app. All purchases made through Google Play are subject to Google Play billing terms and applicable refund policies."
    ),
    PolicySection(
        heading = "6. User Content & Permissions",
        body = "You retain ownership of the content you post, while granting VOX a limited license to host, transmit, and display your content as needed to operate the service (such as delivering your DMs, voice notes, stories, and room messages to intended recipients)."
    ),
    PolicySection(
        heading = "7. Service Changes & Termination",
        body = "We may update, modify, or discontinue features to maintain quality and security. You may stop using VOX or delete your account at any time from Settings. We may update these Terms from time to time and ask you to review and accept updated versions."
    )
)

private val privacyPolicySections = listOf(
    PolicySection(
        heading = "1. Information We Collect",
        body = "When you sign in with Google, VOX collects basic account identifiers (such as your Firebase UID, display name, email address, and profile avatar) along with profile details you choose to add (bio, handle, optional preferences) and content you submit (messages, posts, stories, voice notes, and safety reports)."
    ),
    PolicySection(
        heading = "2. Live Voice, Video & Push-to-Talk",
        body = "VOX requests Microphone and Camera permissions only when you use Push-to-Talk, voice notes, voice calls, or live video rooms. Audio and video streams are transmitted in real time so participants in your session can hear or see you."
    ),
    PolicySection(
        heading = "3. How We Use Information",
        body = "We use your information to authenticate your account, deliver real-time messages, calls, and notifications, enforce community safety and anti-spam protections, maintain friendships and room memberships, and store your policy acceptance record (version and timestamp)."
    ),
    PolicySection(
        heading = "4. Device Permissions & Controls",
        body = "Optional permissions such as Notifications, Bluetooth audio routing, and Overlay display (for floating PTT controls) are used strictly for the features you enable and can be turned off anytime in VOX Settings or Android system settings."
    ),
    PolicySection(
        heading = "5. Data Sharing & Security",
        body = "We do not sell your personal information. Data is stored securely using cloud infrastructure with access rules limiting private data (such as private DMs and account settings) to authorized participants and moderation staff handling safety reports."
    ),
    PolicySection(
        heading = "6. Children's Privacy (13+)",
        body = "VOX is not intended for children under 13 years old. We do not knowingly collect personal information from anyone under 13. If you believe an underage user has created an account, please report it so we can promptly remove the account."
    ),
    PolicySection(
        heading = "7. Your Rights & Account Deletion",
        body = "You can update your profile, manage DM and story privacy controls, block users, or permanently delete your account directly from Settings. For the full hosted legal documentation, tap VOX Policy below."
    )
)

@Composable
fun PolicyAgreementCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val linkStyle = TextLinkStyles(
        style = SpanStyle(
            color = primaryColor,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline
        )
    )
    val agreementText = remember(primaryColor, onSurfaceColor) {
        buildAnnotatedString {
            append("I confirm I am 13+ and agree to the ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "terms_of_service",
                    styles = linkStyle,
                    linkInteractionListener = { onOpenTerms() }
                )
            ) {
                append("Terms of Service")
            }
            append(" and ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "privacy_policy",
                    styles = linkStyle,
                    linkInteractionListener = { onOpenPrivacy() }
                )
            ) {
                append("Privacy Policy")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("policy_agreement_checkbox")
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = agreementText,
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("policy_agreement_text")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .padding(start = 48.dp, top = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { openVoxPolicyWebsite(context) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("vox_policy_external_link")
            ) {
                Text(
                    text = stringResource(R.string.legal_vox_policy_label),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    ),
                    color = primaryColor
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.legal_vox_policy_open_desc),
                    tint = primaryColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalPolicyModalSheet(
    policyType: LegalPolicyType,
    onSwitchPolicy: (LegalPolicyType) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val isTerms = policyType == LegalPolicyType.TERMS_OF_SERVICE
    val title = if (isTerms) {
        stringResource(R.string.legal_terms_of_service)
    } else {
        stringResource(R.string.legal_privacy_policy)
    }
    val sections = if (isTerms) termsOfServiceSections else privacyPolicySections

    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = popup.sheetShape,
        containerColor = popup.surfaceColor(vox),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("legal_policy_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
        ) {
            VoxLayoutTopAccentStrip()
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isTerms) Icons.Rounded.Gavel else Icons.Rounded.PrivacyTip,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "VOX Legal · Version ${LegalPolicyConfig.CURRENT_POLICY_VERSION}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("legal_policy_close_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.legal_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick switch pills between Terms of Service and Privacy Policy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PolicySwitchPill(
                    label = stringResource(R.string.legal_terms_of_service),
                    selected = isTerms,
                    onClick = { onSwitchPolicy(LegalPolicyType.TERMS_OF_SERVICE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("legal_sheet_tab_terms")
                )
                PolicySwitchPill(
                    label = stringResource(R.string.legal_privacy_policy),
                    selected = !isTerms,
                    onClick = { onSwitchPolicy(LegalPolicyType.PRIVACY_POLICY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("legal_sheet_tab_privacy")
                )
            }

            // Clickable "VOX Policy" link (hides raw URL)
            Surface(
                onClick = { openVoxPolicyWebsite(context) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(min = 48.dp)
                    .testTag("legal_sheet_vox_policy_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.legal_vox_policy_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Open Online",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.legal_vox_policy_open_desc),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Scrollable full policy text
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Footer Close button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("legal_policy_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.legal_close),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySwitchPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        modifier = modifier.heightIn(min = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
fun SettingsLegalPoliciesCard(
    acceptedPolicyVersion: String,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = stringResource(R.string.legal_section_title),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.legal_section_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (acceptedPolicyVersion.isNotBlank()) {
                        "Agreed · Version $acceptedPolicyVersion"
                    } else {
                        "Terms of Service, Privacy Policy & VOX Policy"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsLegalActionRow(
            icon = Icons.Rounded.Gavel,
            title = stringResource(R.string.legal_terms_of_service),
            subtitle = "Read VOX Terms of Service",
            trailingIcon = Icons.Rounded.ChevronRight,
            onClick = onOpenTerms,
            testTag = "settings_terms_of_service_row"
        )

        SettingsLegalActionRow(
            icon = Icons.Rounded.PrivacyTip,
            title = stringResource(R.string.legal_privacy_policy),
            subtitle = "Read VOX Privacy Policy",
            trailingIcon = Icons.Rounded.ChevronRight,
            onClick = onOpenPrivacy,
            testTag = "settings_privacy_policy_row"
        )

        SettingsLegalActionRow(
            icon = Icons.Rounded.Description,
            title = stringResource(R.string.legal_vox_policy_label),
            subtitle = "Open official VOX policy page",
            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = { openVoxPolicyWebsite(context) },
            testTag = "settings_vox_policy_link_row"
        )
    }
}

@Composable
private fun SettingsLegalActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Mandatory legal policy acceptance gate shown to existing signed-in users who have not yet
 * accepted [LegalPolicyConfig.CURRENT_POLICY_VERSION] in Firestore.
 */
@Composable
fun MandatoryPolicyAgreementDialog(
    isSaving: Boolean,
    errorMessage: String? = null,
    onAccept: () -> Unit
) {
    var hasAccepted by remember { mutableStateOf(false) }
    var activeSheetPolicy by remember { mutableStateOf<LegalPolicyType?>(null) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = 6.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("mandatory_policy_agreement_dialog")
        ) {
            VoxLayoutAccentFrame {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Policy agreement required",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.legal_gate_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Version ${LegalPolicyConfig.CURRENT_POLICY_VERSION} · Required to continue",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.legal_gate_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PolicyAgreementCheckboxRow(
                    checked = hasAccepted,
                    onCheckedChange = { hasAccepted = it },
                    onOpenTerms = { activeSheetPolicy = LegalPolicyType.TERMS_OF_SERVICE },
                    onOpenPrivacy = { activeSheetPolicy = LegalPolicyType.PRIVACY_POLICY }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onAccept,
                    enabled = hasAccepted && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("mandatory_policy_continue_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = "Saving…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(
                            text = stringResource(R.string.legal_continue),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            }
        }
    }

    activeSheetPolicy?.let { policy ->
        LegalPolicyModalSheet(
            policyType = policy,
            onSwitchPolicy = { activeSheetPolicy = it },
            onDismiss = { activeSheetPolicy = null }
        )
    }
}
