package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.ui.shared.SettingsPrimaryButton
import com.a4a.g8invoicing.ui.shared.animations.BatSmilingEyes
import com.a4a.g8invoicing.ui.shared.animations.LottieMascotHalo

/**
 * Shared "no documents yet" placeholder. Mascot blinks on tap, nothing
 * else — the previous advice-text crossfade was removed per product
 * decision so only the mascot + a primary CTA remain.
 */
@Composable
fun EmptyListMascot(buttonLabel: String, onCreate: () -> Unit) {
    val iterations = remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 60.dp, start = 40.dp, end = 40.dp, bottom = 40.dp)
            .fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LottieMascotHalo(
            modifier = Modifier
                .size(320.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) {
                    iterations.intValue += 1
                },
        ) {
            BatSmilingEyes(
                modifier = Modifier
                    .width(110.dp)
                    .height(110.dp),
                iterations = iterations.intValue,
            )
        }
        // Negative offset pulls the button into the mascot's halo whitespace
        // (BatSmilingEyes is 110dp centred in a 320dp halo, so ~90dp below
        // the bat is empty halo). Visually anchors the CTA to the mascot
        // rather than floating under the scroll area.
        SettingsPrimaryButton(
            text = buttonLabel,
            onClick = onCreate,
            modifier = Modifier.offset(y = (-90).dp),
        )
    }
}
