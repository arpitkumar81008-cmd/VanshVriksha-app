package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PortraitUtils
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.ui.theme.LocalVanshColors

/**
 * Compact segmented EN | हिं pill toggle matching VanshVriksha's bilingual top bar.
 */
@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.glassUltra,
        border = BorderStroke(1.dp, colors.lineStrong),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggle)
            .testTag("language_toggle_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val isEn = language == AppLanguage.EN
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isEn) colors.accentCta else Color.Transparent)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "EN",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEn) Color.White else colors.muted,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (!isEn) colors.accentCta else Color.Transparent)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "हिं",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!isEn) Color.White else colors.muted,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Circular portrait avatar rendering compressed base64 JPEG portraits or gender-tinted initials.
 */
@Composable
fun MemberAvatar(
    photoBase64: String,
    initials: String,
    gender: String,
    size: Dp,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    val isMale = gender == "M"
    val bgColor = if (isMale) colors.avMaleBg else colors.avFemaleBg
    val inkColor = if (isMale) colors.avMaleInk else colors.avFemaleInk
    val bitmap = remember(photoBase64) { PortraitUtils.decodeBase64ToImageBitmap(photoBase64) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fontSizeSp = (size.value * 0.34f).coerceIn(11f, 26f).sp
            Text(
                text = initials,
                color = inkColor,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Apple-style segmented control pill used in Kinship Explorer & Trees Hub.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.line),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) colors.surface else Color.Transparent,
                    shadowElevation = if (active) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(idx) }
                        .testTag("segment_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.ink else colors.muted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 3-step onboarding coachmark strip (`✦ Quick Tip · 1/3 · Skip`).
 */
@Composable
fun QuickTipCoachmarkStrip(
    language: AppLanguage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    var step by remember { mutableIntStateOf(0) }
    val (title, body) = BilingualStrings.quickTip(language, step)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.glassThick,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.HI) "त्वरित सुझाव · ${step + 1}/3" else "Quick Tip · ${step + 1}/3",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss tip",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .size(if (i == step) 18.dp else 6.dp, 6.dp)
                                .clip(CircleShape)
                                .background(if (i == step) colors.accent else colors.lineStrong)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = if (language == AppLanguage.HI) "छोड़ें" else "Skip",
                            color = colors.muted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentCta,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (step < 2) step++ else onDismiss()
                            }
                    ) {
                        Text(
                            text = if (step < 2) {
                                if (language == AppLanguage.HI) "अगला" else "Next"
                            } else {
                                if (language == AppLanguage.HI) "समझ गया" else "Got it"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
