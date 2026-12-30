package com.lihan.kardo.e2e

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lihan.kardo.MainActivity
import com.lihan.kardo.core.domain.Result
import com.lihan.kardo.feature.barcode.domain.model.BarcodeFormat
import com.lihan.kardo.feature.barcode.domain.model.BarcodeScanError
import com.lihan.kardo.feature.barcode.domain.model.ScannedBarcodeCandidate
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import com.lihan.kardo.feature.barcode.presentation.R as PresentationR
import com.lihan.kardo.feature.barcode.presentation.scanner.BarcodeImageDecoder
import com.lihan.kardo.feature.barcode.presentation.scanner.MlKitBarcodeImageDecoder
import org.hamcrest.Matchers.anyOf
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class BarcodeScanAndImportE2eTest : KardoE2eTestBase() {

    private lateinit var fakeDecoder: FakeE2eBarcodeImageDecoder

    @Before
    override fun setUp() {
        super.setUp()
        Intents.init()
        fakeDecoder = FakeE2eBarcodeImageDecoder()
        GlobalContext.get().loadModules(
            listOf(module { single<BarcodeImageDecoder> { fakeDecoder } }),
            allowOverride = true
        )
    }

    @After
    override fun tearDown() {
        try {
            GlobalContext.get().loadModules(
                listOf(module { single<BarcodeImageDecoder> { MlKitBarcodeImageDecoder(targetContext) } }),
                allowOverride = true
            )
            Intents.release()
        } finally {
            super.tearDown()
        }
    }

    @Test
    fun importSingleEan13ImageFromList_prefillsCreateEditWithEan13BadgeAndSaves() {
        val ean13Code = "4710088431233"
        val title = "超市會員卡"
        val ean13Badge = targetContext.getString(PresentationR.string.badge_member_ean13)
        fakeDecoder.nextResult = Result.Success(
            listOf(ScannedBarcodeCandidate(ean13Code, BarcodeFormat.EAN_13))
        )
        stubPickVisualMedia()

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()
            composeRule.onNodeWithTag(KardoTestTags.LIST_SCAN_FAB).assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.LIST_IMPORT_IMAGE_FAB).assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.LIST_IMPORT_IMAGE_FAB).performClick()

            waitForTag(KardoTestTags.CREATE_TITLE_FIELD)
            waitForText(ean13Badge)
            composeRule.onNodeWithTag(KardoTestTags.CREATE_AUTO_DETECT_BADGE).assertIsDisplayed()
            composeRule.onAllNodesWithText(ean13Code).onFirst().assertIsDisplayed()

            enterTextInField(KardoTestTags.CREATE_TITLE_FIELD, title)
            Espresso.closeSoftKeyboard()
            composeRule.onNodeWithTag(KardoTestTags.CREATE_SAVE_BUTTON).performClick()

            waitForTag(KardoTestTags.listItem(ean13Code))
            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)
            composeRule.onNodeWithText(ean13Code).assertIsDisplayed()
        }
    }

    @Test
    fun importMultipleBarcodesImageFromList_showsCandidatePickerSheetAndPrefillsSelected() {
        val carrierCode = "/7K9P2M8"
        val ean13Code = "4710088431233"
        val pickerTitle = targetContext.getString(PresentationR.string.scan_candidate_picker_title)
        val ean13Badge = targetContext.getString(PresentationR.string.badge_member_ean13)
        fakeDecoder.nextResult = Result.Success(
            listOf(
                ScannedBarcodeCandidate(carrierCode, BarcodeFormat.CODE_39),
                ScannedBarcodeCandidate(ean13Code, BarcodeFormat.EAN_13)
            )
        )
        stubPickVisualMedia()

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()
            composeRule.onNodeWithTag(KardoTestTags.LIST_IMPORT_IMAGE_FAB).performClick()

            waitForText(pickerTitle)
            composeRule.onNodeWithText(carrierCode).assertIsDisplayed()
            composeRule.onNodeWithText(ean13Code).assertIsDisplayed()
            composeRule.onNodeWithText(ean13Code).performClick()

            waitForTag(KardoTestTags.CREATE_TITLE_FIELD)
            waitForText(ean13Badge)
            composeRule.onAllNodesWithText(ean13Code).onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun importImageInCreateEditWhenCodeExists_showsOverwriteDialogAndConfirmReplacesCode() {
        val title = "原卡片"
        val existingCode = "OP98210473"
        val scannedEan13 = "4710088431233"
        val overwriteTitle = targetContext.getString(PresentationR.string.overwrite_dialog_title)
        val overwriteConfirm = targetContext.getString(PresentationR.string.overwrite_dialog_confirm)
        val ean13Badge = targetContext.getString(PresentationR.string.badge_member_ean13)
        fakeDecoder.nextResult = Result.Success(
            listOf(ScannedBarcodeCandidate(scannedEan13, BarcodeFormat.EAN_13))
        )
        stubPickVisualMedia()

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()
            composeRule.onNodeWithTag(KardoTestTags.LIST_ADD_FAB).performClick()
            waitForTag(KardoTestTags.CREATE_TITLE_FIELD)

            enterTextInField(KardoTestTags.CREATE_TITLE_FIELD, title)
            enterTextInField(KardoTestTags.CREATE_CODE_FIELD, existingCode)
            Espresso.closeSoftKeyboard()

            composeRule.onNodeWithTag(KardoTestTags.CREATE_SCAN_BUTTON).assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.CREATE_IMPORT_IMAGE_BUTTON)
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()

            waitForText(overwriteTitle)
            composeRule.onNodeWithText(overwriteConfirm).performClick()

            waitForText(ean13Badge)
            composeRule.onAllNodesWithText(title).onFirst().assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.CREATE_SAVE_BUTTON).performClick()

            waitForTag(KardoTestTags.listItem(scannedEan13))
        }
    }

    @Test
    fun importImageWithNoSupportedBarcode_showsErrorSnackbar() {
        val errorMessage = targetContext.getString(PresentationR.string.scan_error_no_supported_barcode)
        fakeDecoder.nextResult = Result.Error(BarcodeScanError.NO_SUPPORTED_BARCODE_FOUND)
        stubPickVisualMedia()

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()
            composeRule.onNodeWithTag(KardoTestTags.LIST_IMPORT_IMAGE_FAB).performClick()

            waitForText(errorMessage)
        }
    }

    private fun stubPickVisualMedia(
        uriString: String = "content://com.lihan.kardo.test/sample.png"
    ) {
        Intents.intending(
            anyOf(
                hasAction(MediaStore.ACTION_PICK_IMAGES),
                hasAction(ActivityResultContracts.PickVisualMedia.ACTION_SYSTEM_FALLBACK_PICK_IMAGES),
                hasAction(Intent.ACTION_OPEN_DOCUMENT)
            )
        ).respondWith(
            Instrumentation.ActivityResult(
                Activity.RESULT_OK,
                Intent().setData(Uri.parse(uriString))
            )
        )
    }

    private class FakeE2eBarcodeImageDecoder : BarcodeImageDecoder {
        var nextResult: Result<List<ScannedBarcodeCandidate>, BarcodeScanError> =
            Result.Success(emptyList())

        override suspend fun decode(
            uriString: String
        ): Result<List<ScannedBarcodeCandidate>, BarcodeScanError> = nextResult
    }
}
