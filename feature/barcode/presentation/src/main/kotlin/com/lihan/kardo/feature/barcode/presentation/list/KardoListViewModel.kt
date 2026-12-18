package com.lihan.kardo.feature.barcode.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lihan.kardo.core.domain.SubscriptionRepository
import com.lihan.kardo.feature.barcode.domain.BarcodeRepository
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardIcon
import com.lihan.kardo.feature.barcode.presentation.mapper.toCardTone
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KardoListViewModel(
    private val barcodeRepository: BarcodeRepository,
    private val subscriptionRepository: SubscriptionRepository
) : ViewModel() {

    private val _events = Channel<KardoListEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state = combine(
        barcodeRepository.observeAllBarcodes(),
        subscriptionRepository.observePlan()
    ) { items, plan ->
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
            maxSelectedCount = plan.maxSelectedBarcodes,
            isLoading = false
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
                    if (action.isSelected) {
                        val plan = subscriptionRepository.observePlan().first()
                        val selectedItems = barcodeRepository.observeSelectedBarcodes().first()
                        if (selectedItems.none { it.id == action.id } &&
                            !plan.canSelectMore(selectedItems.size)
                        ) {
                            return@launch
                        }
                    }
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
        }
    }
}
