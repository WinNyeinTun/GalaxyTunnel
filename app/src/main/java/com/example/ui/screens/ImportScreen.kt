package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.GalaxyCopy
import com.example.model.BuilderProtocol
import com.example.model.BuilderTransport
import com.example.model.CUSTOM_GROUP_ID
import com.example.model.ProtocolBuilderDraft
import com.example.model.ServerNode
import com.example.ui.components.GalaxyCompactTextField
import com.example.ui.components.ServerGroupManagerDialog
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyAmber
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyEmerald
import com.example.ui.theme.GalaxyRose
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.GalaxyViolet
import com.example.util.QrDecoder
import com.example.util.QrEncoder
import com.example.viewmodel.GalaxyUiState
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ImportConfigScreen(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onImportClipboard: () -> Unit,
    onImportFileUri: (Uri) -> Unit,
    onDecodeQrImageUri: (Uri) -> Unit,
    onQrScanned: (String) -> Unit,
    onInputTextChange: (String) -> Unit,
    onSelectProtocol: (BuilderProtocol) -> Unit,
    onSelectTransport: (BuilderTransport) -> Unit,
    onUpdateDraft: ((ProtocolBuilderDraft) -> ProtocolBuilderDraft) -> Unit,
    onLoadUriIntoBuilder: () -> Unit,
    onBuildUri: () -> Unit,
    onSelectTargetGroup: (String) -> Unit,
    onCreateGroup: (String) -> Pair<Boolean, String>,
    onDeleteGroup: (String) -> String?,
    onSaveConfigs: () -> Unit,
    onCopyImported: (ServerNode) -> Unit,
    onEditImported: (ServerNode) -> Unit,
    onDeleteImported: (ServerNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val context = LocalContext.current

    var showQrDialog by remember { mutableStateOf(false) }
    var showGroupManager by remember { mutableStateOf(false) }
    var builderExpanded by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ServerNode?>(null) }
    var shareQrCandidate by remember { mutableStateOf<ServerNode?>(null) }

    LaunchedEffect(state.builderExpandTrigger) {
        if (state.builderExpandTrigger > 0) {
            builderExpanded = true
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportFileUri(uri)
    }

    val qrPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            showQrDialog = false
            onDecodeQrImageUri(uri)
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("import_screen_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item(key = "import_header") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = copy.importTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = colors.textPrimary,
                )
                Text(
                    text = copy.importSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // 3 Import Source Cards
        item(key = "import_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ImportMethodCard(
                    icon = Icons.Filled.QrCodeScanner,
                    tint = colors.accentBlue,
                    title = copy.importQrTitle,
                    subtitle = copy.importQrDesc,
                    horizontal = true,
                    onClick = {
                        hasCameraPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                        showQrDialog = true
                        if (!hasCameraPermission) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.testTag("import_qr_button"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ImportMethodCard(
                        icon = Icons.Filled.ContentPaste,
                        tint = colors.accentEmerald,
                        title = copy.importClipboardTitle,
                        subtitle = copy.importClipboardDesc,
                        onClick = onImportClipboard,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_clipboard_button"),
                    )
                    ImportMethodCard(
                        icon = Icons.Filled.FolderOpen,
                        tint = colors.accentViolet,
                        title = copy.importFileTitle,
                        subtitle = copy.importFileDesc,
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_file_button"),
                    )
                }
            }
        }

        // Status Feedback Banner
        state.importStatus?.let { status ->
            item(key = "import_status_banner") {
                val toneColor = if (status.isError) colors.accentRose else colors.accentBlue
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = toneColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, toneColor.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.isImportingSubscription) {
                            CircularProgressIndicator(
                                color = toneColor,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = status.message,
                            color = toneColor,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Config URI(s) Multi-line Box
        item(key = "uri_input_card") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = copy.configUrisTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = copy.configUrisHint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                    )
                    GalaxyCompactTextField(
                        value = state.importInputText,
                        onValueChange = onInputTextChange,
                        placeholder = "vless://...\nvmess://...\nhttps://... (subscription URL)",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FiraCodeFontFamily,
                        ),
                        modifier = Modifier.testTag("import_uri_input"),
                    )
                }
            }
        }

        // Collapsible Custom Protocol Builder
        item(key = "custom_protocol_builder") {
            CustomProtocolBuilderCard(
                expanded = builderExpanded,
                draft = state.builderDraft,
                copy = copy,
                onToggleExpanded = { builderExpanded = !builderExpanded },
                onSelectProtocol = onSelectProtocol,
                onSelectTransport = onSelectTransport,
                onUpdateDraft = onUpdateDraft,
                onLoadUriIntoBuilder = onLoadUriIntoBuilder,
                onBuildUri = onBuildUri,
            )
        }

        // Target Group Selector (right above Save Config(s))
        item(key = "target_group_selector") {
            var groupMenuExpanded by remember { mutableStateOf(false) }
            val targetOptions = buildList {
                add(CUSTOM_GROUP_ID to copy.groupCustom)
                state.serverGroups.forEach { g -> add(g.id to g.name) }
            }
            val selectedLabel = targetOptions.firstOrNull { it.first == state.importTargetGroupId }?.second
                ?: copy.groupCustom

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = copy.targetGroupLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { groupMenuExpanded = true }
                                .testTag("import_target_group_dropdown"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = selectedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false },
                            containerColor = colors.bgSecondary,
                        ) {
                            targetOptions.forEach { (id, label) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (id == state.importTargetGroupId) FontWeight.Bold else FontWeight.Normal,
                                            color = if (id == state.importTargetGroupId) colors.accentBlue else colors.textPrimary,
                                        )
                                    },
                                    onClick = {
                                        onSelectTargetGroup(id)
                                        groupMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = GalaxyBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, GalaxyBlue.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { showGroupManager = true }
                            .testTag("import_manage_groups_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = copy.groupManageTitle,
                                tint = colors.accentBlue,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }

        // Save Config(s) Button (shown only when manual text/builder/file/QR content exists)
        item(key = "save_configs_cta") {
            AnimatedVisibility(visible = state.importInputText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (state.isImportingSubscription) GalaxyEmerald.copy(alpha = 0.65f) else GalaxyEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(enabled = !state.isImportingSubscription, onClick = onSaveConfigs)
                        .testTag("save_imported_configs_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.isImportingSubscription) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.saveConfigsBtn,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Saved Imported Configs Section
        item(key = "imported_list_header") {
            Text(
                text = copy.importedConfigsTitle.uppercase(),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (state.importedConfigs.isEmpty()) {
            item(key = "imported_empty") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.bgSecondary,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = copy.importedConfigsEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                    )
                }
            }
        } else {
            items(items = state.importedConfigs, key = { it.id }) { node ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.bgSecondary,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        ) {
                            Text(
                                text = node.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${node.protocol} · ${state.groupDisplayName(node.groupId)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onCopyImported(node) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_imported_${node.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = copy.copyConfigDesc,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { shareQrCandidate = node },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_qr_imported_${node.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = copy.shareQrDesc,
                                    tint = colors.accentBlue,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onEditImported(node) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_imported_${node.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = copy.editConfigDesc,
                                    tint = colors.accentAmber,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = { deleteCandidate = node },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_imported_${node.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = copy.deleteConfigDesc,
                                    tint = colors.accentRose,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // QR Camera & Gallery Image Modal Dialog
    if (showQrDialog) {
        QrScanDialog(
            hasCameraPermission = hasCameraPermission,
            copy = copy,
            onRequestCameraPermission = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickQrImage = {
                qrPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCodeDetected = { value ->
                showQrDialog = false
                onQrScanned(value)
            },
            onDismiss = { showQrDialog = false },
        )
    }

    // Offline QR Share Dialog
    shareQrCandidate?.let { node ->
        QrShareDialog(
            node = node,
            copy = copy,
            onCopyUri = { onCopyImported(node) },
            onDismiss = { shareQrCandidate = null },
        )
    }

    // Server Group Manager Modal
    if (showGroupManager) {
        ServerGroupManagerDialog(
            state = state,
            copy = copy,
            onCreateGroup = onCreateGroup,
            onDeleteGroup = onDeleteGroup,
            onAddConfigsForGroup = { grpId -> onSelectTargetGroup(grpId) },
            onDismiss = { showGroupManager = false },
        )
    }

    // Delete Confirmation Dialog
    deleteCandidate?.let { node ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = colors.bgSecondary,
            title = {
                Text(
                    text = node.name,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Remove this imported configuration?",
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteImported(node)
                        deleteCandidate = null
                    },
                ) {
                    Text("Delete", color = GalaxyRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(copy.cancelBtn, color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun QrShareDialog(
    node: ServerNode,
    copy: GalaxyCopy,
    onCopyUri: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val qrBitmap = remember(node.config) {
        QrEncoder.encodeToBitmap(node.config, sizePx = 512, margin = 1)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.bgSecondary,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.shareQrTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "${node.name} · ${node.protocol}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = copy.closeBtn,
                            tint = colors.textSecondary,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(230.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = copy.shareQrTitle,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = "QR unavailable",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.DarkGray,
                            )
                        }
                    }
                }

                Text(
                    text = copy.shareQrNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onCopyUri,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GalaxyBlueDeep,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("qr_share_copy_uri_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.copyUriBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(copy.closeBtn, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportMethodCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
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
        if (horizontal) {
            Row(
                modifier = Modifier.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = colors.textSecondary,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CustomProtocolBuilderCard(
    expanded: Boolean,
    draft: ProtocolBuilderDraft,
    copy: GalaxyCopy,
    onToggleExpanded: () -> Unit,
    onSelectProtocol: (BuilderProtocol) -> Unit,
    onSelectTransport: (BuilderTransport) -> Unit,
    onUpdateDraft: ((ProtocolBuilderDraft) -> ProtocolBuilderDraft) -> Unit,
    onLoadUriIntoBuilder: () -> Unit,
    onBuildUri: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "builder_chevron",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("protocol_builder_toggle")
                    .clickable(onClick = onToggleExpanded)
                    .padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.accentAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = colors.accentAmber,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.customBuilderTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = copy.customBuilderDesc,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronAngle),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = colors.border)

                    // Protocol tabs
                    Text(
                        text = copy.protocolLabel.uppercase(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BuilderProtocol.entries.forEach { proto ->
                            val selected = draft.protocol == proto
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.accentPrimary else colors.surfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectProtocol(proto) }
                                    .testTag("builder_proto_${proto.name.lowercase()}"),
                            ) {
                                Text(
                                    text = proto.label,
                                    color = if (selected) colors.onAccentPrimary else colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                )
                            }
                        }
                    }

                    // Transport selector (hidden for Shadowsocks)
                    if (draft.protocol != BuilderProtocol.SS) {
                        Text(
                            text = copy.transportLabel.uppercase(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = colors.textSecondary,
                        )
                        val rows = BuilderTransport.entries.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowItems.forEach { tr ->
                                        val selected = draft.transport == tr
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) GalaxyEmerald else colors.surfaceElevated,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onSelectTransport(tr) }
                                                .testTag("builder_transport_${tr.key}"),
                                        ) {
                                            Text(
                                                text = tr.label,
                                                color = if (selected) Color.White else colors.textSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 2.dp),
                                            )
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Dynamic Protocol Fields
                    BuilderTextField(
                        label = "Remarks / Name",
                        value = draft.remarks,
                        onValueChange = { v -> onUpdateDraft { it.copy(remarks = v) } },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BuilderTextField(
                            label = "Address",
                            value = draft.address,
                            onValueChange = { v -> onUpdateDraft { it.copy(address = v) } },
                            modifier = Modifier.weight(2f),
                        )
                        BuilderTextField(
                            label = "Port",
                            value = draft.port,
                            onValueChange = { v -> onUpdateDraft { it.copy(port = v.filter(Char::isDigit)) } },
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (draft.protocol == BuilderProtocol.SS) {
                        BuilderTextField(
                            label = "Encryption Method",
                            value = draft.ssMethod,
                            onValueChange = { v -> onUpdateDraft { it.copy(ssMethod = v) } },
                        )
                        BuilderTextField(
                            label = "Password",
                            value = draft.uuidOrPassword,
                            onValueChange = { v -> onUpdateDraft { it.copy(uuidOrPassword = v) } },
                            isSecret = true,
                        )
                    } else {
                        val isTrojan = draft.protocol == BuilderProtocol.TROJAN
                        BuilderTextField(
                            label = if (isTrojan) "Password" else "ID / UUID",
                            value = draft.uuidOrPassword,
                            onValueChange = { v -> onUpdateDraft { it.copy(uuidOrPassword = v) } },
                            isSecret = isTrojan,
                        )

                        if (draft.protocol == BuilderProtocol.VLESS) {
                            BuilderDropdownField(
                                label = "Flow",
                                selectedValue = draft.flow,
                                options = listOf("" to "none", "xtls-rprx-vision" to "xtls-rprx-vision"),
                                onSelect = { v -> onUpdateDraft { it.copy(flow = v) } },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BuilderDropdownField(
                                label = "Security",
                                selectedValue = draft.security,
                                options = listOf("none" to "none", "tls" to "TLS", "reality" to "Reality"),
                                onSelect = { v -> onUpdateDraft { it.copy(security = v) } },
                                modifier = Modifier.weight(1f),
                            )
                            BuilderDropdownField(
                                label = "Fingerprint",
                                selectedValue = draft.fingerprint,
                                options = listOf(
                                    "chrome" to "Chrome",
                                    "firefox" to "Firefox",
                                    "safari" to "Safari",
                                    "edge" to "Edge",
                                    "" to "None",
                                ),
                                onSelect = { v -> onUpdateDraft { it.copy(fingerprint = v) } },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        BuilderTextField(
                            label = "SNI / Server Name",
                            value = draft.sni,
                            onValueChange = { v -> onUpdateDraft { it.copy(sni = v) } },
                        )

                        if (draft.security == "reality") {
                            BuilderTextField(
                                label = "Reality Public Key (pbk)",
                                value = draft.realityPublicKey,
                                onValueChange = { v -> onUpdateDraft { it.copy(realityPublicKey = v) } },
                            )
                            BuilderTextField(
                                label = "Reality Short ID (sid)",
                                value = draft.realityShortId,
                                onValueChange = { v -> onUpdateDraft { it.copy(realityShortId = v) } },
                            )
                        }

                        when (draft.transport) {
                            BuilderTransport.WS,
                            BuilderTransport.HTTPUPGRADE,
                            BuilderTransport.H2,
                            -> {
                                BuilderTextField(
                                    label = "${draft.transport.label} Host",
                                    value = draft.host,
                                    onValueChange = { v -> onUpdateDraft { it.copy(host = v) } },
                                )
                                BuilderTextField(
                                    label = "${draft.transport.label} Path",
                                    value = draft.path,
                                    onValueChange = { v -> onUpdateDraft { it.copy(path = v) } },
                                )
                            }

                            BuilderTransport.XHTTP -> {
                                BuilderTextField(
                                    label = "XHTTP Host",
                                    value = draft.host,
                                    onValueChange = { v -> onUpdateDraft { it.copy(host = v) } },
                                )
                                BuilderTextField(
                                    label = "XHTTP Path",
                                    value = draft.path,
                                    onValueChange = { v -> onUpdateDraft { it.copy(path = v) } },
                                )
                                BuilderDropdownField(
                                    label = "XHTTP Mode",
                                    selectedValue = draft.xhttpMode,
                                    options = listOf("auto" to "auto", "packet-up" to "packet-up", "stream-up" to "stream-up"),
                                    onSelect = { v -> onUpdateDraft { it.copy(xhttpMode = v) } },
                                )
                            }

                            BuilderTransport.GRPC -> {
                                BuilderTextField(
                                    label = "gRPC Service Name",
                                    value = draft.serviceName,
                                    onValueChange = { v -> onUpdateDraft { it.copy(serviceName = v) } },
                                )
                            }

                            BuilderTransport.TCP,
                            BuilderTransport.KCP,
                            -> {
                                BuilderDropdownField(
                                    label = "Header Type",
                                    selectedValue = draft.headerType,
                                    options = listOf("none" to "none", "http" to "http"),
                                    onSelect = { v -> onUpdateDraft { it.copy(headerType = v) } },
                                )
                            }
                        }
                    }

                    // Edit URI / Build URI actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onLoadUriIntoBuilder,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("builder_load_uri_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = copy.editUriInBoxBtn,
                                color = colors.textPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = onBuildUri,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentPrimary,
                                contentColor = colors.onAccentPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("builder_build_uri_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = copy.buildUriBtn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }

                    Text(
                        text = copy.builderHelperNote,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BuilderTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isSecret: Boolean = false,
) {
    val colors = GalaxyTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
        )
        GalaxyCompactTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
            cornerRadius = 9.dp,
        )
    }
}

@Composable
private fun BuilderDropdownField(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
        )
        Box {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { expanded = true },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.bgSecondary,
            ) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = title,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        onClick = {
                            onSelect(key)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QrScanDialog(
    hasCameraPermission: Boolean,
    copy: GalaxyCopy,
    onRequestCameraPermission: () -> Unit,
    onPickQrImage: () -> Unit,
    onCodeDetected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.bgSecondary,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = copy.qrDialogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = copy.cancelBtn,
                            tint = colors.textSecondary,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasCameraPermission) {
                        CameraQrPreview(
                            onCodeDetected = onCodeDetected,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = copy.qrPermissionNeeded,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRequestCameraPermission,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentPrimary,
                                    contentColor = colors.onAccentPrimary,
                                ),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(copy.qrGrantCameraBtn, color = colors.onAccentPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Text(
                    text = copy.qrPointCameraHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onPickQrImage,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("qr_pick_image_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            tint = colors.onAccentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.qrImageBtn, color = colors.onAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(copy.cancelBtn, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreview(
    onCodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detectedOnce = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        @Suppress("DEPRECATION")
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(720, 720))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(executor) { imageProxy ->
                            try {
                                if (!detectedOnce.get()) {
                                    val buffer = imageProxy.planes[0].buffer
                                    val bytes = ByteArray(buffer.remaining())
                                    buffer.get(bytes)
                                    val decoded = QrDecoder.decodeYuvFrame(
                                        bytes,
                                        imageProxy.width,
                                        imageProxy.height,
                                    )
                                    if (!decoded.isNullOrBlank() && detectedOnce.compareAndSet(false, true)) {
                                        ContextCompat.getMainExecutor(context).execute {
                                            onCodeDetected(decoded)
                                        }
                                    }
                                }
                            } finally {
                                imageProxy.close()
                            }
                        }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                        )
                    } catch (_: Exception) {
                    }
                },
                ContextCompat.getMainExecutor(ctx),
            )
            previewView
        },
    )
}
