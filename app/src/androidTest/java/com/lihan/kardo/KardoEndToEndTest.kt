package com.lihan.kardo

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class KardoEndToEndTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val database: KardoDatabase
        get() = GlobalContext.get().get()

    @Before
    fun setUp() = runBlocking(Dispatchers.IO) {
        database.clearAllTables()
    }

    @After
    fun tearDown() = runBlocking(Dispatchers.IO) {
        database.clearAllTables()
    }

    @Test
    fun createCarrierBarcode_displaysOnHomeAndOpensPreview() {
        val title = "手機條碼"
        val code = "/AB12345"

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            composeRule.onNodeWithTag(KardoTestTags.HOME_ADD_SLOT).performClick()
            waitForTag(KardoTestTags.LIST_ADD_FAB)

            composeRule.onNodeWithTag(KardoTestTags.LIST_ADD_FAB).performClick()
            waitForTag(KardoTestTags.CREATE_TITLE_FIELD)

            enterTextInField(KardoTestTags.CREATE_TITLE_FIELD, title)
            enterTextInField(KardoTestTags.CREATE_CODE_FIELD, code)
            composeRule.onNodeWithTag(KardoTestTags.CREATE_SAVE_BUTTON).performClick()

            waitForTag(KardoTestTags.listItem(code))

            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)
            composeRule.onNodeWithText(code).assertIsDisplayed()

            composeRule.onNodeWithTag(KardoTestTags.HOME_BARCODE_CARD).performClick()
            waitForTag(KardoTestTags.PREVIEW_BARCODE_CARD)
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onNodeWithText(code).assertIsDisplayed()
        }
    }

    @Test
    fun toggleBarcodeSelectionInList_syncsWithHome() {
        val code = "OP98210473"
        seedBarcode(
            id = "e2e-toggle",
            title = "7-ELEVEN",
            code = code,
            isSelectedForWidget = true
        )

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)

            composeRule.onNodeWithTag(KardoTestTags.HOME_ADD_SLOT).performClick()
            waitForTag(KardoTestTags.listCheckbox(code))

            clickCheckbox(KardoTestTags.listCheckbox(code))
            clickBackButton()
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            composeRule.onNodeWithTag(KardoTestTags.HOME_ADD_SLOT).performClick()
            waitForTag(KardoTestTags.listCheckbox(code))

            clickCheckbox(KardoTestTags.listCheckbox(code))
            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)
        }
    }

    @Test
    fun deepLinkToBarcode_opensPreviewDirectly() {
        val id = "e2e-deep-link"
        val title = "7-ELEVEN"
        val code = "OP98210473"
        seedBarcode(
            id = id,
            title = title,
            code = code,
            isSelectedForWidget = true
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("kardo://barcode/$id?boostBrightness=true")
        ).setClass(context, MainActivity::class.java)

        ActivityScenario.launch<MainActivity>(intent).use {
            waitForTag(KardoTestTags.PREVIEW_BARCODE_CARD)
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onNodeWithText(code).assertIsDisplayed()
        }
    }

    private fun seedBarcode(
        id: String,
        title: String,
        code: String,
        isSelectedForWidget: Boolean
    ) = runBlocking(Dispatchers.IO) {
        database.barcodeDao().upsert(
            BarcodeEntity(
                id = id,
                title = title,
                code = code,
                iconKey = BarcodeIconKey.SEVEN_ELEVEN.name,
                toneKey = BarcodeToneKey.YELLOW.name,
                isSelectedForWidget = isSelectedForWidget,
                createdAtEpochMillis = 1_700_000_000_000L
            )
        )
    }

    private fun enterTextInField(tag: String, text: String) {
        composeRule
            .onNode(hasAnyAncestor(hasTestTag(tag)) and hasSetTextAction())
            .performTextInput(text)
    }

    private fun clickCheckbox(tag: String) {
        composeRule
            .onNode(
                matcher = hasAnyAncestor(hasTestTag(tag)) and hasClickAction(),
                useUnmergedTree = true
            )
            .performClick()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MS) {
            composeRule
                .onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun clickBackButton() {
        val cdBack = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .getString(DesignSystemR.string.cd_back)
        composeRule.onNodeWithContentDescription(cdBack).performClick()
    }

    companion object {
        private const val WAIT_TIMEOUT_MS = 5_000L
    }
}
