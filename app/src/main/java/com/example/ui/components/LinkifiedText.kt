package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.net.URI
import java.util.Locale

@Immutable
data class DetectedUrl(
    val start: Int,
    val end: Int,
    val displayText: String,
    val launchUrl: String,
    val hostLabel: String
)

object UrlLinkHelper {
    private val VALID_HOST_REGEX = Regex("^[A-Za-z0-9.-]+$")

    private val URL_CANDIDATE_REGEX = Regex(
        pattern = """(?i)(?:https?://[^\s<>"'`]+|(?:^|(?<=[\s(\[{"']))www\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+(?::\d{1,5})?(?:/[^\s<>"'`]*)?|(?:^|(?<=[\s(\[{"']))(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+(?:com|org|net|edu|gov|io|co|ai|app|dev|me|tv|gg|ly|be|to|us|uk|ca|au|de|fr|jp|in|info|biz|xyz|live|shop|store|site|online|tech|news|media|blog|cloud|link|page|so|sh|fm|cc|vc|is|it|es|nl|se|no|ch|br|mx)(?::\d{1,5})?(?:/[^\s<>"'`]*)?)"""
    )

    private val TRAILING_PUNCTUATION = setOf('.', ',', '!', '?', ';', ':', '\'', '"')

    /**
     * Detects safe, clickable HTTP/HTTPS URLs inside arbitrary user text.
     * Supports explicit `https://`/`http://`, `www.` domains, and common bare domains,
     * while ignoring email addresses, trailing punctuation, and non-HTTP schemes.
     */
    fun detectUrls(text: String): List<DetectedUrl> {
        if (text.isBlank()) return emptyList()
        val results = mutableListOf<DetectedUrl>()
        for (match in URL_CANDIDATE_REGEX.findAll(text)) {
            val start = match.range.first
            var end = match.range.last + 1

            // Skip if immediately preceded by '@' (email), ':' (disallowed scheme like javascript:),
            // or word/slash characters that indicate this is part of another token.
            if (start > 0) {
                val prev = text[start - 1]
                if (prev == '@' || prev == ':' || prev == '/' || prev.isLetterOrDigit() || prev == '_') {
                    continue
                }
            }

            // Trim trailing sentence punctuation and unbalanced closing brackets.
            while (end > start) {
                val lastChar = text[end - 1]
                val sub = text.substring(start, end)
                val shouldTrim = when (lastChar) {
                    in TRAILING_PUNCTUATION -> true
                    ')' -> sub.count { it == ')' } > sub.count { it == '(' }
                    ']' -> sub.count { it == ']' } > sub.count { it == '[' }
                    '}' -> sub.count { it == '}' } > sub.count { it == '{' }
                    else -> false
                }
                if (shouldTrim) {
                    end--
                } else {
                    break
                }
            }

            if (end <= start) continue
            val rawDisplay = text.substring(start, end)
            val safeLaunchUrl = sanitizeHttpUrl(rawDisplay) ?: continue
            val hostLabel = extractHostLabel(safeLaunchUrl) ?: continue

            results += DetectedUrl(
                start = start,
                end = end,
                displayText = rawDisplay,
                launchUrl = safeLaunchUrl,
                hostLabel = hostLabel
            )
        }
        return results
    }

    /**
     * Validates and normalizes a user-supplied URL to a safe `http://` or `https://` URI string.
     * Rejects non-HTTP schemes (`javascript:`, `file:`, `content:`, `intent:`, `data:`, etc.),
     * embedded userinfo (`user@host` phishing), control characters, and malformed hosts.
     */
    fun sanitizeHttpUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return null

        val lower = trimmed.lowercase(Locale.US)
        val hasExplicitScheme = lower.contains("://")
        val normalized = when {
            lower.startsWith("https://") -> "https://" + trimmed.substring(8)
            lower.startsWith("http://") -> "http://" + trimmed.substring(7)
            hasExplicitScheme -> return null // Reject non-HTTP schemes (file://, intent://, etc.)
            lower.startsWith("javascript:") ||
                lower.startsWith("data:") ||
                lower.startsWith("vbscript:") ||
                lower.startsWith("file:") ||
                lower.startsWith("content:") ||
                lower.startsWith("intent:") ||
                lower.startsWith("tel:") ||
                lower.startsWith("sms:") ||
                lower.startsWith("mailto:") -> return null
            else -> "https://$trimmed"
        }

        val parsed = runCatching { URI(normalized) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.US) ?: return null
        if (scheme != "http" && scheme != "https") return null

        // Block authority userinfo (e.g., https://trusted.com@evil.com)
        if (!parsed.rawUserInfo.isNullOrEmpty()) return null

        val host = parsed.host?.lowercase(Locale.US) ?: return null
        if (host.length < 3 || !host.contains('.')) return null
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return null
        if (!VALID_HOST_REGEX.matches(host)) return null

        val tld = host.substringAfterLast('.')
        if (tld.length < 2) return null

        return normalized
    }

    fun extractHostLabel(safeUrl: String): String? {
        val parsed = runCatching { URI(safeUrl) }.getOrNull() ?: return null
        val host = parsed.host?.lowercase(Locale.US)?.removePrefix("www.") ?: return null
        return host.takeIf { it.isNotBlank() }
    }

    /**
     * Opens a validated HTTP/HTTPS URL in the user's browser or matching app on their phone.
     */
    fun openUrlInBrowser(context: Context, rawUrl: String): Boolean {
        val safeUrl = sanitizeHttpUrl(rawUrl)
        if (safeUrl == null) {
            Toast.makeText(
                context,
                context.getString(R.string.link_invalid_error),
                Toast.LENGTH_SHORT
            ).show()
            return false
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(
                context,
                context.getString(R.string.link_open_error),
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }
}

/**
 * Builds an [AnnotatedString] with clickable [LinkAnnotation] spans for any detected HTTP/HTTPS URLs.
 * Optionally highlights `#hashtags` in bold when [highlightHashtags] is enabled (e.g. Reel captions).
 */
fun buildLinkifiedAnnotatedString(
    text: String,
    linkColor: Color,
    pressedBgColor: Color = linkColor.copy(alpha = 0.16f),
    highlightHashtags: Boolean = false,
    hashtagColor: Color = Color.White,
    onOpenUrl: (String) -> Unit
): AnnotatedString {
    val urls = UrlLinkHelper.detectUrls(text)
    if (urls.isEmpty() && !highlightHashtags) {
        return AnnotatedString(text)
    }

    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline
        ),
        pressedStyle = SpanStyle(
            color = linkColor,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
            background = pressedBgColor
        )
    )

    return buildAnnotatedString {
        append(text)

        if (highlightHashtags) {
            val hashtagRegex = Regex("""(?<!\S)#[A-Za-z0-9_]+""")
            for (match in hashtagRegex.findAll(text)) {
                val overlapsUrl = urls.any { u ->
                    match.range.first < u.end && match.range.last + 1 > u.start
                }
                if (!overlapsUrl) {
                    addStyle(
                        style = SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = hashtagColor
                        ),
                        start = match.range.first,
                        end = match.range.last + 1
                    )
                }
            }
        }

        urls.forEachIndexed { idx, detected ->
            addLink(
                clickable = LinkAnnotation.Clickable(
                    tag = "url_$idx",
                    styles = linkStyles,
                    linkInteractionListener = {
                        onOpenUrl(detected.launchUrl)
                    }
                ),
                start = detected.start,
                end = detected.end
            )
        }
    }
}

/**
 * Drop-in Compose [Text] replacement that automatically makes URLs clickable
 * and opens them safely on the user's phone browser/app.
 */
@Composable
fun LinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    style: TextStyle = LocalTextStyle.current,
    fontStyle: FontStyle? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    highlightHashtags: Boolean = false,
    hashtagColor: Color = Color.White,
    onUrlClick: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedOnOpen: (String) -> Unit = remember(context, onUrlClick) {
        { url ->
            if (onUrlClick != null) {
                onUrlClick(url)
            } else {
                UrlLinkHelper.openUrlInBrowser(context, url)
            }
        }
    }

    val annotated = remember(text, linkColor, highlightHashtags, hashtagColor, resolvedOnOpen) {
        buildLinkifiedAnnotatedString(
            text = text,
            linkColor = linkColor,
            highlightHashtags = highlightHashtags,
            hashtagColor = hashtagColor,
            onOpenUrl = resolvedOnOpen
        )
    }

    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        style = style,
        fontStyle = fontStyle,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines
    )
}

/**
 * Compact, high-contrast link pill(s) rendered inside chat bubbles whenever a message contains
 * one or more valid URLs, guaranteeing an accessible 48dp tap target and showing the destination
 * host clearly before opening on the user's phone.
 */
@Composable
fun ChatLinkActionChips(
    text: String,
    messageId: String,
    isOutgoing: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier,
    maxChips: Int = 2
) {
    val context = LocalContext.current
    val uniqueLinks = remember(text, maxChips) {
        UrlLinkHelper.detectUrls(text)
            .distinctBy { it.launchUrl.lowercase(Locale.US) }
            .take(maxChips)
    }
    if (uniqueLinks.isEmpty()) return

    val chipBg = if (isOutgoing) {
        contentColor.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f)
    }
    val chipBorder = if (isOutgoing) {
        contentColor.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    }
    val chipAccent = if (isOutgoing) {
        contentColor
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        uniqueLinks.forEachIndexed { idx, link ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = chipBg,
                border = BorderStroke(1.dp, chipBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.link_open_action_desc, link.hostLabel)
                    ) {
                        UrlLinkHelper.openUrlInBrowser(context, link.launchUrl)
                    }
                    .testTag("chat_link_chip_${messageId}_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = chipAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = link.hostLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            ),
                            color = chipAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = link.displayText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (isOutgoing) {
                                contentColor.copy(alpha = 0.80f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.link_open_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            ),
                            color = chipAccent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.link_open_action_desc, link.hostLabel),
                            tint = chipAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
