package com.actiary.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.actiary.R
import com.actiary.data.appearance.UiStyle
import com.actiary.glass.GlassToggle
import com.actiary.theme.LocalP5Tokens
import com.actiary.theme.LocalThemeTokens
import com.actiary.theme.LocalUiStyle
import com.actiary.theme.asColor
import com.actiary.ui.record.NumberField

@Composable
internal fun DietSettingsScreen(
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    goal: Int?,
    onGoal: (Int?) -> Unit,
    onBack: () -> Unit,
) {
    val t = LocalThemeTokens.current
    val n = t.neutrals
    val isP5 = LocalUiStyle.current == UiStyle.PERSONA_5
    val p5 = LocalP5Tokens.current

    SettingsPageLayout(stringResource(R.string.settings_diet), onBack) {
        val enableLabel = stringResource(R.string.diet_enable)
        val toggleRowShape = if (isP5) RoundedCornerShape(2.dp) else RoundedCornerShape(16.dp)
        val toggleRowFill = if (isP5) {
            if (t.dark) p5.darkCard.asColor() else p5.lightCard.asColor()
        } else {
            n.surface.asColor()
        }
        val toggleRowBorder = if (isP5) {
            Modifier.border(2.dp, if (t.dark) p5.strokeLight.asColor() else p5.strokeDark.asColor(), toggleRowShape)
        } else {
            Modifier
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(toggleRowShape)
                .background(toggleRowFill, toggleRowShape)
                .then(toggleRowBorder)
                .padding(horizontal = 16.dp, vertical = 2.dp),
        ) {
            GlassToggle(
                checked = enabled,
                onCheckedChange = onEnabled,
                modifier = Modifier.fillMaxWidth(),
                label = enableLabel,
            ) {
                BasicText(
                    enableLabel,
                    style = TextStyle(
                        color = n.textPrimary.asColor(),
                        fontSize = 16.sp,
                        fontWeight = if (isP5) FontWeight.Bold else FontWeight.Normal,
                    ),
                )
            }
        }
        if (enabled) {
            var text by remember { mutableStateOf(goal?.toString().orEmpty()) }
            NumberField(
                label = stringResource(R.string.diet_daily_goal) + " (" + stringResource(R.string.diet_kcal_unit) + ")",
                value = text,
                modifier = Modifier.fillMaxWidth(),
                keyboard = KeyboardType.Number,
            ) { input ->
                text = input.filter(Char::isDigit).take(4)
                onGoal(text.toIntOrNull()?.takeIf { it in 1..9999 })
            }
        }
    }
}
