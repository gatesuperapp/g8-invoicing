package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.a4a.g8invoicing.getPlatformName
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.about
import com.a4a.g8invoicing.shared.resources.about_assistance_forum_link
import com.a4a.g8invoicing.shared.resources.about_assistance_forum_link_text
import com.a4a.g8invoicing.shared.resources.about_assistance_intro
import com.a4a.g8invoicing.shared.resources.about_assistance_more_lead
import com.a4a.g8invoicing.shared.resources.about_assistance_more_middle
import com.a4a.g8invoicing.shared.resources.about_assistance_more_tail
import com.a4a.g8invoicing.shared.resources.about_assistance_tutorials_link
import com.a4a.g8invoicing.shared.resources.about_assistance_tutorials_link_text
import com.a4a.g8invoicing.shared.resources.about_community_link
import com.a4a.g8invoicing.shared.resources.about_community_text
import com.a4a.g8invoicing.shared.resources.about_contact_email
import com.a4a.g8invoicing.shared.resources.about_licenses_code_line
import com.a4a.g8invoicing.shared.resources.about_licenses_code_url
import com.a4a.g8invoicing.shared.resources.about_licenses_ofl_heading
import com.a4a.g8invoicing.shared.resources.about_privacy
import com.a4a.g8invoicing.shared.resources.about_terms_of_service
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_header
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_header_2
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_url_1
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_url_2
import com.a4a.g8invoicing.shared.resources.about_title_about
import com.a4a.g8invoicing.shared.resources.about_title_assistance
import com.a4a.g8invoicing.shared.resources.about_title_community
import com.a4a.g8invoicing.shared.resources.about_title_legal
import com.a4a.g8invoicing.shared.resources.about_title_licenses
import com.a4a.g8invoicing.shared.resources.about_title_version
import com.a4a.g8invoicing.shared.resources.info_news_more_intro_lead
import com.a4a.g8invoicing.shared.resources.info_news_more_intro_link
import com.a4a.g8invoicing.shared.resources.info_news_more_intro_tail
import com.a4a.g8invoicing.shared.resources.info_news_open_forum
import com.a4a.g8invoicing.shared.resources.info_news_v21_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v21_title
import com.a4a.g8invoicing.shared.resources.info_news_v22_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v22_title
import com.a4a.g8invoicing.shared.resources.info_news_v18_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v18_date
import com.a4a.g8invoicing.shared.resources.info_news_v18_title
import com.a4a.g8invoicing.shared.resources.info_news_v19_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v19_date
import com.a4a.g8invoicing.shared.resources.info_news_v19_title
import com.a4a.g8invoicing.shared.resources.info_news_v20_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v20_date
import com.a4a.g8invoicing.shared.resources.info_news_v20_title
import com.a4a.g8invoicing.shared.resources.info_news_v21_date
import com.a4a.g8invoicing.shared.resources.info_news_v22_date
import com.a4a.g8invoicing.shared.resources.info_news_v23_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v23_date
import com.a4a.g8invoicing.shared.resources.info_news_v23_title
import com.a4a.g8invoicing.shared.resources.info_news_v24_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v24_date
import com.a4a.g8invoicing.shared.resources.info_news_v24_title
import com.a4a.g8invoicing.shared.resources.info_news_v25_bullets
import com.a4a.g8invoicing.shared.resources.info_news_v25_date
import com.a4a.g8invoicing.shared.resources.info_news_v25_title
import com.a4a.g8invoicing.shared.resources.info_version_row_label
import com.a4a.g8invoicing.shared.resources.info_version_row_platform
import com.a4a.g8invoicing.shared.resources.info_version_updates_body
import com.a4a.g8invoicing.ui.shared.SettingsCardBlock
import com.a4a.g8invoicing.ui.shared.SettingsGroup
import com.a4a.g8invoicing.ui.shared.SettingsInfoBlock
import com.a4a.g8invoicing.ui.shared.SettingsPrimaryButton
import com.a4a.g8invoicing.ui.shared.SettingsRow
import com.a4a.g8invoicing.ui.shared.SettingsScaffold
import com.a4a.g8invoicing.ui.theme.AppColors
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

/**
 * Info sub-pages (Assistance, À propos, Nouveautés, Mentions légales,
 * Licences, Version). Each one is a leaf page under the Info root — they
 * all share the [SettingsScaffold] shell (grey background + back button
 * + title) and use the [SettingsInfoBlock] / [SettingsHintText]
 * primitives from `ui/shared/SettingsPage.kt`.
 */

@Composable
fun InfoAssistanceScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    onComposeEmail: (address: String, subject: String, body: String) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val contactEmail = stringResource(Res.string.about_contact_email)
    val moreLead = stringResource(Res.string.about_assistance_more_lead)
    val forumLabel = stringResource(Res.string.about_assistance_forum_link_text)
    val forumUrl = stringResource(Res.string.about_assistance_forum_link)
    val moreMiddle = stringResource(Res.string.about_assistance_more_middle)
    val tutorialsLabel = stringResource(Res.string.about_assistance_tutorials_link_text)
    val tutorialsUrl = stringResource(Res.string.about_assistance_tutorials_link)
    val moreTail = stringResource(Res.string.about_assistance_more_tail)
    val hintAnnotated = buildAnnotatedString {
        withStyle(SpanStyle(color = AppColors.textSecondary)) { append(moreLead) }
        pushStringAnnotation(tag = "forum", annotation = forumUrl)
        withStyle(SpanStyle(color = AppColors.accent)) { append(forumLabel) }
        pop()
        withStyle(SpanStyle(color = AppColors.textSecondary)) { append(moreMiddle) }
        pushStringAnnotation(tag = "tutorials", annotation = tutorialsUrl)
        withStyle(SpanStyle(color = AppColors.accent)) { append(tutorialsLabel) }
        pop()
        withStyle(SpanStyle(color = AppColors.textSecondary)) { append(moreTail) }
    }
    SettingsScaffold(
        title = stringResource(Res.string.about_title_assistance),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsInfoBlock(body = stringResource(Res.string.about_assistance_intro)) {
            Spacer(Modifier.height(16.dp))
            SettingsPrimaryButton(
                text = contactEmail,
                onClick = { onComposeEmail(contactEmail, "[g8] ", "") },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        ClickableText(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            text = hintAnnotated,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = AppColors.textSecondary,
                lineHeight = 18.sp,
            ),
            onClick = { offset ->
                hintAnnotated.getStringAnnotations("forum", offset, offset)
                    .firstOrNull()?.let { uriHandler.openUri(it.item) }
                hintAnnotated.getStringAnnotations("tutorials", offset, offset)
                    .firstOrNull()?.let { uriHandler.openUri(it.item) }
            },
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun InfoAboutScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(Res.string.about_title_about),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsInfoBlock(body = stringResource(Res.string.about))
    }
}

@Composable
fun InfoNewsScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val forumUrl = stringResource(Res.string.about_community_link)
    SettingsScaffold(
        title = stringResource(Res.string.about_title_community),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v25_title),
            date = stringResource(Res.string.info_news_v25_date),
            bullets = stringResource(Res.string.info_news_v25_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v24_title),
            date = stringResource(Res.string.info_news_v24_date),
            bullets = stringResource(Res.string.info_news_v24_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v23_title),
            date = stringResource(Res.string.info_news_v23_date),
            bullets = stringResource(Res.string.info_news_v23_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v22_title),
            date = stringResource(Res.string.info_news_v22_date),
            bullets = stringResource(Res.string.info_news_v22_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v21_title),
            date = stringResource(Res.string.info_news_v21_date),
            bullets = stringResource(Res.string.info_news_v21_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v20_title),
            date = stringResource(Res.string.info_news_v20_date),
            bullets = stringResource(Res.string.info_news_v20_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v19_title),
            date = stringResource(Res.string.info_news_v19_date),
            bullets = stringResource(Res.string.info_news_v19_bullets),
        )
        ReleaseNoteBlock(
            title = stringResource(Res.string.info_news_v18_title),
            date = stringResource(Res.string.info_news_v18_date),
            bullets = stringResource(Res.string.info_news_v18_bullets),
        )
        val lead = stringResource(Res.string.info_news_more_intro_lead)
        val linkLabel = stringResource(Res.string.info_news_more_intro_link)
        val tail = stringResource(Res.string.info_news_more_intro_tail)
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = AppColors.textPrimary)) { append(lead) }
            pushStringAnnotation(tag = "forum", annotation = forumUrl)
            withStyle(SpanStyle(color = AppColors.accent)) { append(linkLabel) }
            pop()
            withStyle(SpanStyle(color = AppColors.textPrimary)) { append(tail) }
        }
        SettingsCardBlock {
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AppColors.textPrimary,
                    lineHeight = 22.sp,
                ),
                onClick = { offset ->
                    annotated.getStringAnnotations("forum", offset, offset)
                        .firstOrNull()?.let { uriHandler.openUri(it.item) }
                },
            )
        }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun ColumnScope.ReleaseNoteBlock(
    title: String,
    date: String,
    bullets: String,
) {
    val items = bullets.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
    SettingsCardBlock {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textPrimary,
                ),
            )
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = AppColors.textPale,
                    fontSize = 12.sp,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        items.forEach { item ->
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = androidx.compose.ui.Alignment.Top,
            ) {
                Text(
                    "• ",
                    color = AppColors.accent,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = AppColors.textPrimary,
                        lineHeight = 20.sp,
                    ),
                )
            }
        }
    }
}

@Composable
fun InfoVersionScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    versionName: String,
) {
    SettingsScaffold(
        title = stringResource(Res.string.about_title_version),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsGroup {
            SettingsRow(
                label = stringResource(Res.string.info_version_row_label),
                value = versionName,
                showChevron = false,
            )
            SettingsRow(
                label = stringResource(Res.string.info_version_row_platform),
                value = getPlatformName(),
                showChevron = false,
                showDivider = false,
            )
        }
        SettingsInfoBlock(body = stringResource(Res.string.info_version_updates_body))
    }
}

@Composable
fun InfoLegalScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val termsHeader = stringResource(Res.string.about_terms_of_service_header)
    val termsUrl = stringResource(Res.string.about_terms_of_service_url_1)
    val termsText = stringResource(Res.string.about_terms_of_service)
    val termsHeader2 = stringResource(Res.string.about_terms_of_service_header_2)
    val policyUrl = stringResource(Res.string.about_terms_of_service_url_2)
    val policyText = stringResource(Res.string.about_privacy)

    val annotatedString = buildAnnotatedString {
        append("$termsHeader ")
        pushStringAnnotation(tag = "terms", annotation = termsUrl)
        withStyle(SpanStyle(color = AppColors.accent)) { append("$termsText ") }
        pop()
        append("$termsHeader2 ")
        pushStringAnnotation(tag = "policy", annotation = policyUrl)
        withStyle(SpanStyle(color = AppColors.accent)) { append(policyText) }
        pop()
    }

    SettingsScaffold(
        title = stringResource(Res.string.about_title_legal),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsCardBlock {
            ClickableText(
                text = annotatedString,
                style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.textPrimary),
                onClick = { offset ->
                    annotatedString.getStringAnnotations("terms", offset, offset)
                        .firstOrNull()?.let { uriHandler.openUri(it.item) }
                    annotatedString.getStringAnnotations("policy", offset, offset)
                        .firstOrNull()?.let { uriHandler.openUri(it.item) }
                },
            )
        }
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun InfoLicensesScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val codeTemplate = stringResource(Res.string.about_licenses_code_line)
    val codeUrl = stringResource(Res.string.about_licenses_code_url)
    val oflHeading = stringResource(Res.string.about_licenses_ofl_heading)

    // %1$s in the template is replaced inline with a clickable URL span.
    val placeholder = "%1\$s"
    val idx = codeTemplate.indexOf(placeholder)
    val codeAnnotated = buildAnnotatedString {
        if (idx >= 0) {
            append(codeTemplate.substring(0, idx))
            pushStringAnnotation(tag = "code", annotation = codeUrl)
            withStyle(SpanStyle(color = AppColors.accent)) { append(codeUrl) }
            pop()
            append(codeTemplate.substring(idx + placeholder.length))
        } else {
            append(codeTemplate)
        }
    }

    var noticeText by remember { mutableStateOf<String?>(null) }
    var oflText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        noticeText = Res.readBytes("files/licenses/NOTICE-polices.md").decodeToString()
        oflText = Res.readBytes("files/licenses/OFL-1.1.txt").decodeToString()
    }

    SettingsScaffold(
        title = stringResource(Res.string.about_title_licenses),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 40.dp)) {
            ClickableText(
                text = codeAnnotated,
                style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.textPrimary),
                onClick = { offset ->
                    codeAnnotated.getStringAnnotations("code", offset, offset)
                        .firstOrNull()?.let { uriHandler.openUri(it.item) }
                },
            )
            Spacer(Modifier.height(20.dp))
            noticeText?.let { MarkdownishBlock(it) }
            Spacer(Modifier.height(24.dp))
            Text(
                text = oflHeading,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.textPrimary,
                ),
            )
            Spacer(Modifier.height(8.dp))
            oflText?.let { MarkdownishBlock(it) }
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Blank-line paragraphs, `# ` / `## ` headings, `**bold**` spans. */
@Composable
private fun MarkdownishBlock(md: String) {
    val paragraphs = md.trim().split(Regex("\\n\\s*\\n"))
    Column {
        paragraphs.forEachIndexed { i, raw ->
            val para = raw.trimEnd()
            when {
                para.startsWith("# ") -> Text(
                    text = para.removePrefix("# ").trim(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary,
                    ),
                )
                para.startsWith("## ") -> Text(
                    text = para.removePrefix("## ").trim(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.textPrimary,
                    ),
                )
                else -> Text(
                    text = parseBoldSpans(para),
                    style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.textPrimary),
                )
            }
            if (i < paragraphs.lastIndex) Spacer(Modifier.height(12.dp))
        }
    }
}

private fun parseBoldSpans(text: String) = buildAnnotatedString {
    val pattern = Regex("\\*\\*(.+?)\\*\\*")
    var cursor = 0
    for (match in pattern.findAll(text)) {
        append(text.substring(cursor, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(match.groupValues[1])
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}
