package com.lihan.kardo.e2e

import android.content.Context
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.lihan.kardo.core.database.KardoDatabase
import com.lihan.kardo.core.database.entity.BarcodeEntity
import com.lihan.kardo.core.designsystem.R as DesignSystemR
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.koin.core.context.GlobalContext

abstract class KardoE2eTestBase {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    protected val database: KardoDatabase
        get() = GlobalContext.get().get()

    protected val targetContext: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    open fun setUp() = runBlocking(Dispatchers.IO) {
        database.clearAllTables()
    }

    @After
    open fun tearDown() = runBlocking(Dispatchers.IO) {
        database.clearAllTables()
    }

    protected fun seedBarcode(
        id: String,
        title: String,
        code: String,
        isSelectedForWidget: Boolean,
        iconKey: BarcodeIconKey = BarcodeIconKey.SEVEN_ELEVEN,
        toneKey: BarcodeToneKey = BarcodeToneKey.YELLOW,
        createdAtEpochMillis: Long = 1_700_000_000_000L
    ) = runBlocking(Dispatchers.IO) {
        database.barcodeDao().upsert(
            BarcodeEntity(
                id = id,
                title = title,
                code = code,
                iconKey = iconKey.name,
                toneKey = toneKey.name,
                isSelectedForWidget = isSelectedForWidget,
                createdAtEpochMillis = createdAtEpochMillis
            )
        )
    }

    protected fun enterTextInField(tag: String, text: String) {
        composeRule
            .onNode(hasAnyAncestor(hasTestTag(tag)) and hasSetTextAction())
            .performTextInput(text)
    }

    protected fun clickCheckbox(tag: String) {
        composeRule
            .onNode(
                matcher = hasAnyAncestor(hasTestTag(tag)) and hasClickAction(),
                useUnmergedTree = true
            )
            .performClick()
    }

    protected fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MS) {
            runCatching {
                composeRule
                    .onAllNodesWithTag(tag, useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }.getOrDefault(false)
        }
    }

    protected fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MS) {
            runCatching {
                composeRule
                    .onAllNodesWithText(text, useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }.getOrDefault(false)
        }
    }

    protected fun clickBackButton() {
        val cdBack = targetContext.getString(DesignSystemR.string.cd_back)
        composeRule.onNodeWithContentDescription(cdBack).performClick()
    }

    protected fun openSettingsFromHome() {
        composeRule.onNodeWithTag(KardoTestTags.HOME_SETTINGS_BUTTON).performClick()
        waitForTag(KardoTestTags.SETTINGS_BACKUP_EXPORT_BUTTON)
    }

    protected fun openListFromHome() {
        composeRule.onNodeWithTag(KardoTestTags.HOME_ADD_SLOT).performClick()
        waitForTag(KardoTestTags.LIST_ADD_FAB)
    }

    companion object {
        protected const val WAIT_TIMEOUT_MS = 10_000L
    }
}
