package com.lihan.kardo.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lihan.kardo.MainActivity
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BarcodeFlowE2eTest : KardoE2eTestBase() {

    @Test
    fun createCarrierBarcode_displaysOnHomeAndOpensPreview() {
        val title = "手機條碼"
        val code = "/AB12345"

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()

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
}
