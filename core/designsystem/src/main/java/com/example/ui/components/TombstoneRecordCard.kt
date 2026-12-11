package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.Character
import com.example.ui.components.decor.SealStamp
import com.example.ui.theme.WuxiaTheme

@Composable
fun TombstoneRecordCard(
    name: String,
    years: String,
    realmLabel: String,
    epitaph: String,
    avatarCharacter: Character?
) {
    val palette = WuxiaTheme.colors
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
        color = palette.elevated,
        shadowElevation = 0.dp,
        border = BorderStroke(0.8.dp, palette.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (avatarCharacter != null) {
                WuxiaAvatar(character = avatarCharacter, size = 50.dp, inkFadeProgress = 0.72f)
            } else {
                SealStamp(text = "碑", size = 40.dp, rotationDeg = -4f)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "$name · $years",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentGold
                )
                Text(
                    text = realmLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "\"$epitaph\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary
                )
            }
        }
    }
}
