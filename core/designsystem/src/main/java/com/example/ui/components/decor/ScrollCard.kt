package com.example.ui.components.decor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ScrollRollerWood
import com.example.ui.theme.WuxiaTheme

@Composable
fun ScrollCard(
    modifier: Modifier = Modifier,
    accentColor: Color = WuxiaTheme.colors.accentGold,
    backgroundColor: Color = WuxiaTheme.colors.surface,
    showCorners: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScrollRollerBar(accentColor = accentColor)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            shape = RoundedCornerShape(2.dp),
            color = backgroundColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.35f))
        ) {
            if (showCorners) {
                CornerOrnament(
                    color = accentColor.copy(alpha = 0.72f),
                    bracketSize = 13.dp,
                    inset = 6.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        content = content
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content
                )
            }
        }
        ScrollRollerBar(accentColor = accentColor)
    }
}

@Composable
private fun ScrollRollerBar(accentColor: Color) {
    val colors = WuxiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(9.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.55f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .background(
                    Brush.verticalGradient(
                        if (colors.isDark) {
                            listOf(colors.elevated, ScrollRollerWood, colors.elevated)
                        } else {
                            listOf(colors.elevated, ScrollRollerWood.copy(alpha = 0.38f), colors.elevated)
                        }
                    )
                )
                .border(0.5.dp, accentColor.copy(alpha = 0.30f))
        )
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(9.dp)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.55f))
                    )
                )
        )
    }
}
