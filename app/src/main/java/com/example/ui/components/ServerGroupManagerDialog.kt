package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.i18n.GalaxyCopy
import com.example.model.AppLanguage
import com.example.model.CUSTOM_GROUP_ID
import com.example.model.OFFICIAL_GROUP_ID
import com.example.model.ServerGroup
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState

@Composable
fun ServerGroupManagerDialog(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onCreateGroup: (String) -> Pair<Boolean, String>,
    onDeleteGroup: (String) -> String?,
    onAddConfigsForGroup: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    var newGroupName by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var pendingDeleteGroup by remember { mutableStateOf<ServerGroup?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.bgSecondary,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("server_group_manager_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = copy.groupManageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = copy.groupManageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_group_manager_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = copy.closeBtn,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Create new group input + button
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GalaxyCompactTextField(
                            value = newGroupName,
                            onValueChange = {
                                newGroupName = it
                                if (feedbackMsg != null) feedbackMsg = null
                            },
                            placeholder = copy.groupNewPlaceholder,
                            containerColor = colors.surfaceElevated,
                            cornerRadius = 11.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("new_group_name_input"),
                        )
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = GalaxyBlueDeep,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    val (ok, msg) = onCreateGroup(newGroupName)
                                    feedbackIsError = !ok
                                    feedbackMsg = msg
                                    if (ok) newGroupName = ""
                                }
                                .testTag("create_group_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = copy.groupCreateBtn,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    feedbackMsg?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (feedbackIsError) colors.accentRose else colors.accentEmerald,
                        )
                    }
                }

                HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

                // Existing groups list
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Built-in Official group
                    GroupManagerItemRow(
                        name = state.groupDisplayName(OFFICIAL_GROUP_ID),
                        subtitle = "${state.serversInGroup(OFFICIAL_GROUP_ID).size} ${copy.groupBuiltInSuffix}",
                        badgeText = copy.groupDefaultBadge,
                        onAdd = null,
                        onDelete = null,
                        copy = copy,
                    )
                    // Built-in Custom group
                    GroupManagerItemRow(
                        name = state.groupDisplayName(CUSTOM_GROUP_ID),
                        subtitle = "${state.serversInGroup(CUSTOM_GROUP_ID).size} ${copy.groupServersSuffix}",
                        badgeText = null,
                        onAdd = {
                            onDismiss()
                            onAddConfigsForGroup(CUSTOM_GROUP_ID)
                        },
                        onDelete = null,
                        copy = copy,
                    )
                    // User-created custom groups
                    state.serverGroups.forEach { group ->
                        GroupManagerItemRow(
                            name = group.name,
                            subtitle = "${state.serversInGroup(group.id).size} ${copy.groupServersSuffix}",
                            badgeText = null,
                            onAdd = {
                                onDismiss()
                                onAddConfigsForGroup(group.id)
                            },
                            onDelete = { pendingDeleteGroup = group },
                            copy = copy,
                        )
                    }
                }
            }
        }
    }

    pendingDeleteGroup?.let { group ->
        val isMy = state.language == AppLanguage.MY
        val body = if (isMy) {
            "\"${group.name}\" Group ကို ဖျက်မလား? (အထဲက Config တွေကို \"ကိုယ်ပိုင်\" Tab ထဲ ရွှေ့ပေးပါမယ်)"
        } else {
            "Delete \"${group.name}\"? (Configs inside will move to Custom.)"
        }
        AlertDialog(
            onDismissRequest = { pendingDeleteGroup = null },
            containerColor = colors.bgSecondary,
            title = {
                Text(
                    text = copy.groupDeleteConfirmTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
            },
            text = {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val msg = onDeleteGroup(group.id)
                        if (msg != null) {
                            feedbackIsError = false
                            feedbackMsg = msg
                        }
                        pendingDeleteGroup = null
                    },
                    modifier = Modifier.testTag("confirm_delete_group_button"),
                ) {
                    Text(
                        text = copy.groupDeleteConfirmAction,
                        color = colors.accentRose,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGroup = null }) {
                    Text(
                        text = copy.cancelBtn,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}

@Composable
private fun GroupManagerItemRow(
    name: String,
    subtitle: String,
    badgeText: String?,
    onAdd: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    copy: GalaxyCopy,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.7f else 0.9f),
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 10.5.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.border.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badgeText.uppercase(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                    )
                }
            } else {
                if (onAdd != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GalaxyBlue.copy(alpha = 0.12f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAdd),
                    ) {
                        Text(
                            text = copy.groupAddBtn,
                            color = colors.accentBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = copy.groupDeleteDesc,
                            tint = colors.accentRose,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
