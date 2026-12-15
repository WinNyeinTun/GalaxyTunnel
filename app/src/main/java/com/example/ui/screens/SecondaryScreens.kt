package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.GalaxyCopy
import com.example.model.AppDestination
import com.example.model.AppFontSize
import com.example.model.AppThemeMode
import com.example.model.ConnectionLogEntry
import com.example.model.LogFilter
import com.example.model.LogLevel
import com.example.ui.components.GalaxyRocketBadge
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.GalaxyUiState

@Composable
fun ConnectionLogsScreen(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onSelectFilter: (LogFilter) -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val logs = state.filteredLogs

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item {
            PageTitleHeader(title = copy.logsTitle, subtitle = copy.logsSubtitle)
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.accentEmerald.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, colors.accentEmerald.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = colors.accentEmerald,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = copy.logsPrivacyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val filters = listOf(
                            LogFilter.ALL to copy.logFilterAll,
                            LogFilter.VPN to copy.logFilterVpn,
                            LogFilter.NET to copy.logFilterNet,
                            LogFilter.SYS to copy.logFilterSys,
                        )
                        filters.forEach { (filter, label) ->
                            val active = state.logFilter == filter
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) colors.accentPrimary else colors.surfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectFilter(filter) }
                                    .testTag("log_filter_${filter.name.lowercase()}"),
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) colors.onAccentPrimary else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onCopyLogs)
                                .testTag("copy_logs_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = copy.copyBtn,
                                    color = colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.accentRose.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onClearLogs)
                                .testTag("clear_logs_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.accentRose,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = copy.clearBtn,
                                    color = colors.accentRose,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Text(
                    text = copy.logsEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            }
        } else {
            items(items = logs, key = { it.id }) { entry ->
                LogEntryRow(entry = entry)
            }
        }
    }
}

@Composable
private fun LogEntryRow(entry: ConnectionLogEntry) {
    val colors = GalaxyTheme.colors
    val levelColor = when (entry.level) {
        LogLevel.OK -> colors.accentEmerald
        LogLevel.INFO -> colors.accentBlue
        LogLevel.WARN -> colors.accentAmber
        LogLevel.ERR -> colors.accentRose
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = "[${entry.timestamp}]",
                color = colors.textSecondary,
                fontFamily = FiraCodeFontFamily,
                fontSize = 10.sp,
            )
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = levelColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, levelColor.copy(alpha = 0.30f)),
            ) {
                Text(
                    text = entry.category.name,
                    color = levelColor,
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            Text(
                text = entry.message,
                color = colors.textPrimary,
                fontFamily = FiraCodeFontFamily,
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun PrivacyPolicyScreen(
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageTitleHeader(title = copy.privacyTitle, subtitle = copy.privacySubtitle)
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PrivacyItem(
                        icon = Icons.Filled.VisibilityOff,
                        tint = colors.accentEmerald,
                        title = copy.privZeroTitle,
                        description = copy.privZeroDesc,
                    )
                    HorizontalDivider(color = colors.border)
                    PrivacyItem(
                        icon = Icons.Filled.PhoneAndroid,
                        tint = colors.accentBlue,
                        title = copy.privLocalTitle,
                        description = copy.privLocalDesc,
                    )
                    HorizontalDivider(color = colors.border)
                    PrivacyItem(
                        icon = Icons.Filled.Key,
                        tint = colors.accentAmber,
                        title = copy.privPermTitle,
                        description = copy.privPermDesc,
                    )
                    HorizontalDivider(color = colors.border)
                    PrivacyItem(
                        icon = Icons.Filled.Dns,
                        tint = colors.accentViolet,
                        title = copy.privNodeTitle,
                        description = copy.privNodeDesc,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String,
) {
    val colors = GalaxyTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                lineHeight = 18.sp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutAppScreen(
    copy: GalaxyCopy,
    coreVersion: String,
    activeTunnelMode: String,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageTitleHeader(title = copy.aboutTitle, subtitle = copy.aboutSubtitle)
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GalaxyRocketBadge(
                        containerSize = 68.dp,
                        iconSize = 62.dp,
                        cornerRadius = 18.dp,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "GALAXY TUNNEL",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = copy.aboutTagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    AboutSpecRow(copy.aboutAppVerLabel, "v${com.example.BuildConfig.VERSION_NAME}", colors.accentSky)
                    HorizontalDivider(color = colors.border)
                    AboutSpecRow(copy.aboutCoreVerLabel, coreVersion, colors.accentEmerald)
                    HorizontalDivider(color = colors.border)
                    AboutSpecRow(copy.aboutModeLabel, activeTunnelMode, colors.textPrimary)
                    HorizontalDivider(color = colors.border)
                    AboutSpecRow(copy.aboutUiLabel, "Native Jetpack Compose", colors.textPrimary)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = copy.aboutProtoLabel.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProtocolChip("VLESS", colors.accentBlue)
                        ProtocolChip("VMess", colors.accentIndigo)
                        ProtocolChip("Trojan", colors.accentEmerald)
                        ProtocolChip("Shadowsocks", colors.accentAmber)
                        ProtocolChip("TLS / Reality", colors.accentCyan)
                        ProtocolChip("WS · gRPC · XHTTP", colors.accentViolet)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickLinkCard(
                    icon = Icons.Filled.Terminal,
                    tint = colors.accentViolet,
                    title = copy.navLogs,
                    onClick = { onNavigate(AppDestination.LOGS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_logs_shortcut"),
                )
                QuickLinkCard(
                    icon = Icons.Filled.PrivacyTip,
                    tint = colors.accentTeal,
                    title = copy.navPrivacy,
                    onClick = { onNavigate(AppDestination.PRIVACY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_privacy_shortcut"),
                )
            }
        }

        item {
            Text(
                text = copy.aboutCredit,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
fun HelpLinksScreen(
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = GalaxyTheme.colors

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageTitleHeader(title = copy.helpTitle, subtitle = copy.helpSubtitle)
        }

        item {
            ExternalLinkCard(
                icon = Icons.Filled.Send,
                tint = colors.accentSky,
                eyebrow = copy.telegramLabel,
                title = "@galaxy_tunnel_mm",
                description = copy.telegramDesc,
                onClick = { openExternalUrl("https://t.me/galaxy_tunnel_mm") },
                modifier = Modifier.testTag("help_telegram_link"),
            )
        }

        item {
            ExternalLinkCard(
                icon = Icons.Filled.Language,
                tint = colors.accentIndigo,
                eyebrow = copy.websiteLabel,
                title = "vpn.galaxy-tunnel.top",
                description = copy.websiteDesc,
                onClick = { openExternalUrl("https://vpn.galaxy-tunnel.top") },
                modifier = Modifier.testTag("help_website_link"),
            )
        }

        item {
            Text(
                text = copy.helpNote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun PageTitleHeader(
    title: String,
    subtitle: String,
) {
    val colors = GalaxyTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SectionLabel(
    icon: ImageVector,
    iconTint: Color,
    label: String,
) {
    val colors = GalaxyTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun SelectableOptionButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = activeColor,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor.copy(alpha = 0.12f) else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeColor else colors.border,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = if (selected) activeColor else colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AboutSpecRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    val colors = GalaxyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
        )
        Text(
            text = value,
            fontFamily = FiraCodeFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
        )
    }
}

@Composable
private fun ProtocolChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun QuickLinkCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun ExternalLinkCard(
    icon: ImageVector,
    tint: Color,
    eyebrow: String,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = eyebrow.uppercase(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    color = colors.textSecondary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
