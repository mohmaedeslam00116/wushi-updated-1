package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.model.Realm
import com.example.ui.theme.WuxiaTheme
import com.example.ui.theme.auraColor

/**
 * Zero-shadow luminance card with 0.5dp antique gold hairline border (30% alpha).
 * Palette-aware for both Dark Ink and Light Xuan-Paper previews.
 */
@Composable
fun WuxiaSurfaceCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = WuxiaTheme.colors
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (elevated) palette.elevated else palette.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(0.5.dp, borderColor ?: palette.hairline),
        content = content
    )
}

@Composable
fun RealmAuraPill(
    realm: Realm,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = WuxiaTheme.colors
    val aura = realm.auraColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = aura.copy(alpha = if (palette.isDark) 0.14f else 0.18f),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(0.5.dp, aura.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(aura)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (palette.isDark) aura else palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AgeUpButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    WuxiaButton(
        onClick = onClick,
        text = stringResource(R.string.age_up_button),
        variant = WuxiaButtonVariant.Primary,
        enabled = enabled,
        showDisabledSeal = !enabled,
        icon = Icons.Default.Spa,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("age_up_button")
    )
}

fun statIconForKey(key: String): ImageVector = when (key) {
    "qi" -> Icons.Default.Bolt
    "health" -> Icons.Default.Favorite
    "smarts" -> Icons.Default.Psychology
    "looks" -> Icons.Default.AutoAwesome
    else -> Icons.Default.Shield
}
