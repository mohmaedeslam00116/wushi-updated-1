package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.NpcRelationship
import com.example.data.model.RelationshipType
import com.example.ui.theme.DarkWuxiaPalette
import com.example.ui.theme.LooksPlum
import com.example.ui.theme.WuxiaPalette

/**
 * Projects an NpcRelationship into a deterministic Character so the pure Compose Canvas
 * WuxiaAvatar renders each NPC consistently across cards, constellation nodes, and detail pages.
 */
@Composable
fun NpcAvatar(
    npc: NpcRelationship,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val projected = remember(npc.npcId, npc.name, npc.gender, npc.age, npc.cultivationRealm, npc.sectId, npc.traits) {
        Character(
            id = npc.npcId,
            name = npc.name,
            gender = npc.gender,
            birthYear = 1120 - npc.age,
            currentAge = npc.age,
            seed = npc.npcId.hashCode().toLong() * 6364136223846793005L + npc.name.hashCode().toLong(),
            traits = npc.traits,
            cultivation = Cultivation(realm = npc.cultivationRealm),
            sectId = npc.sectId,
            isAlive = npc.isAlive
        )
    }
    WuxiaAvatar(
        character = projected,
        size = size,
        inkFadeProgress = if (npc.isAlive) 0f else 0.72f,
        modifier = modifier
    )
}

fun relationshipTypeColor(
    type: RelationshipType,
    palette: WuxiaPalette = DarkWuxiaPalette
): Color {
    val lightSafePlum = if (palette.isDark) LooksPlum else Color(0xFF6B3AA8)
    val lightSafeCyan = if (palette.isDark) Color(0xFF4FB0C6) else Color(0xFF0E6478)
    return when (type) {
        RelationshipType.SPOUSE, RelationshipType.LOVER -> lightSafePlum
        RelationshipType.FAMILY, RelationshipType.PARENT, RelationshipType.SIBLING, RelationshipType.CHILD -> palette.accentGold
        RelationshipType.MASTER, RelationshipType.DISCIPLE -> palette.positiveText
        RelationshipType.FRIEND, RelationshipType.ACQUAINTANCE -> lightSafeCyan
        RelationshipType.RIVAL -> palette.warningText
        RelationshipType.ENEMY -> palette.dangerText
    }
}
