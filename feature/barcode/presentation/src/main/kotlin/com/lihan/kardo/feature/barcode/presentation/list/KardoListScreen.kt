package com.lihan.kardo.feature.barcode.presentation.list

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lihan.kardo.core.designsystem.component.KardoButton
import com.lihan.kardo.core.designsystem.component.KardoButtonVariant
import com.lihan.kardo.core.designsystem.component.KardoCard
import com.lihan.kardo.core.designsystem.component.KardoCardVariant
import com.lihan.kardo.core.designsystem.component.KardoCheckbox
import com.lihan.kardo.core.designsystem.component.KardoFloatingActionButton
import com.lihan.kardo.core.designsystem.component.KardoSyncChip
import com.lihan.kardo.core.designsystem.component.KardoTopAppBar
import com.lihan.kardo.core.designsystem.icon.KardoCardIcon
import com.lihan.kardo.core.designsystem.icon.KardoIcons
import com.lihan.kardo.core.designsystem.modifier.tactileBorderedSurface
import com.lihan.kardo.core.designsystem.theme.KardoCardTone
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.presentation.ObserveAsEvents
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import com.lihan.kardo.feature.barcode.presentation.R
import com.lihan.kardo.feature.barcode.presentation.backup.BACKUP_IMPORT_MIME_TYPES
import com.lihan.kardo.feature.barcode.presentation.backup.BackupDocumentIo
import com.lihan.kardo.feature.barcode.presentation.component.KardoMaxContentWidth
import com.lihan.kardo.feature.barcode.presentation.scanner.CameraBarcodeScanner
import com.lihan.kardo.feature.barcode.presentation.scanner.ScannedBarcodeCandidatePickerSheet
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun KardoListRoot(
    onNavigateBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToCreateWithPrefill: (String, String) -> Unit,
    onNavigateToEdit: (String) -> Unit,
    viewModel: KardoListViewModel = koinViewModel(),
    backupDocumentIo: BackupDocumentIo = koinInject()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val cameraScanner = remember(context) { CameraBarcodeScanner(context) }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            viewModel.onAction(KardoListAction.OnImportCancelled)
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            when (val result = backupDocumentIo.readText(uri)) {
                is Result.Success -> viewModel.onAction(KardoListAction.OnImportContentLoaded(result.data))
                is Result.Error -> viewModel.onAction(KardoListAction.OnImportIoError(result.error))
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onAction(KardoListAction.OnImagePicked(uri.toString()))
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            KardoListEvent.NavigateBack -> onNavigateBack()
            KardoListEvent.NavigateToCreate -> onNavigateToCreate()
            is KardoListEvent.NavigateToCreateWithPrefill -> {
                onNavigateToCreateWithPrefill(event.code, event.formatKey)
            }

            is KardoListEvent.NavigateToEdit -> onNavigateToEdit(event.barcodeId)
            KardoListEvent.LaunchImportDocument -> {
                importDocumentLauncher.launch(BACKUP_IMPORT_MIME_TYPES)
            }

            is KardoListEvent.ShowMessage -> {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    KardoListScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onScanClick = {
            cameraScanner.startScan(
                onSuccess = { candidate ->
                    viewModel.onAction(KardoListAction.OnCameraScanResult(candidate))
                },
                onError = { error ->
                    viewModel.onAction(KardoListAction.OnCameraScanError(error))
                }
            )
        },
        onImportImageClick = {
            imagePickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    )
}

@Composable
fun KardoListScreen(
    state: KardoListState,
    onAction: (KardoListAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onScanClick: () -> Unit = {},
    onImportImageClick: () -> Unit = {}
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    if (state.showCandidatePickerSheet && state.detectedCandidates.isNotEmpty()) {
        ScannedBarcodeCandidatePickerSheet(
            candidates = state.detectedCandidates,
            onSelect = { candidate ->
                onAction(KardoListAction.OnSelectScannedCandidate(candidate))
            },
            onDismiss = { onAction(KardoListAction.OnDismissCandidatePicker) }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.surfacePage,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            KardoTopAppBar(
                title = stringResource(R.string.kardo_list_title),
                onBackClick = { onAction(KardoListAction.OnBackClick) },
                actions = {
                    val chipLabel = if (state.maxSelectedCount != null) {
                        stringResource(
                            R.string.kardo_list_selected_count_with_limit,
                            state.selectedCount,
                            state.maxSelectedCount
                        )
                    } else {
                        stringResource(R.string.kardo_list_selected_count, state.selectedCount)
                    }
                    val chipColor = if (state.isSelectionLimitReached) {
                        colors.accentPrimary
                    } else {
                        colors.accentSuccess
                    }
                    KardoSyncChip(
                        label = chipLabel,
                        containerColor = chipColor,
                        modifier = Modifier.padding(end = spacing.lg)
                    )
                }
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                KardoFloatingActionButton(
                    onClick = onScanClick,
                    icon = KardoIcons.ScanBarcode,
                    containerColor = colors.surfaceElevated,
                    enabled = !state.isDecodingImage,
                    contentDescription = stringResource(R.string.cd_scan_barcode),
                    modifier = Modifier.testTag(KardoTestTags.LIST_SCAN_FAB)
                )
                KardoFloatingActionButton(
                    onClick = onImportImageClick,
                    icon = KardoIcons.PhotoLibrary,
                    containerColor = colors.surfaceElevated,
                    enabled = !state.isDecodingImage,
                    isLoading = state.isDecodingImage,
                    contentDescription = stringResource(R.string.cd_import_image),
                    modifier = Modifier.testTag(KardoTestTags.LIST_IMPORT_IMAGE_FAB)
                )
                KardoFloatingActionButton(
                    onClick = { onAction(KardoListAction.OnAddClick) },
                    contentDescription = stringResource(R.string.cd_add_barcode),
                    modifier = Modifier.testTag(KardoTestTags.LIST_ADD_FAB)
                )
            }
        }
    ) { innerPadding ->
        if (!state.isLoading && state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xxxl, vertical = spacing.lg),
                contentAlignment = Alignment.Center
            ) {
                KardoCard(
                    variant = KardoCardVariant.FormBlock,
                    modifier = Modifier
                        .widthIn(max = KardoMaxContentWidth)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        Text(
                            text = stringResource(R.string.kardo_list_empty_title),
                            style = typography.sectionTitle,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.kardo_list_empty_subtitle),
                            style = typography.bodyLead,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        KardoButton(
                            onClick = { onAction(KardoListAction.OnImportBackupClick) },
                            variant = KardoButtonVariant.Secondary,
                            enabled = !state.isImportingBackup,
                            modifier = Modifier.testTag(KardoTestTags.LIST_EMPTY_IMPORT_BUTTON)
                        ) {
                            if (state.isImportingBackup) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = stringResource(R.string.settings_backup_in_progress),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.kardo_list_empty_import_cta),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val layoutDirection = LocalLayoutDirection.current
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(
                    start = spacing.xl + innerPadding.calculateStartPadding(layoutDirection),
                    end = spacing.xl + innerPadding.calculateEndPadding(layoutDirection),
                    top = spacing.lg + innerPadding.calculateTopPadding(),
                    bottom = 224.dp + innerPadding.calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                items(
                    items = state.items,
                    key = { it.id },
                    contentType = { "barcode_item" }
                ) { item ->
                    KardoListRow(
                        item = item,
                        checkboxEnabled = item.isSelectedForWidget || !state.isSelectionLimitReached,
                        onToggle = { isSelected ->
                            onAction(KardoListAction.OnToggleSelected(item.id, isSelected))
                        },
                        onClick = { onAction(KardoListAction.OnItemClick(item.id)) },
                        modifier = Modifier.widthIn(max = KardoMaxContentWidth)
                    )
                }
            }
        }
    }
}

@Composable
private fun KardoListRow(
    item: KardoListItemUi,
    checkboxEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val shapes = KardoTheme.shapes
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography
    val borderWidth = KardoTheme.borderWidth

    KardoCard(
        variant = KardoCardVariant.ListItem,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag(KardoTestTags.listItem(item.code))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .tactileBorderedSurface(
                        containerColor = item.tone.color,
                        borderColor = colors.border,
                        borderWidth = borderWidth.thin,
                        shape = shapes.md
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(item.icon.drawableRes),
                    contentDescription = null,
                    tint = colors.textOnCandy,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                Text(
                    text = item.title,
                    style = typography.listTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.code,
                    style = typography.listSub,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            KardoCheckbox(
                checked = item.isSelectedForWidget,
                onCheckedChange = onToggle,
                enabled = checkboxEnabled,
                modifier = Modifier.testTag(KardoTestTags.listCheckbox(item.code))
            )
        }
    }
}

private val SampleListItems = listOf(
    KardoListItemUi(
        id = "1",
        title = "手機條碼",
        code = "/7K9P2M8",
        icon = KardoCardIcon.Invoice,
        tone = KardoCardTone.Coral,
        isSelectedForWidget = true
    ),
    KardoListItemUi(
        id = "2",
        title = "7-ELEVEN",
        code = "OP98210473",
        icon = KardoCardIcon.SevenEleven,
        tone = KardoCardTone.Yellow,
        isSelectedForWidget = true
    ),
    KardoListItemUi(
        id = "3",
        title = "中油 VIP",
        code = "CPC5519023",
        icon = KardoCardIcon.Fuel,
        tone = KardoCardTone.Aqua,
        isSelectedForWidget = false
    )
)

@Preview(name = "Empty Light", showBackground = true)
@Composable
private fun KardoListEmptyLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(isLoading = false),
            onAction = {}
        )
    }
}

@Preview(name = "Empty Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun KardoListEmptyDarkPreview() {
    KardoTheme(darkTheme = true) {
        KardoListScreen(
            state = KardoListState(isLoading = false),
            onAction = {}
        )
    }
}

@Preview(name = "Empty Importing Light", showBackground = true)
@Composable
private fun KardoListEmptyImportingLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(isLoading = false, isImportingBackup = true),
            onAction = {}
        )
    }
}

@Preview(name = "Populated Light", showBackground = true)
@Composable
private fun KardoListPopulatedLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(items = SampleListItems, isLoading = false),
            onAction = {}
        )
    }
}

@Preview(name = "Decoding Image Light", showBackground = true)
@Composable
private fun KardoListDecodingLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(
                items = SampleListItems,
                isLoading = false,
                isDecodingImage = true
            ),
            onAction = {}
        )
    }
}

@Preview(name = "Populated Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun KardoListPopulatedDarkPreview() {
    KardoTheme(darkTheme = true) {
        KardoListScreen(
            state = KardoListState(items = SampleListItems, isLoading = false),
            onAction = {}
        )
    }
}

@Preview(name = "Tablet Light", widthDp = 840, heightDp = 600, showBackground = true)
@Composable
private fun KardoListTabletLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(items = SampleListItems, isLoading = false),
            onAction = {}
        )
    }
}

private val SampleLimitReachedItems = listOf(
    KardoListItemUi("1", "手機條碼", "/7K9P2M8", KardoCardIcon.Invoice, KardoCardTone.Coral, true),
    KardoListItemUi("2", "7-ELEVEN", "OP98210473", KardoCardIcon.SevenEleven, KardoCardTone.Yellow, true),
    KardoListItemUi("3", "全家", "FM20485910", KardoCardIcon.FamilyMart, KardoCardTone.Sky, true),
    KardoListItemUi("4", "全聯", "PX11223344", KardoCardIcon.PxMart, KardoCardTone.Mint, true),
    KardoListItemUi("5", "中油 VIP", "CPC5519023", KardoCardIcon.Fuel, KardoCardTone.Aqua, true),
    KardoListItemUi("6", "健身房", "GYM889900", KardoCardIcon.Dumbbell, KardoCardTone.Lilac, false)
)

@Preview(name = "Limit Reached Light", showBackground = true)
@Composable
private fun KardoListLimitReachedLightPreview() {
    KardoTheme(darkTheme = false) {
        KardoListScreen(
            state = KardoListState(items = SampleLimitReachedItems, maxSelectedCount = 5, isLoading = false),
            onAction = {}
        )
    }
}

@Preview(name = "Limit Reached Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun KardoListLimitReachedDarkPreview() {
    KardoTheme(darkTheme = true) {
        KardoListScreen(
            state = KardoListState(items = SampleLimitReachedItems, maxSelectedCount = 5, isLoading = false),
            onAction = {}
        )
    }
}
