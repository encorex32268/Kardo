package com.lihan.kardo.e2e

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lihan.kardo.MainActivity
import com.lihan.kardo.feature.barcode.domain.model.BarcodeIconKey
import com.lihan.kardo.feature.barcode.domain.model.BarcodeToneKey
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import com.lihan.kardo.feature.barcode.presentation.R as PresentationR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BarcodeBackupE2eTest : KardoE2eTestBase() {

    private lateinit var backupTempDir: File

    @Before
    override fun setUp() {
        super.setUp()
        Intents.init()
        backupTempDir = File(targetContext.cacheDir, "e2e_backup").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    override fun tearDown() {
        try {
            Intents.release()
        } finally {
            if (::backupTempDir.isInitialized) {
                backupTempDir.deleteRecursively()
            }
            super.tearDown()
        }
    }

    @Test
    fun exportBackupFromSettings_thenClearAndImportFromSettings_restoresBarcodesToListAndHome() {
        val carrierCode = "/AB12345"
        val memberCode = "OP98210473"
        seedBarcode(
            id = "e2e-export-carrier",
            title = "手機條碼",
            code = carrierCode,
            isSelectedForWidget = true,
            iconKey = BarcodeIconKey.INVOICE,
            toneKey = BarcodeToneKey.CORAL,
            createdAtEpochMillis = 1_700_000_000_000L
        )
        seedBarcode(
            id = "e2e-export-member",
            title = "7-ELEVEN",
            code = memberCode,
            isSelectedForWidget = false,
            iconKey = BarcodeIconKey.SEVEN_ELEVEN,
            toneKey = BarcodeToneKey.YELLOW,
            createdAtEpochMillis = 1_700_000_001_000L
        )

        val exportFile = File(backupTempDir, "exported-backup.json")

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)

            openSettingsFromHome()
            stubCreateDocument(exportFile)
            clickBackupButton(KardoTestTags.SETTINGS_BACKUP_EXPORT_BUTTON)

            waitForText(targetContext.getString(PresentationR.string.backup_message_export_success, 2))
            assertTrue(exportFile.exists())
            val exportedJson = exportFile.readText(Charsets.UTF_8)
            assertTrue(exportedJson.contains("\"schemaVersion\""))
            assertTrue(exportedJson.contains(carrierCode))
            assertTrue(exportedJson.contains(memberCode))

            runBlocking(Dispatchers.IO) { database.clearAllTables() }

            clickBackButton()
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openSettingsFromHome()
            stubOpenDocument(exportFile)
            clickBackupButton(KardoTestTags.SETTINGS_BACKUP_IMPORT_BUTTON)

            waitForText(targetContext.getString(PresentationR.string.backup_message_import_success, 2))

            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)
            composeRule.onNodeWithText(carrierCode).assertIsDisplayed()

            openListFromHome()
            waitForTag(KardoTestTags.listItem(carrierCode))
            composeRule.onNodeWithTag(KardoTestTags.listItem(carrierCode)).assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.listItem(memberCode)).assertIsDisplayed()
        }
    }

    @Test
    fun importBackupFromEmptyListScreen_populatesListAndSyncsHome() {
        val code = "/XY98765"
        val backupFile = File(backupTempDir, "empty-list-import.json").apply {
            writeText(
                """
                {
                  "schemaVersion": 1,
                  "exportedAtEpochMillis": 1700000000000,
                  "barcodes": [
                    {
                      "id": "import-empty-1",
                      "title": "載具備份",
                      "code": "$code",
                      "iconKey": "INVOICE",
                      "toneKey": "MINT",
                      "isSelectedForWidget": true,
                      "createdAtEpochMillis": 1700000000000
                    }
                  ]
                }
                """.trimIndent(),
                Charsets.UTF_8
            )
        }
        stubOpenDocument(backupFile)

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openListFromHome()
            waitForTag(KardoTestTags.LIST_EMPTY_IMPORT_BUTTON)
            composeRule.onNodeWithTag(KardoTestTags.LIST_EMPTY_IMPORT_BUTTON).performClick()

            waitForTag(KardoTestTags.listItem(code))
            waitForText(targetContext.getString(PresentationR.string.backup_message_import_success, 1))

            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)
            composeRule.onNodeWithText(code).assertIsDisplayed()
        }
    }

    @Test
    fun importBackupInSettings_mergesNewSkipsDuplicatesAndInvalidWithoutOverwritingExisting() {
        val existingCode = "/AB12345"
        val newCode = "FM20485910"
        seedBarcode(
            id = "existing-1",
            title = "本地名稱",
            code = existingCode,
            isSelectedForWidget = true,
            iconKey = BarcodeIconKey.INVOICE,
            toneKey = BarcodeToneKey.CORAL
        )

        val mergeFile = File(backupTempDir, "merge-import.json").apply {
            writeText(
                """
                {
                  "schemaVersion": 1,
                  "exportedAtEpochMillis": 1700000000000,
                  "barcodes": [
                    {
                      "id": "dup-other-id",
                      "title": "備份覆蓋名稱",
                      "code": " /ab12345 ",
                      "iconKey": "INVOICE",
                      "toneKey": "SKY",
                      "isSelectedForWidget": false,
                      "createdAtEpochMillis": 1700000000000
                    },
                    {
                      "id": "new-1",
                      "title": "全家",
                      "code": "$newCode",
                      "iconKey": "FAMILY_MART",
                      "toneKey": "MINT",
                      "isSelectedForWidget": false,
                      "createdAtEpochMillis": 1700000001000
                    },
                    {
                      "id": "invalid-1",
                      "title": "",
                      "code": "BAD",
                      "iconKey": "INVOICE",
                      "toneKey": "YELLOW",
                      "isSelectedForWidget": false,
                      "createdAtEpochMillis": 1700000002000
                    }
                  ]
                }
                """.trimIndent(),
                Charsets.UTF_8
            )
        }
        stubOpenDocument(mergeFile)

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)

            openSettingsFromHome()
            clickBackupButton(KardoTestTags.SETTINGS_BACKUP_IMPORT_BUTTON)

            waitForText(
                targetContext.getString(
                    PresentationR.string.backup_message_import_success_with_all,
                    1,
                    1,
                    1
                )
            )

            clickBackButton()
            waitForTag(KardoTestTags.HOME_BARCODE_CARD)

            openListFromHome()
            waitForTag(KardoTestTags.listItem(existingCode))
            composeRule.onNodeWithTag(KardoTestTags.listItem(existingCode)).assertIsDisplayed()
            composeRule.onNodeWithTag(KardoTestTags.listItem(newCode)).assertIsDisplayed()
            composeRule.onNodeWithText("本地名稱").assertIsDisplayed()
            composeRule.onNodeWithText("備份覆蓋名稱").assertDoesNotExist()
        }
    }

    @Test
    fun exportWhenEmpty_andImportInvalidJson_showErrorMessagesWithoutChangingData() {
        val invalidFile = File(backupTempDir, "invalid.json").apply {
            writeText("{ not valid json", Charsets.UTF_8)
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)

            openSettingsFromHome()
            clickBackupButton(KardoTestTags.SETTINGS_BACKUP_EXPORT_BUTTON)
            waitForText(targetContext.getString(PresentationR.string.backup_error_empty_export))

            stubOpenDocument(invalidFile)
            clickBackupButton(KardoTestTags.SETTINGS_BACKUP_IMPORT_BUTTON)
            waitForText(targetContext.getString(PresentationR.string.backup_error_invalid_format))

            clickBackButton()
            waitForTag(KardoTestTags.HOME_EMPTY_BOX)
        }
    }

    private fun stubCreateDocument(targetFile: File) {
        Intents.intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(
            Instrumentation.ActivityResult(
                Activity.RESULT_OK,
                Intent().setData(Uri.fromFile(targetFile))
            )
        )
    }

    private fun stubOpenDocument(sourceFile: File) {
        Intents.intending(hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(
            Instrumentation.ActivityResult(
                Activity.RESULT_OK,
                Intent().setData(Uri.fromFile(sourceFile))
            )
        )
    }

    private fun clickBackupButton(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
    }
}
