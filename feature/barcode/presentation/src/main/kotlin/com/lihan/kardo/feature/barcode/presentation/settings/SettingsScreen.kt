package com.lihan.kardo.feature.barcode.presentation.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lihan.kardo.core.designsystem.component.KardoButton
import com.lihan.kardo.core.designsystem.component.KardoButtonVariant
import com.lihan.kardo.core.designsystem.component.KardoCard
import com.lihan.kardo.core.designsystem.component.KardoCardVariant
import com.lihan.kardo.core.designsystem.component.KardoIconButton
import com.lihan.kardo.core.designsystem.component.KardoTextField
import com.lihan.kardo.core.designsystem.component.KardoTopAppBar
import com.lihan.kardo.core.designsystem.icon.KardoAppIconPreviews
import com.lihan.kardo.core.designsystem.icon.KardoIcons
import com.lihan.kardo.core.designsystem.modifier.tactileBorderedSurface
import com.lihan.kardo.core.designsystem.modifier.tactileShadow
import com.lihan.kardo.core.designsystem.theme.KardoPalette
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.core.designsystem.theme.KardoThemeStyle
import com.lihan.kardo.core.domain.AppIcon
import com.lihan.kardo.core.domain.AppThemePack
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SupporterPurchaseState
import com.lihan.kardo.core.domain.ThemeMode
import com.lihan.kardo.core.domain.WidgetBrandPillConfig
import com.lihan.kardo.core.presentation.ObserveAsEvents
import com.lihan.kardo.core.presentation.SupporterPurchaseLauncher
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import com.lihan.kardo.feature.barcode.presentation.R
import com.lihan.kardo.feature.barcode.presentation.backup.BACKUP_IMPORT_MIME_TYPES
import com.lihan.kardo.feature.barcode.presentation.backup.BackupDocumentIo
import com.lihan.kardo.feature.barcode.presentation.component.KardoMaxContentWidth
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun SettingsRoot(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    purchaseLauncher: SupporterPurchaseLauncher = koinInject(),
    backupDocumentIo: BackupDocumentIo = koinInject()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val sheetSnackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            viewModel.onAction(SettingsAction.OnExportCancelled)
            return@rememberLauncherForActivityResult
        }
        val json = viewModel.peekPendingExportJson()
        if (json == null) {
            viewModel.onAction(SettingsAction.OnExportCancelled)
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            when (val result = backupDocumentIo.writeText(uri, json)) {
                is Result.Success -> viewModel.onAction(SettingsAction.OnExportWriteSuccess)
                is Result.Error -> viewModel.onAction(SettingsAction.OnExportWriteError(result.error))
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            viewModel.onAction(SettingsAction.OnImportCancelled)
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            when (val result = backupDocumentIo.readText(uri)) {
                is Result.Success -> viewModel.onAction(SettingsAction.OnImportContentLoaded(result.data))
                is Result.Error -> viewModel.onAction(SettingsAction.OnImportIoError(result.error))
            }
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.NavigateBack -> onNavigateBack()
            SettingsEvent.LaunchSupporterPurchase -> {
                val activity = context.findActivity() ?: return@ObserveAsEvents
                coroutineScope.launch {
                    val result = purchaseLauncher.launchPurchase(activity)
                    viewModel.onPurchaseLaunchResult(result)
                }
            }

            is SettingsEvent.LaunchExportDocument -> {
                exportDocumentLauncher.launch(event.suggestedFileName)
            }

            SettingsEvent.LaunchImportDocument -> {
                importDocumentLauncher.launch(BACKUP_IMPORT_MIME_TYPES)
            }

            is SettingsEvent.ShowMessage -> {
                coroutineScope.launch {
                    val targetHost = if (viewModel.state.value.isSupporterSheetVisible) {
                        sheetSnackbarHostState
                    } else {
                        snackbarHostState
                    }
                    targetHost.currentSnackbarData?.dismiss()
                    targetHost.showSnackbar(event.message.asString(context))
                }
            }
        }
    }

    SettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        sheetSnackbarHostState = sheetSnackbarHostState,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    sheetSnackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clearFocusAndHideKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.surfacePage,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            KardoTopAppBar(
                title = stringResource(R.string.settings_title),
                onBackClick = { onAction(SettingsAction.OnBackClick) },
                actions = {
                    KardoIconButton(
                        onClick = {
                            onAction(SettingsAction.OnToggleTheme(currentlyDark = isDarkTheme))
                        },
                        icon = if (isDarkTheme) KardoIcons.Sun else KardoIcons.Moon,
                        contentDescription = stringResource(
                            if (isDarkTheme) {
                                R.string.cd_switch_to_light_theme
                            } else {
                                R.string.cd_switch_to_dark_theme
                            }
                        ),
                        modifier = Modifier.padding(end = spacing.xs)
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { clearFocusAndHideKeyboard() })
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = KardoMaxContentWidth)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xl)
                ) {
                    SupporterCard(
                        state = state,
                        onAction = { action ->
                            clearFocusAndHideKeyboard()
                            onAction(action)
                        }
                    )

                    ThemePackSectionCard(
                        selectedThemePack = state.themePack,
                        isSupporter = state.isSupporter,
                        onSelectThemePack = {
                            clearFocusAndHideKeyboard()
                            onAction(SettingsAction.OnSelectThemePack(it))
                        }
                    )

                    BrandPillSectionCard(
                        showBrandPill = state.showBrandPill,
                        brandPillText = state.brandPillText,
                        isSupporter = state.isSupporter,
                        onToggleShowBrandPill = {
                            clearFocusAndHideKeyboard()
                            onAction(SettingsAction.OnToggleShowBrandPill(it))
                        },
                        onBrandPillTextChange = { onAction(SettingsAction.OnBrandPillTextChange(it)) },
                        onDone = clearFocusAndHideKeyboard,
                        onLockedClick = {
                            clearFocusAndHideKeyboard()
                            onAction(SettingsAction.OnOpenSupporterSheet)
                        }
                    )

                    if (state.isSupporter) {
                        AppIconSectionCard(
                            selectedAppIcon = state.appIcon,
                            onSelectAppIcon = {
                                clearFocusAndHideKeyboard()
                                onAction(SettingsAction.OnSelectAppIcon(it))
                            }
                        )
                    }

                    BarcodeBackupSectionCard(
                        isBusy = state.isBackupOperationInProgress,
                        onExportClick = {
                            clearFocusAndHideKeyboard()
                            onAction(SettingsAction.OnExportBackupClick)
                        },
                        onImportClick = {
                            clearFocusAndHideKeyboard()
                            onAction(SettingsAction.OnImportBackupClick)
                        }
                    )

                    if (state.isDebugBuild) {
                        DebugSupporterCard(
                            isDebugOverrideEnabled = state.isDebugOverrideEnabled,
                            onToggle = {
                                clearFocusAndHideKeyboard()
                                onAction(SettingsAction.OnToggleDebugSupporter(it))
                            }
                        )
                    }
                }
            }

            if (state.appVersionName.isNotBlank()) {
                Text(
                    text = stringResource(R.string.settings_version_label, state.appVersionName),
                    style = typography.listSub,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl, vertical = spacing.md)
                )
            }
        }
    }

    if (state.isSupporterSheetVisible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onAction(SettingsAction.OnDismissSupporterSheet) },
            sheetState = sheetState,
            containerColor = colors.surfaceCanvas,
            contentColor = colors.textPrimary
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                SupporterUnlockSheetContent(
                    localizedPrice = state.localizedPrice,
                    purchaseState = state.purchaseState,
                    supporterError = state.supporterError,
                    onPurchaseClick = { onAction(SettingsAction.OnPurchaseSupporterClick) },
                    onRestoreClick = { onAction(SettingsAction.OnRestorePurchaseClick) }
                )
                SnackbarHost(
                    hostState = sheetSnackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (state.isDeveloperNoteSheetVisible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onAction(SettingsAction.OnDismissDeveloperNoteSheet) },
            sheetState = sheetState,
            containerColor = colors.surfaceCanvas,
            contentColor = colors.textPrimary
        ) {
            DeveloperNoteSheetContent(
                onDismissClick = { onAction(SettingsAction.OnDismissDeveloperNoteSheet) }
            )
        }
    }
}

@Composable
private fun SupporterCard(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography
    val shapes = KardoTheme.shapes

    KardoCard(
        variant = if (state.isSupporter) KardoCardVariant.DeckNote else KardoCardVariant.FormBlock,
        modifier = Modifier.fillMaxWidth()
    ) {
        val titleColor = if (state.isSupporter) colors.textOnCandy else colors.textPrimary
        val bodyColor = if (state.isSupporter) colors.textOnCandy else colors.textSecondary

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                KardoAppIconBadge(size = 42.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (state.isSupporter) {
                                R.string.settings_supporter_title_unlocked
                            } else {
                                R.string.settings_supporter_title_locked
                            }
                        ),
                        style = typography.sectionTitle,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            if (state.isSupporter) {
                                R.string.settings_supporter_desc_unlocked
                            } else {
                                R.string.settings_supporter_desc_locked
                            }
                        ),
                        style = typography.listSub,
                        color = bodyColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!state.isSupporter) {
                    Box(
                        modifier = Modifier
                            .tactileBorderedSurface(
                                containerColor = colors.accentPrimary,
                                borderColor = colors.border,
                                borderWidth = KardoTheme.borderWidth.thin,
                                shape = shapes.pill
                            )
                            .clip(shapes.pill)
                            .clickable(onClick = { onAction(SettingsAction.OnOpenSupporterSheet) })
                            .padding(horizontal = spacing.md, vertical = spacing.xs)
                    ) {
                        Text(
                            text = state.localizedPrice ?: stringResource(R.string.settings_supporter_unlock_cta),
                            style = typography.badge,
                            color = colors.textOnCandy,
                            maxLines = 1
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .tactileBorderedSurface(
                                containerColor = KardoPalette.White,
                                borderColor = KardoPalette.Zinc900,
                                borderWidth = KardoTheme.borderWidth.thin,
                                shape = shapes.pill
                            )
                            .clip(shapes.pill)
                            .clickable(onClick = { onAction(SettingsAction.OnOpenDeveloperNoteSheet) })
                            .padding(horizontal = spacing.md, vertical = spacing.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_developer_note_cta),
                            style = typography.badge,
                            color = KardoPalette.Zinc900,
                            maxLines = 1
                        )
                    }
                }
            }

            if (state.purchaseState == SupporterPurchaseState.PENDING) {
                Text(
                    text = stringResource(R.string.settings_supporter_pending_notice),
                    style = typography.listSub,
                    color = colors.accentPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePackSectionCard(
    selectedThemePack: AppThemePack,
    isSupporter: Boolean,
    onSelectThemePack: (AppThemePack) -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    KardoCard(
        variant = KardoCardVariant.FormBlock,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = stringResource(R.string.settings_theme_pack_label),
                style = typography.sectionTitle,
                color = colors.textPrimary
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                AppThemePack.entries.forEach { pack ->
                    val isLocked = pack != AppThemePack.CLASSIC && !isSupporter
                    ThemePackChip(
                        pack = pack,
                        isSelected = pack == selectedThemePack,
                        isLocked = isLocked,
                        onClick = { onSelectThemePack(pack) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandPillSectionCard(
    showBrandPill: Boolean,
    brandPillText: String,
    isSupporter: Boolean,
    onToggleShowBrandPill: (Boolean) -> Unit,
    onBrandPillTextChange: (String) -> Unit,
    onLockedClick: () -> Unit,
    onDone: () -> Unit = {}
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    KardoCard(
        variant = KardoCardVariant.FormBlock,
        modifier = Modifier
            .fillMaxWidth()
            .let { base ->
                if (!isSupporter) base.clickable(onClick = onLockedClick) else base
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.settings_pill_section_title),
                    style = typography.sectionTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (!isSupporter) {
                    Icon(
                        painter = KardoIcons.Lock,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_pill_show_label),
                        style = typography.cardLabel,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_pill_show_desc),
                        style = typography.listSub,
                        color = colors.textSecondary
                    )
                }
                Switch(
                    checked = showBrandPill,
                    onCheckedChange = { checked ->
                        if (isSupporter) onToggleShowBrandPill(checked) else onLockedClick()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.textOnCandy,
                        checkedTrackColor = colors.accentPrimary,
                        checkedBorderColor = colors.border,
                        uncheckedThumbColor = colors.border,
                        uncheckedTrackColor = colors.surfaceCanvas,
                        uncheckedBorderColor = colors.border
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.settings_pill_text_label),
                    style = typography.listSub,
                    color = colors.textSecondary
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    KardoTextField(
                        value = brandPillText,
                        onValueChange = { raw ->
                            if (isSupporter) {
                                onBrandPillTextChange(raw.take(WidgetBrandPillConfig.MAX_LENGTH))
                            } else {
                                onLockedClick()
                            }
                        },
                        placeholder = stringResource(R.string.settings_pill_text_placeholder),
                        enabled = isSupporter && showBrandPill,
                        singleLine = true,
                        isMono = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onDone() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isSupporter) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(onClick = onLockedClick)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_pill_text_hint),
                    style = typography.listSub,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppIconSectionCard(
    selectedAppIcon: AppIcon,
    onSelectAppIcon: (AppIcon) -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    KardoCard(
        variant = KardoCardVariant.FormBlock,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = stringResource(R.string.settings_app_icon_section_title),
                style = typography.sectionTitle,
                color = colors.textPrimary
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                AppIcon.entries.forEach { icon ->
                    AppIconOptionTile(
                        icon = icon,
                        isSelected = icon == selectedAppIcon,
                        onClick = { onSelectAppIcon(icon) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIconOptionTile(
    icon: AppIcon,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography
    val elevation = KardoTheme.elevation
    val tileShape = RoundedCornerShape(14.dp)
    val label = stringResource(icon.labelRes())

    Column(
        modifier = modifier
            .width(64.dp)
            .semantics { selected = isSelected }
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Box(modifier = Modifier.size(56.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isSelected) {
                            Modifier.tactileShadow(
                                offset = elevation.control,
                                shape = tileShape,
                                color = colors.shadow
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(tileShape)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = if (isSelected) colors.accentPrimary else colors.border,
                        shape = tileShape
                    )
            ) {
                Image(
                    painter = painterResource(icon.previewDrawableRes()),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 3.dp, y = 3.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.accentPrimary)
                        .border(1.5.dp, colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = KardoIcons.Check,
                        contentDescription = null,
                        tint = colors.textOnCandy,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Text(
            text = label,
            style = typography.listSub.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BarcodeBackupSectionCard(
    isBusy: Boolean,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    KardoCard(
        variant = KardoCardVariant.FormBlock,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.settings_backup_section_title),
                    style = typography.sectionTitle,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_backup_section_desc),
                    style = typography.listSub,
                    color = colors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                KardoButton(
                    onClick = onExportClick,
                    variant = KardoButtonVariant.Primary,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(KardoTestTags.SETTINGS_BACKUP_EXPORT_BUTTON)
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_export_cta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                KardoButton(
                    onClick = onImportClick,
                    variant = KardoButtonVariant.Secondary,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(KardoTestTags.SETTINGS_BACKUP_IMPORT_BUTTON)
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_import_cta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isBusy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.textSecondary
                    )
                    Text(
                        text = stringResource(R.string.settings_backup_in_progress),
                        style = typography.listSub,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugSupporterCard(
    isDebugOverrideEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    KardoCard(
        variant = KardoCardVariant.FormBlock,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_debug_section_title),
                    style = typography.sectionTitle,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = stringResource(R.string.settings_debug_supporter_label),
                    style = typography.cardLabel,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_debug_supporter_desc),
                    style = typography.listSub,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = isDebugOverrideEnabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun SupporterUnlockSheetContent(
    localizedPrice: String?,
    purchaseState: SupporterPurchaseState,
    supporterError: com.lihan.kardo.core.domain.SupporterError?,
    onPurchaseClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl)
            .padding(top = spacing.sm, bottom = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KardoAppIconBadge(size = 68.dp)

        Spacer(modifier = Modifier.height(spacing.lg))

        Text(
            text = stringResource(R.string.supporter_sheet_title),
            style = typography.pageTitle.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(spacing.xxl))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xs)
        ) {
            SupporterFeatureStep(
                title = stringResource(R.string.supporter_sheet_feature_themes_title),
                showConnector = true
            )
            SupporterFeatureStep(
                title = stringResource(R.string.supporter_sheet_feature_pill_title),
                showConnector = true
            )
            SupporterFeatureStep(
                title = stringResource(R.string.supporter_sheet_feature_once_title),
                showConnector = false
            )
        }

        if (purchaseState == SupporterPurchaseState.PENDING) {
            Spacer(modifier = Modifier.height(spacing.md))
            Text(
                text = stringResource(R.string.settings_supporter_pending_notice),
                style = typography.listSub,
                color = colors.accentPrimary,
                textAlign = TextAlign.Center
            )
        }

        if (supporterError != null) {
            Spacer(modifier = Modifier.height(spacing.md))
            Text(
                text = supporterError.toUiText().asString(),
                style = typography.listSub,
                color = colors.accentDanger,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(spacing.xxl))

        val ctaText = if (localizedPrice != null) {
            stringResource(R.string.supporter_sheet_cta_with_price, localizedPrice)
        } else {
            stringResource(R.string.settings_supporter_unlock_cta)
        }

        KardoButton(
            onClick = onPurchaseClick,
            variant = KardoButtonVariant.Primary,
            enabled = purchaseState != SupporterPurchaseState.LOADING &&
                purchaseState != SupporterPurchaseState.PENDING,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = ctaText)
        }

        Spacer(modifier = Modifier.height(spacing.sm))

        val isLoading = purchaseState == SupporterPurchaseState.LOADING
        TextButton(
            onClick = onRestoreClick,
            enabled = !isLoading
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = colors.textSecondary
                    )
                    Text(
                        text = stringResource(R.string.settings_restore_purchase_loading),
                        style = typography.cardLabel,
                        color = colors.textSecondary
                    )
                } else {
                    val restoreQuestion = stringResource(R.string.supporter_sheet_restore_question)
                    val restoreAction = stringResource(R.string.settings_restore_purchase)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(restoreQuestion)
                                append(" ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append(restoreAction)
                            }
                        },
                        style = typography.cardLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun DeveloperNoteSheetContent(
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography
    val shapes = KardoTheme.shapes

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl)
            .padding(top = spacing.sm, bottom = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KardoAppIconBadge(size = 64.dp)

        Spacer(modifier = Modifier.height(spacing.lg))

        Box(
            modifier = Modifier
                .tactileBorderedSurface(
                    containerColor = colors.accentPrimary,
                    borderColor = colors.border,
                    borderWidth = KardoTheme.borderWidth.thin,
                    shape = shapes.pill
                )
                .padding(horizontal = spacing.md, vertical = spacing.xs)
        ) {
            Text(
                text = stringResource(R.string.developer_note_badge),
                style = typography.badge,
                color = colors.textOnCandy
            )
        }

        Spacer(modifier = Modifier.height(spacing.md))

        Text(
            text = stringResource(R.string.developer_note_title),
            style = typography.pageTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(spacing.md))

        KardoCard(
            variant = KardoCardVariant.FormBlock,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.developer_note_message),
                style = typography.bodyLead,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(spacing.xl))

        KardoButton(
            onClick = onDismissClick,
            variant = KardoButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(R.string.developer_note_close_cta))
        }
    }
}

@Composable
private fun SupporterFeatureStep(
    title: String,
    showConnector: Boolean
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.accentPrimary)
                    .border(1.5.dp, colors.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = KardoIcons.Check,
                    contentDescription = null,
                    tint = colors.textOnCandy,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(spacing.lg)
                        .background(colors.border.copy(alpha = 0.2f))
                )
            }
        }

        Text(
            text = title,
            style = typography.cardLabel.copy(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (showConnector) spacing.lg else 0.dp)
        )
    }
}

@Composable
private fun KardoAppIconBadge(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .tactileShadow(
                offset = 3.dp,
                shape = shape,
                color = colors.shadow
            )
            .tactileBorderedSurface(
                containerColor = KardoPalette.Yellow400,
                borderColor = KardoPalette.Zinc900,
                borderWidth = 2.dp,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = KardoIcons.AppMark,
            contentDescription = null,
            modifier = Modifier.size(size * 0.78f)
        )
    }
}

@Composable
private fun ThemePackChip(
    pack: AppThemePack,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val shapes = KardoTheme.shapes
    val borderWidth = KardoTheme.borderWidth
    val elevation = KardoTheme.elevation
    val typography = KardoTheme.typography
    val spacing = KardoTheme.spacing
    val style = pack.toThemeStyle()

    val containerColor = if (isSelected) colors.accentPrimary else colors.surfaceCanvas
    val contentColor = if (isSelected) colors.textOnCandy else colors.textPrimary
    val shadowOffset = if (isSelected) elevation.control else elevation.none

    Surface(
        onClick = onClick,
        modifier = modifier
            .semantics { selected = isSelected }
            .tactileShadow(
                offset = shadowOffset,
                shape = shapes.pill,
                color = colors.shadow
            )
            .tactileBorderedSurface(
                containerColor = containerColor,
                borderColor = colors.border,
                borderWidth = borderWidth.thin,
                shape = shapes.pill
            ),
        shape = shapes.pill,
        color = Color.Transparent,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.mdPlus, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Box(
                modifier = Modifier.size(width = 22.dp, height = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(style.previewSurface)
                        .border(1.5.dp, style.previewBorder, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .offset(x = 8.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(style.previewAccent)
                        .border(1.5.dp, style.previewBorder, CircleShape)
                )
            }
            Text(
                text = stringResource(pack.labelRes()),
                style = typography.listSub,
                color = contentColor,
                maxLines = 1
            )
            if (isLocked) {
                Icon(
                    painter = KardoIcons.Lock,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun AppThemePack.toThemeStyle(): KardoThemeStyle {
    return when (this) {
        AppThemePack.CLASSIC -> KardoThemeStyle.Classic
        AppThemePack.RETRO_RECEIPT -> KardoThemeStyle.RetroReceipt
        AppThemePack.POCKET_CONSOLE -> KardoThemeStyle.PocketConsole
        AppThemePack.MATCHA_PAPER -> KardoThemeStyle.MatchaPaper
        AppThemePack.CYBER_POP -> KardoThemeStyle.CyberPop
        AppThemePack.BERRY_SODA -> KardoThemeStyle.BerrySoda
    }
}

@StringRes
private fun AppThemePack.labelRes(): Int {
    return when (this) {
        AppThemePack.CLASSIC -> R.string.theme_pack_classic
        AppThemePack.RETRO_RECEIPT -> R.string.theme_pack_retro_receipt
        AppThemePack.POCKET_CONSOLE -> R.string.theme_pack_pocket_console
        AppThemePack.MATCHA_PAPER -> R.string.theme_pack_matcha_paper
        AppThemePack.CYBER_POP -> R.string.theme_pack_cyber_pop
        AppThemePack.BERRY_SODA -> R.string.theme_pack_berry_soda
    }
}

@DrawableRes
private fun AppIcon.previewDrawableRes(): Int {
    return when (this) {
        AppIcon.DEFAULT -> KardoAppIconPreviews.Default
        AppIcon.CHAMPAGNE -> KardoAppIconPreviews.Champagne
        AppIcon.MIDNIGHT -> KardoAppIconPreviews.Midnight
        AppIcon.NOIR_GOLD -> KardoAppIconPreviews.NoirGold
        AppIcon.PIXEL -> KardoAppIconPreviews.Pixel
        AppIcon.STEALTH -> KardoAppIconPreviews.Stealth
        AppIcon.SUPPORTER -> KardoAppIconPreviews.Supporter
    }
}

@StringRes
private fun AppIcon.labelRes(): Int {
    return when (this) {
        AppIcon.DEFAULT -> R.string.app_icon_default
        AppIcon.CHAMPAGNE -> R.string.app_icon_champagne
        AppIcon.MIDNIGHT -> R.string.app_icon_midnight
        AppIcon.NOIR_GOLD -> R.string.app_icon_noir_gold
        AppIcon.PIXEL -> R.string.app_icon_pixel
        AppIcon.STEALTH -> R.string.app_icon_stealth
        AppIcon.SUPPORTER -> R.string.app_icon_supporter
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

@Preview(name = "Settings Locked Light", showBackground = true)
@Composable
private fun SettingsLockedLightPreview() {
    KardoTheme(darkTheme = false) {
        SettingsScreen(
            state = SettingsState(
                isSupporter = false,
                localizedPrice = "NT$90",
                appVersionName = "1.0.4",
                isDebugBuild = true
            ),
            onAction = {}
        )
    }
}

@Preview(name = "Settings Unlocked Light", showBackground = true)
@Composable
private fun SettingsUnlockedLightPreview() {
    KardoTheme(darkTheme = false) {
        SettingsScreen(
            state = SettingsState(
                themeMode = ThemeMode.LIGHT,
                themePack = AppThemePack.CLASSIC,
                appIcon = AppIcon.CHAMPAGNE,
                isSupporter = true,
                showBrandPill = true,
                brandPillText = "MY CARD",
                appVersionName = "1.0.4",
                isDebugBuild = false
            ),
            onAction = {}
        )
    }
}

@Preview(name = "Settings Unlocked Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SettingsUnlockedDarkPreview() {
    KardoTheme(darkTheme = true) {
        SettingsScreen(
            state = SettingsState(
                themeMode = ThemeMode.DARK,
                themePack = AppThemePack.CYBER_POP,
                isSupporter = true,
                showBrandPill = true,
                brandPillText = "MY CARD",
                appVersionName = "1.0.4",
                isDebugBuild = false
            ),
            onAction = {}
        )
    }
}

@Preview(name = "Supporter Sheet Light", showBackground = true)
@Composable
private fun SupporterSheetLightPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            SupporterUnlockSheetContent(
                localizedPrice = "NT$90",
                purchaseState = SupporterPurchaseState.IDLE,
                supporterError = null,
                onPurchaseClick = {},
                onRestoreClick = {}
            )
        }
    }
}

@Preview(name = "Supporter Sheet Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SupporterSheetDarkPreview() {
    KardoTheme(darkTheme = true) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            SupporterUnlockSheetContent(
                localizedPrice = "NT$90",
                purchaseState = SupporterPurchaseState.IDLE,
                supporterError = null,
                onPurchaseClick = {},
                onRestoreClick = {}
            )
        }
    }
}

@Preview(name = "Developer Note Sheet Light", showBackground = true)
@Composable
private fun DeveloperNoteSheetLightPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            DeveloperNoteSheetContent(onDismissClick = {})
        }
    }
}

@Preview(name = "Developer Note Sheet Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun DeveloperNoteSheetDarkPreview() {
    KardoTheme(darkTheme = true) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            DeveloperNoteSheetContent(onDismissClick = {})
        }
    }
}

@Preview(name = "Backup Section Light", showBackground = true)
@Composable
private fun BarcodeBackupSectionLightPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfacePage) {
            Box(modifier = Modifier.padding(16.dp)) {
                BarcodeBackupSectionCard(
                    isBusy = false,
                    onExportClick = {},
                    onImportClick = {}
                )
            }
        }
    }
}

@Preview(name = "Backup Section Busy Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun BarcodeBackupSectionBusyDarkPreview() {
    KardoTheme(darkTheme = true) {
        Surface(color = KardoTheme.colors.surfacePage) {
            Box(modifier = Modifier.padding(16.dp)) {
                BarcodeBackupSectionCard(
                    isBusy = true,
                    onExportClick = {},
                    onImportClick = {}
                )
            }
        }
    }
}
