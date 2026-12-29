package com.example.game

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PantheonId {
    NATIVE_SKY,
    NORSE_TWILIGHT,
    OLYMPIAN_DAWN,
    COVENANT_CHOIR;

    companion object {
        fun fromRaw(raw: String): PantheonId =
            entries.firstOrNull { it.name == raw } ?: NATIVE_SKY
    }
}

enum class RunPhase {
    STORY,
    BATTLE,
    ENDING;

    companion object {
        fun fromRaw(raw: String): RunPhase =
            entries.firstOrNull { it.name == raw } ?: STORY
    }
}

enum class RunStatus {
    ACTIVE,
    VICTORY,
    DEFEAT;

    companion object {
        fun fromRaw(raw: String): RunStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class PathTag {
    LIGHT,
    SHADOW,
    SCRIPTURE,
    MAGIC,
    NEUTRAL;

    companion object {
        fun fromRaw(raw: String): PathTag =
            entries.firstOrNull { it.name == raw } ?: NEUTRAL
    }
}

enum class ChronicleEntryType {
    CHOICE,
    BATTLE_WIN,
    BATTLE_LOSS,
    ENDING;

    companion object {
        fun fromRaw(raw: String): ChronicleEntryType =
            entries.firstOrNull { it.name == raw } ?: CHOICE
    }
}

enum class EndingId {
    RADIANT_COVENANT,
    MERCY_IN_ASHES,
    TWILIGHT_EQUILIBRIUM,
    IRON_DOMINION,
    ECLIPSE_UNLEASHED;

    companion object {
        fun fromRaw(raw: String?): EndingId? =
            raw?.let { candidate -> entries.firstOrNull { it.name == candidate } }
    }
}

enum class EnemyIntentType {
    STRIKE,
    SHIELD,
    CURSE,
    HEAVY_WRATH,
}

enum class BattleActionType {
    SCRIPTURE,
    MAGIC,
    PANTHEON_RITE,
    REFOCUS,
}

@Keep
@IgnoreExtraProperties
data class GameRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pantheonId: String = PantheonId.NATIVE_SKY.name,
    val chapterIndex: Long = 0L,
    val nodeId: String = "ch1_intro",
    val phase: String = RunPhase.STORY.name,
    val worldFate: Long = 0L,
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val faith: Long = 50L,
    val maxFaith: Long = 50L,
    val mana: Long = 50L,
    val maxMana: Long = 50L,
    val scriptureBonus: Long = 0L,
    val magicBonus: Long = 0L,
    val battlesWon: Long = 0L,
    val battlesLost: Long = 0L,
    val scriptureUses: Long = 0L,
    val magicUses: Long = 0L,
    val goodChoices: Long = 0L,
    val darkChoices: Long = 0L,
    val status: String = RunStatus.ACTIVE.name,
    val endingId: String? = null,
    val lastChoiceSummary: String? = null,
    val enemyId: String? = null,
    val enemyHp: Long = 0L,
    val enemyShield: Long = 0L,
    val turnNumber: Long = 0L,
    val dilemmaUsed: Boolean = false,
    val signatureCooldown: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChronicleEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val runId: String = "",
    val pantheonId: String = PantheonId.NATIVE_SKY.name,
    val entryType: String = ChronicleEntryType.CHOICE.name,
    val chapterLabel: String = "",
    val title: String = "",
    val detail: String = "",
    val fateDelta: Long = 0L,
    val pathTag: String = PathTag.NEUTRAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class AlignmentOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val pathTag: PathTag,
    val fateValue: Int,
    val hpDelta: Int = 0,
    val faithDelta: Int = 0,
    val manaDelta: Int = 0,
    val scriptureBonusDelta: Int = 0,
    val magicBonusDelta: Int = 0,
)

data class PantheonDef(
    val id: PantheonId,
    val title: String,
    val subtitle: String,
    val figures: String,
    val originTag: String,
    val lore: String,
    val blessingName: String,
    val blessingSummary: String,
    val startingHp: Int,
    val startingFaith: Int,
    val startingMana: Int,
    val scriptureBonus: Int,
    val magicBonus: Int,
    val startingFate: Int,
    val riteName: String,
    val riteDescription: String,
    val scriptureQuote: String,
    val scriptureSpellName: String,
    val magicSpellName: String,
    val alignmentOptions: List<AlignmentOption>,
    @param:DrawableRes val artRes: Int,
)

data class StoryChoice(
    val id: String,
    val label: String,
    val sublabel: String,
    val pathTag: PathTag,
    val fateDelta: Int,
    val hpDelta: Int = 0,
    val faithDelta: Int = 0,
    val manaDelta: Int = 0,
    val scriptureBonusDelta: Int = 0,
    val magicBonusDelta: Int = 0,
    val outcomeText: String,
    val nextNodeId: String? = null,
    val nextEnemyId: String? = null,
)

data class StoryNode(
    val id: String,
    val chapterIndex: Int,
    val chapterLabel: String,
    val title: String,
    val location: String,
    val narrative: String,
    val scriptureEcho: String,
    @param:DrawableRes val artRes: Int,
    val choices: List<StoryChoice>,
)

data class EnemyIntent(
    val type: EnemyIntentType,
    val label: String,
    val value: Int,
    val flavor: String,
)

data class BattleDilemmaOption(
    val id: String,
    val label: String,
    val sublabel: String,
    val pathTag: PathTag,
    val fateDelta: Int,
    val enemyHpDelta: Int,
    val enemyShieldDelta: Int,
    val playerHpDelta: Int,
    val faithDelta: Int,
    val manaDelta: Int,
    val outcomeText: String,
)

data class BattleDilemma(
    val title: String,
    val prompt: String,
    val options: List<BattleDilemmaOption>,
)

data class EnemyDef(
    val id: String,
    val name: String,
    val title: String,
    val chapterIndex: Int,
    val chapterLabel: String,
    val realm: String,
    val maxHp: Int,
    val startingShield: Int,
    val isDemonic: Boolean,
    val weaknessHint: String,
    val introLine: String,
    val victoryLine: String,
    val defeatLine: String,
    val nextStoryNodeId: String?,
    @param:DrawableRes val artRes: Int,
    val intents: List<EnemyIntent>,
    val dilemma: BattleDilemma,
)

data class EndingDef(
    val id: EndingId,
    val title: String,
    val subtitle: String,
    val verdictTag: String,
    val description: String,
    val worldStateSummary: String,
    @param:DrawableRes val artRes: Int,
)

data class BattleLogLine(
    val id: Long,
    val speaker: String,
    val text: String,
    val tone: PathTag,
)
