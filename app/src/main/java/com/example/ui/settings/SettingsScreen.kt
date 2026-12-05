package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.UserPreferences
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.domain.TextScalePreference
import com.example.domain.ThemePreference
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.theme.LocalVanshColors

@Composable
fun SettingsScreen(
    userName: String,
    userEmail: String,
    isGuest: Boolean,
    isDemoMode: Boolean,
    preferences: UserPreferences,
    bottomInsetPadding: Dp,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetTextScale: (TextScalePreference) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onReplayQuickTips: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onExitGuestMode: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = LocalVanshColors.current
    val lang = preferences.language

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = bottomInsetPadding + 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = BilingualStrings.tabSettings(lang),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )

            // Account & Cloud Sync Status Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentSoft,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = userName.trim().take(1).uppercase().ifBlank { "V" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGuest) BilingualStrings.guestModeLabel(lang) else userName.ifBlank { "Family Member" },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = if (isGuest) {
                                    BilingualStrings.t(
                                        lang,
                                        "Local demo only • Sign in to sync",
                                        "केवल स्थानीय डेमो • सिंक हेतु साइन इन करें"
                                    )
                                } else {
                                    userEmail
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isGuest || isDemoMode) colors.lateTagBg else colors.success.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isGuest) Icons.Rounded.Explore else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (isGuest || isDemoMode) colors.lateTagInk else colors.success,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        isGuest -> BilingualStrings.guestBadge(lang)
                                        isDemoMode -> BilingualStrings.t(lang, "Demo", "डेमो")
                                        else -> BilingualStrings.t(lang, "Synced", "सिंक्ड")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGuest || isDemoMode) colors.lateTagInk else colors.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (isGuest) {
                        Button(
                            onClick = onSignInWithGoogle,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentCta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_settings_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = BilingualStrings.signInWithGoogle(lang),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExitGuestMode,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, colors.lineStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exit_guest_mode_button")
                        ) {
                            Text(
                                text = BilingualStrings.exitGuestMode(lang),
                                color = colors.muted,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = BilingualStrings.t(lang, "Sign Out", "साइन आउट करें"),
                                color = colors.danger,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Language Section
            SettingsSectionCard(
                title = BilingualStrings.t(lang, "Language / भाषा", "भाषा / Language")
            ) {
                GlassSegmentedControl(
                    options = listOf("English", "हिन्दी"),
                    selectedIndex = if (lang == AppLanguage.HI) 1 else 0,
                    onSelect = { idx -> onSetLanguage(if (idx == 1) AppLanguage.HI else AppLanguage.EN) }
                )
            }

            // Appearance & Accessibility Section
            SettingsSectionCard(
                title = BilingualStrings.t(lang, "Appearance & Accessibility", "रूप और सुगमता")
            ) {
                Text(
                    text = BilingualStrings.t(lang, "Theme", "थीम"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
                Spacer(Modifier.height(6.dp))
                GlassSegmentedControl(
                    options = listOf(
                        BilingualStrings.t(lang, "System", "सिस्टम"),
                        BilingualStrings.t(lang, "Light", "लाइट"),
                        BilingualStrings.t(lang, "Dark", "डार्क")
                    ),
                    selectedIndex = when (preferences.theme) {
                        ThemePreference.SYSTEM -> 0
                        ThemePreference.LIGHT -> 1
                        ThemePreference.DARK -> 2
                    },
                    onSelect = { idx ->
                        onSetTheme(
                            when (idx) {
                                1 -> ThemePreference.LIGHT
                                2 -> ThemePreference.DARK
                                else -> ThemePreference.SYSTEM
                            }
                        )
                    }
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = BilingualStrings.t(lang, "Text Size", "अक्षर आकार"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
                Spacer(Modifier.height(6.dp))
                GlassSegmentedControl(
                    options = listOf(
                        BilingualStrings.t(lang, "Default", "सामान्य"),
                        BilingualStrings.t(lang, "Large", "बड़ा"),
                        BilingualStrings.t(lang, "Extra", "अति बड़ा")
                    ),
                    selectedIndex = when (preferences.textScale) {
                        TextScalePreference.DEFAULT -> 0
                        TextScalePreference.LARGE -> 1
                        TextScalePreference.XLARGE -> 2
                    },
                    onSelect = { idx ->
                        onSetTextScale(
                            when (idx) {
                                1 -> TextScalePreference.LARGE
                                2 -> TextScalePreference.XLARGE
                                else -> TextScalePreference.DEFAULT
                            }
                        )
                    }
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = BilingualStrings.t(lang, "High Contrast Lines & Borders", "हाई कॉन्ट्रास्ट बॉर्डर व रेखाएं"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = BilingualStrings.t(lang, "Thicker connectors and sharper card frames", "मजबूत शाखा रेखाएं और स्पष्ट कार्ड बॉर्डर"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                    Switch(
                        checked = preferences.highContrast,
                        onCheckedChange = onSetHighContrast
                    )
                }
            }

            // Onboarding Tips Replay
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = BilingualStrings.t(lang, "Quick Canvas Tips", "त्वरित मार्गदर्शन"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = BilingualStrings.t(lang, "Show the 3-step guide on the tree canvas", "वृक्ष स्क्रीन पर 3-चरणीय गाइड फिर से देखें"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onReplayQuickTips,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(BilingualStrings.t(lang, "Show", "देखें"))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
