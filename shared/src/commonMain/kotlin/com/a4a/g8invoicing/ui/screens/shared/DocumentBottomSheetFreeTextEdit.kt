package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.free_text_edit_preserve_switch
import com.a4a.g8invoicing.shared.resources.free_text_edit_title_edit
import com.a4a.g8invoicing.shared.resources.free_text_edit_title_new
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.textBody
import org.jetbrains.compose.resources.stringResource

@Composable
fun DocumentBottomSheetFreeTextEdit(
    initial: FreeTextBlock?,
    onDismiss: () -> Unit,
    onValidate: (text: String, preserveOnNext: Boolean) -> Unit,
) {
    val isNew = initial == null
    var text by remember {
        mutableStateOf(TextFieldValue(initial?.text.orEmpty()))
    }
    var preserveOnNext by remember { mutableStateOf(initial?.preserveOnNext ?: true) }

    val title = stringResource(
        if (isNew) Res.string.free_text_edit_title_new
        else Res.string.free_text_edit_title_edit,
    )

    DocumentBottomSheetFormSimple(
        onClickCancel = onDismiss,
        onClickDone = { onValidate(text.text, preserveOnNext) },
        isDoneEnabled = text.text.isNotBlank(),
        bottomSheetTitle = title,
        content = {
            // Must sit inside the sheet content so it registers on the
            // ModalBottomSheet's Dialog window dispatcher (which consumes
            // back first). Hoisting it to the outer composable goes to the
            // Activity dispatcher and never fires while the sheet is open.
            PlatformBackHandler(onBack = onDismiss)
            Column {
                // Same multi-line editor shell as the footer (pied de page)
                // bottom sheet — half-height, scrollable, surfaceMuted outer
                // strip + surface inner box.
                DocumentBottomSheetLargeText(
                    text = text,
                    onValueChange = { text = it },
                )
                // Mode-sombre-styled switch card, flush with the text block.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.surfaceMuted)
                        .padding(start = 30.dp, end = 30.dp, bottom = 30.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppColors.surface, RoundedCornerShape(16.dp))
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.free_text_edit_preserve_switch),
                            modifier = Modifier.weight(1f).padding(end = 2.dp),
                            style = MaterialTheme.typography.textBody.copy(
                                color = AppColors.textPrimary,
                            ),
                        )
                        Box(
                            modifier = Modifier.requiredSize(width = 40.dp, height = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Switch(
                                checked = preserveOnNext,
                                onCheckedChange = { preserveOnNext = it },
                                modifier = Modifier.scale(0.7f),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AppColors.switchCheckedTrack,
                                    checkedBorderColor = Color.Transparent,
                                    uncheckedThumbColor = AppColors.switchUncheckedThumb,
                                    uncheckedTrackColor = AppColors.switchUncheckedTrack,
                                    uncheckedBorderColor = Color.Transparent,
                                ),
                            )
                        }
                    }
                }
            }
        },
        // ScreenElement is required by the shared sheet shell; it's forwarded
        // to onClickDone which we ignore here (we route through onValidate).
        screenElement = ScreenElement.DOCUMENT_PRODUCT,
    )
}

data class FreeTextBlock(
    val id: Int?,
    val text: String,
    val preserveOnNext: Boolean,
)
