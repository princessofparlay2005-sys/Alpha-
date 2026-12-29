package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.BattleActionType
import com.example.game.BattleDilemmaOption
import com.example.game.BattleEngine
import com.example.game.BattleLogLine
import com.example.game.EnemyIntentType
import com.example.game.GameContent
import com.example.game.GameRun
import com.example.game.PathTag
import com.example.ui.components.PathTagBadge
import com.example.ui.components.ResourceBar
import com.example.ui.components.SacredArtwork
import com.example.ui.components.WorldFateScaleBar

@Composable
fun BattleScreen(
    run: GameRun,
    battleLog: List<BattleLogLine>,
    showDilemmaModal: Boolean,
    victoryEnemyId: String?,
    defeatEnemyId: String?,
    onAction: (BattleActionType) -> Unit,
    onResolveDilemma: (BattleDilemmaOption) -> Unit,
    onContinueAfterVictory: () -> Unit,
    onOpenDefeatEnding: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val enemy = GameContent.enemyById(victoryEnemyId ?: defeatEnemyId ?: run.enemyId)
    val pantheon = GameContent.pantheonById(run.pantheonId)
    val intent = BattleEngine.currentIntent(enemy, run.turnNumber)

    val intentColor = when (intent.type) {
        EnemyIntentType.HEAVY_WRATH -> MaterialTheme.colorScheme.tertiary
        EnemyIntentType.SHIELD -> MaterialTheme.colorScheme.secondary
        EnemyIntentType.CURSE -> Color(0xFFC58AF9)
        EnemyIntentType.STRIKE -> MaterialTheme.colorScheme.primary
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
        ) {
            // Enemy Backdrop & Status Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.8f),
            ) {
                SacredArtwork(
                    drawableRes = enemy.artRes,
                    contentDescription = "${enemy.name} battleground",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x99121016),
                                    Color(0x66121016),
                                    Color(0xEE121016),
                                    Color(0xFF121016),
                                )
                            )
                        ),
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .testTag("battle_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Save and leave battle",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Telegraphed Intent Pill
                if (victoryEnemyId == null && defeatEnemyId == null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .border(1.dp, intentColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = when (intent.type) {
                                    EnemyIntentType.SHIELD -> Icons.Rounded.Shield
                                    EnemyIntentType.HEAVY_WRATH -> Icons.Rounded.Warning
                                    else -> Icons.Rounded.Gavel
                                },
                                contentDescription = "Enemy intent",
                                tint = intentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "NEXT: ${intent.label.uppercase()} (${intent.value})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = intentColor,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                text = "${enemy.chapterLabel.uppercase()} · ${enemy.realm.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = enemy.name,
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = enemy.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (run.enemyShield > 0L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                                    RoundedCornerShape(999.dp),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "Enemy shield",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${run.enemyShield} SHIELD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ResourceBar(
                        label = if (enemy.isDemonic) "SHADOW ESSENCE" else "GUARDIAN HEALTH",
                        current = run.enemyHp.toInt(),
                        max = enemy.maxHp,
                        accent = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            // Battle Chronicle Log
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                reverseLayout = true,
            ) {
                items(battleLog, key = { it.id }) { line ->
                    val lineBorder = when (line.tone) {
                        PathTag.SCRIPTURE, PathTag.LIGHT -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        PathTag.MAGIC -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        PathTag.SHADOW -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                        PathTag.NEUTRAL -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, lineBorder, MaterialTheme.shapes.medium),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = line.speaker.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = when (line.tone) {
                                    PathTag.SCRIPTURE, PathTag.LIGHT -> MaterialTheme.colorScheme.primary
                                    PathTag.MAGIC -> MaterialTheme.colorScheme.secondary
                                    PathTag.SHADOW -> MaterialTheme.colorScheme.tertiary
                                    PathTag.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }

            // Bottom Control Dock: Victory / Defeat / Action Deck
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    WorldFateScaleBar(worldFate = run.worldFate.toInt(), compact = true)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ResourceBar(
                            label = "VITALITY",
                            current = run.hp.toInt(),
                            max = run.maxHp.toInt(),
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        ResourceBar(
                            label = "GRACE",
                            current = run.faith.toInt(),
                            max = run.maxFaith.toInt(),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        ResourceBar(
                            label = "MANA",
                            current = run.mana.toInt(),
                            max = run.maxMana.toInt(),
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(visible = victoryEnemyId != null, enter = fadeIn()) {
                        Button(
                            onClick = onContinueAfterVictory,
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("battle_victory_continue_button"),
                        ) {
                            Text(
                                text = if (enemy.nextStoryNodeId != null) {
                                    "Victory! Advance to Next Chapter"
                                } else {
                                    "Witness the World's Verdict"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }

                    AnimatedVisibility(visible = defeatEnemyId != null, enter = fadeIn()) {
                        Button(
                            onClick = onOpenDefeatEnding,
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("battle_defeat_continue_button"),
                        ) {
                            Text(
                                text = "Fallen — See the World's Fate",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }

                    if (victoryEnemyId == null && defeatEnemyId == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BattleActionTile(
                                icon = Icons.Rounded.MenuBook,
                                title = "Scripture",
                                subtitle = if (run.faith >= 10) pantheon.scriptureSpellName else "Low Grace · Basic",
                                accent = MaterialTheme.colorScheme.primary,
                                enabled = true,
                                testTag = "action_scripture_button",
                                onClick = { onAction(BattleActionType.SCRIPTURE) },
                                modifier = Modifier.weight(1f),
                            )
                            BattleActionTile(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Magic",
                                subtitle = if (run.mana >= 12) pantheon.magicSpellName else "Low Mana · Basic",
                                accent = MaterialTheme.colorScheme.secondary,
                                enabled = true,
                                testTag = "action_magic_button",
                                onClick = { onAction(BattleActionType.MAGIC) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val riteReady = run.signatureCooldown <= 0L
                            BattleActionTile(
                                icon = Icons.Rounded.Bolt,
                                title = pantheon.riteName.split(" ").firstOrNull() ?: "Rite",
                                subtitle = if (riteReady) "Pantheon Rite Ready" else "Ready in ${run.signatureCooldown}t",
                                accent = Color(0xFFF3D48A),
                                enabled = riteReady,
                                testTag = "action_rite_button",
                                onClick = { onAction(BattleActionType.PANTHEON_RITE) },
                                modifier = Modifier.weight(1f),
                            )
                            BattleActionTile(
                                icon = Icons.Rounded.SelfImprovement,
                                title = "Refocus",
                                subtitle = "Ward · +22 Fuel",
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                enabled = true,
                                testTag = "action_refocus_button",
                                onClick = { onAction(BattleActionType.REFOCUS) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Mid-Battle Moral Dilemma Modal
        if (showDilemmaModal) {
            Dialog(onDismissRequest = { /* Must choose to continue battle */ }) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            MaterialTheme.shapes.extraLarge,
                        ),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "MID-BATTLE CROSSROADS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = enemy.dilemma.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = enemy.dilemma.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        enemy.dilemma.options.forEach { option ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .border(
                                        1.dp,
                                        if (option.fateDelta >= 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                                        MaterialTheme.shapes.medium,
                                    )
                                    .clickable { onResolveDilemma(option) }
                                    .testTag("dilemma_option_${option.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    PathTagBadge(pathTag = option.pathTag)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = option.sublabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (enabled) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(60.dp)
            .border(
                1.dp,
                if (enabled) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.medium,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    maxLines = 1,
                )
            }
        }
    }
}
