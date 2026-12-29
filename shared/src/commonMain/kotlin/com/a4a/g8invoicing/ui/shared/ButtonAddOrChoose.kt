package com.a4a.g8invoicing.ui.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.ui.theme.AppColors

@Composable
fun ButtonAddOrChoose(
    onClickNew: () -> Unit,
    hasBorder: Boolean,
    isPickerButton: Boolean,
    buttonText: String,
    // Inner vertical padding around the label / icon. Controls button height.
    verticalContentPadding: Dp = 10.dp,
    // Optional label style override — null keeps the composition-local default.
    labelStyle: TextStyle? = null,
    // Trailing icon size (Material3 Icon defaults to 24.dp). Shrink for tighter
    // rows; the outer slot width stays fixed so the layout isn't disturbed.
    iconSize: Dp = 24.dp,
) {
    // Clickable sits AFTER background/border so the ripple is bounded to the
    // visible button rect — otherwise the outer padding would be click-eligible
    // and the ripple would overflow above / left / right of the button.
    var myModifier = Modifier
        .padding(
            start = 20.dp,
            end = 20.dp,
            top = 10.dp,
        )
        .fillMaxWidth()

    if (hasBorder) {
        myModifier = myModifier.then(
            Modifier.border(
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                shape = RoundedCornerShape(2.dp)
            )
        )
    }
    if (isPickerButton) {
        myModifier = myModifier.then(
            Modifier.background(
                AppColors.surfaceSubtle
            )
        )
    }
    myModifier = myModifier.clickable(onClick = onClickNew)

    Row(
        modifier = myModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = 20.dp,
                    top = verticalContentPadding,
                    bottom = verticalContentPadding,
                ),
            text = buttonText,
            style = labelStyle ?: androidx.compose.material3.LocalTextStyle.current,
        )
        if (isPickerButton)
            Icon(
                modifier = Modifier
                    .width(32.dp)
                    .padding(
                        end = 8.dp,
                        top = verticalContentPadding,
                        bottom = verticalContentPadding,
                    )
                    .size(iconSize),
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = "Choose existing"
            )
        else Icon(
                modifier = Modifier
                    .width(36.dp)
                    .padding(
                        end = 8.dp,
                        top = verticalContentPadding,
                        bottom = verticalContentPadding,
                    )
                    .size(iconSize),
                imageVector = Icons.Filled.Add,
                contentDescription = "Add new"
            )
    }
}
