package com.a4a.g8invoicing.ui.shared

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.whats_new_26_dashboard_description
import com.a4a.g8invoicing.shared.resources.whats_new_26_dashboard_title
import com.a4a.g8invoicing.shared.resources.whats_new_26_gift_title
import com.a4a.g8invoicing.shared.resources.whats_new_26_grouping_description
import com.a4a.g8invoicing.shared.resources.whats_new_26_grouping_title
import com.a4a.g8invoicing.shared.resources.whats_new_26_holiday_body
import com.a4a.g8invoicing.shared.resources.whats_new_26_holiday_cta
import com.a4a.g8invoicing.shared.resources.whats_new_26_holiday_title
import com.a4a.g8invoicing.shared.resources.whats_new_26_holiday_url
import com.a4a.g8invoicing.shared.resources.whats_new_26_pdf_description
import com.a4a.g8invoicing.shared.resources.whats_new_26_pdf_title
import com.a4a.g8invoicing.shared.resources.whats_new_close
import com.a4a.g8invoicing.shared.resources.whats_new_done
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.textBodySmall
import com.a4a.g8invoicing.ui.theme.textHeadline
import com.a4a.g8invoicing.ui.theme.textScreenTitle
import kotlinx.coroutines.launch
import kotlin.random.Random
import org.jetbrains.compose.resources.stringResource

private data class WhatsNewFeaturePage(
    val emoji: String,
    val title: String,
    val description: String,
)

@Composable
fun WhatsNewDialog(
    appVersion: String = "",
    onDismiss: () -> Unit,
) {
    // 2.6 release deck — holiday wishlist opens the Rhinoël letter form,
    // then 3 feature slides (dashboard / PDF handling / grouping). The
    // welcome slide of the 2.5 deck is folded into the holiday slide so
    // the version banner doesn't steal focus from the Rhinoël call-to-action.
    val featurePages = listOf(
        WhatsNewFeaturePage(
            emoji = "📊",
            title = stringResource(Res.string.whats_new_26_dashboard_title),
            description = stringResource(Res.string.whats_new_26_dashboard_description),
        ),
        WhatsNewFeaturePage(
            emoji = "📄",
            title = stringResource(Res.string.whats_new_26_pdf_title),
            description = stringResource(Res.string.whats_new_26_pdf_description),
        ),
        WhatsNewFeaturePage(
            emoji = "🧾",
            title = stringResource(Res.string.whats_new_26_grouping_title),
            description = stringResource(Res.string.whats_new_26_grouping_description),
        ),
    )

    val holidayTitle = stringResource(Res.string.whats_new_26_holiday_title)
    val holidayBody = stringResource(Res.string.whats_new_26_holiday_body)
    val holidayCta = stringResource(Res.string.whats_new_26_holiday_cta)
    val holidayUrl = stringResource(Res.string.whats_new_26_holiday_url)
    val giftTitle = stringResource(Res.string.whats_new_26_gift_title)
    val uriHandler = LocalUriHandler.current

    // Index 0 → Holiday (Rhinoël letter), index 1 → Gift intro, 2.. → features.
    val totalPages = 2 + featurePages.size
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val coroutineScope = rememberCoroutineScope()

    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val dialogHeight = with(density) {
        val windowHeightPx = windowInfo.containerSize.height
        if (windowHeightPx > 0) (windowHeightPx * 0.55f).toInt().toDp()
            .coerceIn(460.dp, 600.dp)
        else 520.dp
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(dialogHeight)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.surface),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Snow overlay — first child, under all content so flakes
                // drift behind the text + buttons. Clipped by the Card's
                // rounded corners naturally via its Box parent.
                SnowOverlay(modifier = Modifier.fillMaxSize())

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.whats_new_close),
                        tint = AppColors.iconSecondary,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 40.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                        ) { pageIndex ->
                            when (pageIndex) {
                                0 -> HolidayPage(
                                    title = holidayTitle,
                                    body = holidayBody,
                                    ctaLabel = holidayCta,
                                    onCtaClick = { uriHandler.openUri(holidayUrl) },
                                )
                                1 -> GiftIntroPage(title = giftTitle)
                                else -> FeaturePage(page = featurePages[pageIndex - 2])
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        repeat(totalPages) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (isSelected) 10.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) AppColors.accent else AppColors.surfaceMuted,
                                    )
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (pagerState.currentPage == totalPages - 1) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(Res.string.whats_new_done),
                                color = AppColors.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HolidayPage(
    title: String,
    body: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "⊹₊ 𐔌՞. .՞𐦯 ⊹₊",
            style = MaterialTheme.typography.textHeadline,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.textScreenTitle,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = body,
            style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textSecondary),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onCtaClick,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.accent),
        ) {
            Text(text = ctaLabel, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

// Transition slide between the Rhinoël letter and the feature deck —
// single centred line with a small sparkly mark above to keep the holiday
// feel without a sapin emoji.
@Composable
private fun GiftIntroPage(title: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "⊹₊  ⊹₊",
            style = MaterialTheme.typography.textHeadline,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.textScreenTitle,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp,
        )
    }
}

@Composable
private fun FeaturePage(page: WhatsNewFeaturePage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = page.emoji,
            style = MaterialTheme.typography.textHeadline,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = page.title,
            style = MaterialTheme.typography.textScreenTitle,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = page.description,
            style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textSecondary),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
    }
}

// --- Snow overlay --------------------------------------------------------
//
// 40 particles with randomised initial x/y/size/speed/alpha. withFrameNanos
// ticks a shared `time` state each frame; each particle's current y is
// `(startY + time * speed) mod 1`, wrapped so flakes respawn at the top
// when they drop past the bottom. Drift adds a small horizontal sine-like
// sway tied to y so the fall looks less mechanical.
@Composable
private fun SnowOverlay(modifier: Modifier = Modifier) {
    val particles = remember {
        List(32) {
            SnowParticle(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                // Flakes 2.5–6 px so they read as actual snow, not pixel dust.
                radius = Random.nextFloat() * 3.5f + 2.5f,
                // Half the previous speed — slow, floaty fall.
                speed = Random.nextFloat() * 0.05f + 0.02f,
                drift = (Random.nextFloat() - 0.5f) * 0.08f,
                // Low alpha — flakes should feel airy, not inky.
                alpha = Random.nextFloat() * 0.15f + 0.12f,
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { nowNanos ->
                time = (nowNanos - start) / 1_000_000_000f
            }
        }
    }
    // Muted grey-blue tint for airy snow — the real lightness comes from
    // the low per-particle alpha set above.
    val flakeColor = AppColors.textSecondary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val y = ((p.startY + time * p.speed) % 1f) * h
            val sway = p.drift * kotlin.math.sin((y / h) * 6.28f)
            val x = (((p.startX + sway) % 1f + 1f) % 1f) * w
            drawCircle(
                color = flakeColor.copy(alpha = p.alpha),
                radius = p.radius,
                center = Offset(x, y),
            )
        }
    }
}

private data class SnowParticle(
    val startX: Float,
    val startY: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    val alpha: Float,
)
