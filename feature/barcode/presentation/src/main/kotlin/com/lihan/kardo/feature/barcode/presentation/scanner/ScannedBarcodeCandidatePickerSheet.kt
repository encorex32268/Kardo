package com.lihan.kardo.feature.barcode.presentation.scanner

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lihan.kardo.core.designsystem.component.KardoAutoDetectBadge
import com.lihan.kardo.core.designsystem.component.KardoCard
import com.lihan.kardo.core.designsystem.component.KardoCardVariant
import com.lihan.kardo.core.designsystem.theme.KardoTheme
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.R
import com.lihan.kardo.feature.barcode.presentation.mapper.toBadgeLabelRes

/**
 * 多條碼候選選擇 [ModalBottomSheet]，供 `CreateEditScreen` 與 `KardoListScreen` 共用。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannedBarcodeCandidatePickerSheet(
    candidates: List<ScannedBarcodeCandidate>,
    onSelect: (ScannedBarcodeCandidate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCanvas,
        modifier = modifier
    ) {
        ScannedBarcodeCandidatePickerContent(
            candidates = candidates,
            onSelect = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
        )
    }
}

@Composable
internal fun ScannedBarcodeCandidatePickerContent(
    candidates: List<ScannedBarcodeCandidate>,
    onSelect: (ScannedBarcodeCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KardoTheme.colors
    val spacing = KardoTheme.spacing
    val typography = KardoTheme.typography

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.scan_candidate_picker_title),
            style = typography.sectionTitle,
            color = colors.textPrimary
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            contentPadding = PaddingValues(top = spacing.lg, bottom = spacing.xxxl)
        ) {
            items(
                items = candidates,
                key = { "${it.format.name}:${it.rawValue}" },
                contentType = { "barcode_candidate" }
            ) { candidate ->
                KardoCard(
                    variant = KardoCardVariant.ListItem,
                    onClick = { onSelect(candidate) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = candidate.rawValue,
                            style = typography.inputMono,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        KardoAutoDetectBadge(
                            label = stringResource(candidate.format.toBadgeLabelRes())
                        )
                    }
                }
            }
        }
    }
}

private val SampleCandidates = listOf(
    ScannedBarcodeCandidate("/7K9P2M8", BarcodeFormat.CODE_39),
    ScannedBarcodeCandidate("4710088431233", BarcodeFormat.EAN_13),
    ScannedBarcodeCandidate("OP98210473", BarcodeFormat.CODE_128)
)

@Preview(name = "Candidate Sheet Light", showBackground = true)
@Composable
private fun ScannedBarcodeCandidatePickerLightPreview() {
    KardoTheme(darkTheme = false) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            ScannedBarcodeCandidatePickerContent(
                candidates = SampleCandidates,
                onSelect = {},
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    }
}

@Preview(name = "Candidate Sheet Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ScannedBarcodeCandidatePickerDarkPreview() {
    KardoTheme(darkTheme = true) {
        Surface(color = KardoTheme.colors.surfaceCanvas) {
            ScannedBarcodeCandidatePickerContent(
                candidates = SampleCandidates,
                onSelect = {},
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
    }
}
