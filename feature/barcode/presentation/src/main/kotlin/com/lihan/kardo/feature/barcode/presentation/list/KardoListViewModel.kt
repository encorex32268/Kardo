package com.lihan.kardo.feature.barcode.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.core.domain.SubscriptionRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeBackupRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeRepository
import com.lihan.kardo.feature.barcode.presentation.backup.BarcodeBackupUiMessageMapper
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardIcon
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardTone
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KardoListViewModel(
    private val barcodeRepository: BarcodeRepository,
    subscriptionRepository: SubscriptionRepository,
    private val barcodeBackupRepository: BarcodeBackupRepository
) : ViewModel() {

    private val isImportingBackup = MutableStateFlow(false)
    private val _events = Channel<KardoListEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state = combine(
        barcodeRepository.observeAllBarcodes(),
        subscriptionRepository.observePlan(),
        isImportingBackup
    ) { items, _, isImporting ->
        KardoListState(
            items = items.map { item ->
                KardoListItemUi(
                    id = item.id,
                    title = item.title,
                    code = item.code,
                    icon = item.icon.toCardIcon(),
                    tone = item.tone.toCardTone(),
                    isSelectedForWidget = item.isSelectedForWidget
                )
            },
            maxSelectedCount = null,
            isLoading = false,
            isImportingBackup = isImporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KardoListState()
    )

    fun onAction(action: KardoListAction) {
        when (action) {
            is KardoListAction.OnToggleSelected -> {
                viewModelScope.launch {
                    barcodeRepository.setSelectedForWidget(
                        id = action.id,
                        isSelected = action.isSelected
                    )
                }
            }

            is KardoListAction.OnItemClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateToEdit(action.id))
                }
            }

            KardoListAction.OnAddClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateToCreate)
                }
            }

            KardoListAction.OnBackClick -> {
                viewModelScope.launch {
                    _events.send(KardoListEvent.NavigateBack)
                }
            }

            KardoListAction.OnImportBackupClick -> {
                if (isImportingBackup.value) return
                isImportingBackup.value = true
                viewModelScope.launch {
                    _events.send(KardoListEvent.LaunchImportDocument)
                }
            }

            is KardoListAction.OnImportContentLoaded -> {
                viewModelScope.launch {
                    val message = when (val result = barcodeBackupRepository.importBarcodes(action.rawJson)) {
                        is Result.Success -> BarcodeBackupUiMessageMapper.formatImportSummary(result.data)
                        is Result.Error -> BarcodeBackupUiMessageMapper.formatError(result.error)
                    }
                    isImportingBackup.value = false
                    _events.send(KardoListEvent.ShowMessage(message))
                }
            }

            KardoListAction.OnImportCancelled -> {
                isImportingBackup.value = false
            }

            is KardoListAction.OnImportIoError -> {
                isImportingBackup.value = false
                viewModelScope.launch {
                    _events.send(
                        KardoListEvent.ShowMessage(
                            BarcodeBackupUiMessageMapper.formatError(action.error)
                        )
                    )
                }
            }
        }
    }
}
