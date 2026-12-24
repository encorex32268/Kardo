package com.lihan.kardo.e2e

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lihan.kardo.MainActivity
import com.lihan.kardo.feature.barcode.presentation.KardoTestTags
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeepLinkE2eTest : KardoE2eTestBase() {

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

        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("kardo://barcode/$id?boostBrightness=true")
        ).setClass(targetContext, MainActivity::class.java)

        ActivityScenario.launch<MainActivity>(intent).use {
            waitForTag(KardoTestTags.PREVIEW_BARCODE_CARD)
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onNodeWithText(code).assertIsDisplayed()
        }
    }
}
