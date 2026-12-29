package com.example.game

import kotlin.math.max
import kotlin.math.min

data class BattleStepResult(
    val updatedRun: GameRun,
    val logLines: List<BattleLogLine>,
    val triggeredDilemma: Boolean = false,
    val wonBattle: Boolean = false,
    val lostBattle: Boolean = false,
)

object BattleEngine {

    private val scriptureLinesLight = listOf(
        "\"Rise, light of the morning, and scatter the pride of dusk.\"",
        "\"Justice rolls like living water across the thirsty stone.\"",
        "\"No shadow forged below may unmake a promise spoken in mercy.\"",
        "\"Hold fast to truth; the trembling bridge cannot swallow grace.\"",
    )

    private val scriptureLinesShadow = listOf(
        "\"By iron decree, let the silent skies bend to my command.\"",
        "\"I speak the harsher psalm: fear shall answer fear until dawn kneels.\"",
        "\"Let broken crowns melt into the weight of my verdict.\"",
    )

    fun currentIntent(enemy: EnemyDef, turnNumber: Long): EnemyIntent {
        val index = ((turnNumber.coerceAtLeast(0L)) % enemy.intents.size).toInt()
        return enemy.intents[index]
    }

    fun startBattleRun(run: GameRun, enemyId: String): GameRun {
        val enemy = GameContent.enemyById(enemyId)
        return run.copy(
            chapterIndex = enemy.chapterIndex.toLong(),
            nodeId = "battle_${enemy.id}",
            phase = RunPhase.BATTLE.name,
            enemyId = enemy.id,
            enemyHp = enemy.maxHp.toLong(),
            enemyShield = enemy.startingShield.toLong(),
            turnNumber = 0L,
            dilemmaUsed = false,
            signatureCooldown = 0L,
        )
    }

    fun resolvePlayerAction(
        run: GameRun,
        action: BattleActionType,
        nextLogId: () -> Long,
    ): BattleStepResult {
        val enemy = GameContent.enemyById(run.enemyId)
        val pantheon = GameContent.pantheonById(run.pantheonId)
        val intent = currentIntent(enemy, run.turnNumber)
        val logs = mutableListOf<BattleLogLine>()

        var hp = run.hp.toInt()
        val maxHp = run.maxHp.toInt()
        var faith = run.faith.toInt()
        val maxFaith = run.maxFaith.toInt()
        var mana = run.mana.toInt()
        val maxMana = run.maxMana.toInt()
        var enemyHp = run.enemyHp.toInt()
        var enemyShield = run.enemyShield.toInt()
        var scriptureUses = run.scriptureUses.toInt()
        var magicUses = run.magicUses.toInt()
        var fate = run.worldFate.toInt()
        var cooldown = max(0, run.signatureCooldown.toInt() - 1)
        var guarding = false

        when (action) {
            BattleActionType.SCRIPTURE -> {
                val cost = 10
                val hasFuel = faith >= cost
                val rawDmg = (if (hasFuel) 15 else 9) + run.scriptureBonus.toInt() +
                    (if (enemy.isDemonic) 7 else 0) +
                    (if (intent.type == EnemyIntentType.CURSE) 5 else 0)
                if (hasFuel) faith -= cost else faith = min(maxFaith, faith + 4)
                scriptureUses += 1

                val quote = if (fate >= -5) {
                    scriptureLinesLight[(run.turnNumber.toInt() + scriptureUses) % scriptureLinesLight.size]
                } else {
                    scriptureLinesShadow[(run.turnNumber.toInt() + scriptureUses) % scriptureLinesShadow.size]
                }

                // Scripture passes half through physical shields & restores small vitality when aligned light
                val shieldAbsorb = min(enemyShield, rawDmg / 3)
                enemyShield = max(0, enemyShield - shieldAbsorb)
                val hpDamage = max(1, rawDmg - shieldAbsorb)
                enemyHp = max(0, enemyHp - hpDamage)
                val heal = if (hasFuel && fate >= 0) 6 else if (hasFuel) 3 else 0
                if (heal > 0) hp = min(maxHp, hp + heal)
                if (enemy.isDemonic) fate = (fate + 1).coerceIn(-100, 100)

                val bonusNote = if (enemy.isDemonic) " (radiant bonus vs shadow!)" else ""
                val healNote = if (heal > 0) " Restored $heal Vitality." else ""
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = "Scripture",
                    text = "$quote Dealt $hpDamage radiant damage$bonusNote$healNote",
                    tone = PathTag.SCRIPTURE,
                )
            }

            BattleActionType.MAGIC -> {
                val cost = 12
                val hasFuel = mana >= cost
                val rawDmg = (if (hasFuel) 18 else 10) + run.magicBonus.toInt() +
                    (if (enemyShield > 0) 8 else 0)
                if (hasFuel) mana -= cost else mana = min(maxMana, mana + 5)
                magicUses += 1

                // Magic shreds Egyptian shields heavily
                val shieldDamage = min(enemyShield, if (hasFuel) rawDmg + 6 else rawDmg)
                enemyShield = max(0, enemyShield - shieldDamage)
                val hpDamage = max(1, rawDmg - shieldDamage / 2)
                enemyHp = max(0, enemyHp - hpDamage)

                val note = if (shieldDamage > 0) " Shattered $shieldDamage shield & dealt $hpDamage damage!" else " Dealt $hpDamage arcane damage!"
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = pantheon.magicSpellName,
                    text = "Arcane energy rips across ${enemy.realm}.$note",
                    tone = PathTag.MAGIC,
                )
            }

            BattleActionType.PANTHEON_RITE -> {
                if (run.signatureCooldown > 0L) {
                    return BattleStepResult(
                        updatedRun = run,
                        logLines = listOf(
                            BattleLogLine(
                                id = nextLogId(),
                                speaker = "Sanctum",
                                text = "${pantheon.riteName} recharges in ${run.signatureCooldown} turn(s).",
                                tone = PathTag.NEUTRAL,
                            )
                        ),
                    )
                }
                val bonus = max(run.scriptureBonus.toInt(), run.magicBonus.toInt())
                val rawDmg = 26 + bonus + (if (enemy.isDemonic) 5 else 0)
                val shieldBreak = min(enemyShield, 16)
                enemyShield = max(0, enemyShield - shieldBreak)
                enemyHp = max(0, enemyHp - rawDmg)
                hp = min(maxHp, hp + 10)
                faith = min(maxFaith, faith + 6)
                mana = min(maxMana, mana + 6)
                cooldown = 3
                scriptureUses += 1
                magicUses += 1

                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = pantheon.riteName,
                    text = "${pantheon.title} answers your call! Broke $shieldBreak shield, dealt $rawDmg mythic damage, and restored 10 Vitality.",
                    tone = PathTag.LIGHT,
                )
            }

            BattleActionType.REFOCUS -> {
                guarding = true
                faith = min(maxFaith, faith + 22)
                mana = min(maxMana, mana + 22)
                hp = min(maxHp, hp + 8)
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = "Meditation",
                    text = "You steady the scales—guarding incoming blows while restoring +22 Grace, +22 Mana, and +8 Vitality.",
                    tone = PathTag.NEUTRAL,
                )
            }
        }

        // Check if battle ended by player strike
        if (enemyHp <= 0) {
            val wonRun = run.copy(
                hp = hp.toLong(),
                faith = faith.toLong(),
                mana = mana.toLong(),
                worldFate = fate.toLong(),
                enemyHp = 0L,
                enemyShield = 0L,
                scriptureUses = scriptureUses.toLong(),
                magicUses = magicUses.toLong(),
                battlesWon = run.battlesWon + 1L,
                signatureCooldown = 0L,
                turnNumber = run.turnNumber + 1L,
            )
            logs += BattleLogLine(
                id = nextLogId(),
                speaker = enemy.name,
                text = enemy.victoryLine,
                tone = PathTag.LIGHT,
            )
            return BattleStepResult(updatedRun = wonRun, logLines = logs, wonBattle = true)
        }

        // Check mid-battle moral dilemma at <= 55% HP
        val dilemmaNow = !run.dilemmaUsed && enemyHp <= (enemy.maxHp * 0.55f).toInt()
        if (dilemmaNow) {
            val pausedRun = run.copy(
                hp = hp.toLong(),
                faith = faith.toLong(),
                mana = mana.toLong(),
                worldFate = fate.toLong(),
                enemyHp = enemyHp.toLong(),
                enemyShield = enemyShield.toLong(),
                scriptureUses = scriptureUses.toLong(),
                magicUses = magicUses.toLong(),
                signatureCooldown = cooldown.toLong(),
                turnNumber = run.turnNumber + 1L,
            )
            return BattleStepResult(updatedRun = pausedRun, logLines = logs, triggeredDilemma = true)
        }

        // Enemy turn
        val afterEnemy = applyEnemyTurn(
            enemy = enemy,
            intent = intent,
            playerHp = hp,
            playerFaith = faith,
            playerMana = mana,
            enemyShield = enemyShield,
            guarding = guarding,
            logs = logs,
            nextLogId = nextLogId,
        )

        val finalRun = run.copy(
            hp = afterEnemy.playerHp.toLong(),
            faith = afterEnemy.playerFaith.toLong(),
            mana = afterEnemy.playerMana.toLong(),
            worldFate = fate.toLong(),
            enemyHp = enemyHp.toLong(),
            enemyShield = afterEnemy.enemyShield.toLong(),
            scriptureUses = scriptureUses.toLong(),
            magicUses = magicUses.toLong(),
            battlesLost = if (afterEnemy.playerHp <= 0) run.battlesLost + 1L else run.battlesLost,
            signatureCooldown = cooldown.toLong(),
            turnNumber = run.turnNumber + 1L,
        )

        return BattleStepResult(
            updatedRun = finalRun,
            logLines = logs,
            lostBattle = afterEnemy.playerHp <= 0,
        )
    }

    fun resolveDilemmaOption(
        run: GameRun,
        option: BattleDilemmaOption,
        nextLogId: () -> Long,
    ): BattleStepResult {
        val enemy = GameContent.enemyById(run.enemyId)
        val logs = mutableListOf<BattleLogLine>()

        val newHp = (run.hp.toInt() + option.playerHpDelta).coerceIn(1, run.maxHp.toInt())
        val newFaith = (run.faith.toInt() + option.faithDelta).coerceIn(0, run.maxFaith.toInt())
        val newMana = (run.mana.toInt() + option.manaDelta).coerceIn(0, run.maxMana.toInt())
        val newEnemyHp = (run.enemyHp.toInt() + option.enemyHpDelta).coerceIn(0, enemy.maxHp)
        val newEnemyShield = (run.enemyShield.toInt() + option.enemyShieldDelta).coerceIn(0, 120)
        val newFate = (run.worldFate.toInt() + option.fateDelta).coerceIn(-100, 100)
        val goodInc = if (option.fateDelta > 0) 1L else 0L
        val darkInc = if (option.fateDelta < 0) 1L else 0L

        logs += BattleLogLine(
            id = nextLogId(),
            speaker = "Sacred Choice",
            text = option.outcomeText,
            tone = option.pathTag,
        )

        if (newEnemyHp <= 0) {
            logs += BattleLogLine(
                id = nextLogId(),
                speaker = enemy.name,
                text = enemy.victoryLine,
                tone = PathTag.LIGHT,
            )
            return BattleStepResult(
                updatedRun = run.copy(
                    hp = newHp.toLong(),
                    faith = newFaith.toLong(),
                    mana = newMana.toLong(),
                    enemyHp = 0L,
                    enemyShield = 0L,
                    worldFate = newFate.toLong(),
                    goodChoices = run.goodChoices + goodInc,
                    darkChoices = run.darkChoices + darkInc,
                    dilemmaUsed = true,
                    battlesWon = run.battlesWon + 1L,
                ),
                logLines = logs,
                wonBattle = true,
            )
        }

        return BattleStepResult(
            updatedRun = run.copy(
                hp = newHp.toLong(),
                faith = newFaith.toLong(),
                mana = newMana.toLong(),
                enemyHp = newEnemyHp.toLong(),
                enemyShield = newEnemyShield.toLong(),
                worldFate = newFate.toLong(),
                goodChoices = run.goodChoices + goodInc,
                darkChoices = run.darkChoices + darkInc,
                dilemmaUsed = true,
                lastChoiceSummary = option.label,
            ),
            logLines = logs,
        )
    }

    private data class EnemyTurnOutcome(
        val playerHp: Int,
        val playerFaith: Int,
        val playerMana: Int,
        val enemyShield: Int,
    )

    private fun applyEnemyTurn(
        enemy: EnemyDef,
        intent: EnemyIntent,
        playerHp: Int,
        playerFaith: Int,
        playerMana: Int,
        enemyShield: Int,
        guarding: Boolean,
        logs: MutableList<BattleLogLine>,
        nextLogId: () -> Long,
    ): EnemyTurnOutcome {
        var hp = playerHp
        var faith = playerFaith
        var mana = playerMana
        var shield = enemyShield

        when (intent.type) {
            EnemyIntentType.STRIKE -> {
                val dmg = if (guarding) max(3, intent.value / 2) else intent.value
                hp = max(0, hp - dmg)
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = enemy.name,
                    text = "${intent.label}! Deals $dmg damage${if (guarding) " (halved by ward)" else ""}.",
                    tone = PathTag.SHADOW,
                )
            }

            EnemyIntentType.HEAVY_WRATH -> {
                val dmg = if (guarding) max(5, intent.value / 2) else intent.value
                hp = max(0, hp - dmg)
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = enemy.name,
                    text = "${intent.label}! Heavy strike deals $dmg damage${if (guarding) " (warded)" else ""}!",
                    tone = PathTag.SHADOW,
                )
            }

            EnemyIntentType.SHIELD -> {
                shield = min(60, shield + intent.value)
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = enemy.name,
                    text = "${intent.label}! Gains +${intent.value} Shield. (Magic breaks shields fast!)",
                    tone = PathTag.NEUTRAL,
                )
            }

            EnemyIntentType.CURSE -> {
                val dmg = if (guarding) max(2, intent.value / 2) else intent.value
                hp = max(0, hp - dmg)
                faith = max(0, faith - 5)
                mana = max(0, mana - 4)
                logs += BattleLogLine(
                    id = nextLogId(),
                    speaker = enemy.name,
                    text = "${intent.label}! Deals $dmg damage and saps 5 Grace / 4 Mana.",
                    tone = PathTag.SHADOW,
                )
            }
        }

        if (hp <= 0) {
            logs += BattleLogLine(
                id = nextLogId(),
                speaker = enemy.name,
                text = enemy.defeatLine,
                tone = PathTag.SHADOW,
            )
        }

        return EnemyTurnOutcome(hp, faith, mana, shield)
    }
}
