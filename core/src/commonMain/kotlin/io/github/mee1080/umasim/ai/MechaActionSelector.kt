/*
 * Copyright 2024 mee1080
 *
 * This file is part of umasim.
 *
 * umasim is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * umasim is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with umasim.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.mee1080.umasim.ai

import io.github.mee1080.umasim.scenario.mecha.MechaCalculator
import io.github.mee1080.umasim.scenario.mecha.MechaChipType
import io.github.mee1080.umasim.scenario.mecha.applyMechaOverdrive
import io.github.mee1080.umasim.simulation2.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlin.math.max

class MechaActionSelector(private val options: List<Option>) :
    BaseActionSelector<MechaActionSelector.Option, MechaActionSelector.Context>() {

    companion object {
        private const val DEBUG = false

        val s2h2p1w1Generator = object : ActionSelectorGenerator {
            override fun generateSelector(): ActionSelector {
                return MechaActionSelector(s2h2p1w1Options)
            }
        }

        val s2h2p1w1 = {
            MechaActionSelector(s2h2p1w1Options)
        }

        val s2h2p1w1Options: List<Option>

        init {
            val option1 = Option(
                speedFactor = 60,
                staminaFactor = 60,
                powerFactor = 80,
                gutsFactor = 60,
                wisdomFactor = 80,
                skillPtFactor = 100,
                hpFactor = 120,
                motivationFactor = 6000,
                relationFactor = 2500,
                outingRelationFactor = 2000,
                hpKeepFactor = 100,
                riskFactor = 100,
                learningLevelFactor = 60,
                overdriveGaugeFactor = 2500,
                overdriveThreshold = 1100,
            )
            val option2 = option1.copy(
                speedFactor = 80,
                staminaFactor = 100,
                powerFactor = 120,
                gutsFactor = 100,
                wisdomFactor = 60,
                skillPtFactor = 100,
                hpFactor = 120,
//                motivationFactor = 700,
//                relationFactor = 1750,
//                outingRelationFactor = 3500,
                hpKeepFactor = 100,
                riskFactor = 100,
                learningLevelFactor = 80,
                overdriveGaugeFactor = 3500,
                overdriveThreshold = 1200,
            )
            val option3 = option1.copy(
                speedFactor = 120,
                staminaFactor = 160,
                powerFactor = 120,
                gutsFactor = 140,
                wisdomFactor = 100,
                skillPtFactor = 100,
                hpFactor = 150,
//                motivationFactor = 700,
//                relationFactor = 1750,
//                outingRelationFactor = 3500,
                hpKeepFactor = 200,
                riskFactor = 300,
                learningLevelFactor = 40,
                overdriveGaugeFactor = 5000,
                overdriveThreshold = 5000,
            )
            val option4 = option1.copy(
                speedFactor = 60,
                staminaFactor = 80,
                powerFactor = 80,
                gutsFactor = 100,
                wisdomFactor = 60,
                skillPtFactor = 80,
                hpFactor = 150,
//                motivationFactor = 700,
//                relationFactor = 1750,
//                outingRelationFactor = 3500,
                hpKeepFactor = 100,
                riskFactor = 300,
                learningLevelFactor = 110,
                overdriveGaugeFactor = 4000,
                overdriveThreshold = 8000,
            )
            val option5 = option1.copy(
                speedFactor = 80,
                staminaFactor = 100,
                powerFactor = 120,
                gutsFactor = 120,
                wisdomFactor = 80,
                skillPtFactor = 80,
                hpFactor = 180,
//                motivationFactor = 700,
//                relationFactor = 1750,
//                outingRelationFactor = 3500,
                hpKeepFactor = 200,
                riskFactor = 200,
                learningLevelFactor = 120,
                overdriveGaugeFactor = 3500,
                overdriveThreshold = 12000,
            )
            s2h2p1w1Options = listOf(option1, option2, option3, option4, option5)
        }

        val tuningTemplate = mapOf(
            // 初回
            2 to listOf(
//                // 绿3(速度1力量2)→蓝2(耐力1根性1)→红1(智力1)→蓝3(根性2)
//                buildList {
//                    add(MechaChipType.LEG to 0)
//                    add(MechaChipType.LEG to 1)
//                    add(MechaChipType.LEG to 1)
//                    add(MechaChipType.BODY to 0)
//                    add(MechaChipType.BODY to 1)
//                    add(MechaChipType.HEAD to 0)
//                    add(MechaChipType.BODY to 1)
//                }
                // 绿3(速度1力量2)→红3(技能提示3)→蓝1(根性1)
                buildList {
                    add(MechaChipType.LEG to 0)
                    add(MechaChipType.LEG to 1)
                    add(MechaChipType.LEG to 1)
                    add(MechaChipType.HEAD to 1)
                    add(MechaChipType.HEAD to 1)
                    add(MechaChipType.HEAD to 1)
                    add(MechaChipType.BODY to 1)
                }
            ),

            // 经典期前半
            24 to listOf(
                // 红9(智力4技能提示5)→蓝3(耐力1根性2)→绿1(力量1)
                buildList {
                    repeat(4) { add(MechaChipType.HEAD to 0) }
                    repeat(5) { add(MechaChipType.HEAD to 1) }
                    add(MechaChipType.BODY to 0)
                    add(MechaChipType.BODY to 1)
                    add(MechaChipType.BODY to 1)
                    add(MechaChipType.LEG to 1)
                }
            ),

            // 经典级后半
            36 to listOf(
                // 红15→蓝3(耐力1根性2)→绿1(力量1)
                buildList {
                    repeat(5) { add(MechaChipType.HEAD to 0) }
                    repeat(5) { add(MechaChipType.HEAD to 1) }
                    repeat(5) { add(MechaChipType.HEAD to 2) }
                    add(MechaChipType.BODY to 0)
                    add(MechaChipType.BODY to 1)
                    add(MechaChipType.BODY to 1)
                    add(MechaChipType.LEG to 1)
                }
            ),

            // 资深级前半
            48 to listOf(
                buildList {
                    // 红15→蓝9(耐力4根性5)→绿1(力量1)
                    repeat(5) { add(MechaChipType.HEAD to 0) }
                    repeat(5) { add(MechaChipType.HEAD to 1) }
                    repeat(5) { add(MechaChipType.HEAD to 2) }
                    repeat(4) { add(MechaChipType.BODY to 0) }
                    repeat(5) { add(MechaChipType.BODY to 1) }
                    add(MechaChipType.LEG to 1)
                }
            ),

            // 资深级后半
            60 to listOf(
                buildList {
                    // 绿15→红12(智力2技能提示5得意率5)→蓝4(友情4)
                    repeat(5) { add(MechaChipType.LEG to 0) }
                    repeat(5) { add(MechaChipType.LEG to 1) }
                    repeat(5) { add(MechaChipType.LEG to 2) }
                    repeat(2) { add(MechaChipType.HEAD to 0) }
                    repeat(5) { add(MechaChipType.HEAD to 1) }
                    repeat(5) { add(MechaChipType.HEAD to 2) }
                    repeat(4) { add(MechaChipType.BODY to 2) }
                }
            ),

            // 决赛
            72 to listOf(
                buildList {
                    // 决赛：绿15→青15→红7(得意率5提示2)
                    repeat(5) { add(MechaChipType.LEG to 0) }
                    repeat(5) { add(MechaChipType.LEG to 1) }
                    repeat(5) { add(MechaChipType.LEG to 2) }
                    repeat(5) { add(MechaChipType.BODY to 0) }
                    repeat(5) { add(MechaChipType.BODY to 1) }
                    repeat(5) { add(MechaChipType.BODY to 2) }
                    repeat(5) { add(MechaChipType.HEAD to 2) }
                    repeat(2) { add(MechaChipType.HEAD to 1) }
                }
            ),
        )
    }

    @Serializable
    data class Option(
        override val speedFactor: Int = 100,
        override val staminaFactor: Int = 100,
        override val powerFactor: Int = 100,
        override val gutsFactor: Int = 100,
        override val wisdomFactor: Int = 90,
        override val skillPtFactor: Int = 60,
        override val hpFactor: Int = 40,
        override val motivationFactor: Int = 3000,
        override val relationFactor: Int = 1000,
        override val outingRelationFactor: Int = 1000,
        override val hpKeepFactor: Int = 200,
        override val riskFactor: Int = 200,
        val learningLevelFactor: Int = 60,
        val overdriveGaugeFactor: Int = 5000,
        val overdriveThreshold: Int = 500,
    ) : BaseOption {
        override fun generateSelector() = MechaActionSelector(listOf(this))
        override fun serialize() = serializer.encodeToString(this)
        override fun deserialize(serialized: String) = serializer.decodeFromString<Option>(serialized)
    }

    class Context(option: Option, state: SimulationState) : BaseContext<Option>(option, state) {
    }

    override fun toString(): String {
        return "MechaActionSelector(${options.joinToString()})"
    }

    override fun getContext(state: SimulationState): Context {
        val option = options.getOrElse(
            when {
                state.turn >= 60 -> 4
                state.turn >= 48 -> 3
                state.turn >= 36 -> 2
                state.turn >= 24 -> 1
                else -> 0
            }
        ) { options[0] }
        return Context(option, state)
    }

    override fun calcExpectedScores(context: Context): Double {
        // 由于期望值计算复杂而不使用
        return 0.0
    }

    override suspend fun calcScenarioActionScore(context: Context, action: Action, expectedScore: Double): Double? {
        return when (action) {
            MechaOverdrive -> calcOverdriveScore(context)
            is MechaTuning -> calcTuningScore(context, action)
//            else -> if (context.state.turn in 13..24) {
//                calcJuniorLaterHalfScore(context, action)
//            } else null
            else -> null
        }
    }

    override fun actionParamScore(option: Option, scenarioActionParam: ScenarioActionParam?): Double {
        val param = scenarioActionParam as? MechaActionParam ?: return 0.0
        if (DEBUG) {
            println(
                "$param : ${
                    param.learningLevel.statusTotal * option.learningLevelFactor + param.overdriveGage * option.overdriveGaugeFactor
                }"
            )
        }
        return (param.learningLevel.statusTotal * option.learningLevelFactor +
                param.overdriveGage * option.overdriveGaugeFactor).toDouble()
    }

    private fun calcOverdriveScore(context: Context): Double {
        // 想进行训练以外行动的回合不发动
        if (context.maxAction?.first !is Training) return 0.0
        return if (isOverdriveAvailableTurn(context)) 10000000.0 else 0.0
    }

    private fun isOverdriveAvailableTurn(context: Context): Boolean {
        val mechaStatus = context.state.mechaStatus ?: return false
        val turn = context.state.turn
        return when {
            // 到第2回合为止，仅在初始OD槽上升×2时发动
            turn <= 2 -> mechaStatus.overdriveGauge == 6

            // 资深级最终阶段发动（以スーパーオーバードライブ为前提）
            turn >= 71 -> true

            // 调整为下次调音后立即OD量表MAX
            // （若发动后剩余回合＜必要量表则不发动）
            turn >= 13 && (12 - (turn - 1) % 12) < 9 - mechaStatus.overdriveGauge -> false

            else -> {
                if (mechaStatus.overdriveGauge == 6) return true
                val overdriveThreshold = if (mechaStatus.overdriveGauge == 5) {
                    context.option.overdriveThreshold * 2 / 3
                } else context.option.overdriveThreshold
                val odState = context.state.applyMechaOverdrive()
                val odContext = Context(context.option, odState)
                val odActions = odState.predictTrainingResult().let {
                    MechaCalculator.predictScenarioActionParams(odState, it.asList())
                }
                odActions.forEach {
                    odContext.add(it, calcBaseScore(odContext, it, 0.0))
                }
                val odMaxScore = odContext.maxAction?.second ?: 0.0
                val currentMaxScore = max(1.0, context.maxAction?.second ?: 0.0)
                if (DEBUG) {
                    println("OD turn ${odState.turn} diff ${odMaxScore - currentMaxScore} rate ${odMaxScore / currentMaxScore} threshold $overdriveThreshold")
                    println("  current: ${context.maxAction?.second} ${context.maxAction?.first?.toShortString()}")
                    println("  OD: ${odContext.maxAction?.second} ${odContext.maxAction?.first?.toShortString()}")
                }
                return odMaxScore - currentMaxScore >= overdriveThreshold
            }
        }
    }

    private fun calcTuningScore(context: Context, action: MechaTuning): Double {
        val mechaStatus = context.state.mechaStatus ?: return 0.0
        val tuningTargets =
            tuningTemplate[context.state.turn]?.getOrNull(0)?.take(mechaStatus.maxMechaEnergy) ?: return 0.0
        val result = action.result
        val currentPt = mechaStatus.chipLevels[result.type]!![result.index]
        val targetPt = tuningTargets.count { it.first == result.type && it.second == result.index }
        if (DEBUG) println("Tuning $result $currentPt / $targetPt")
        return if (currentPt < targetPt) 10000000.0 else 0.0
    }

    private fun calcJuniorLaterHalfScore(context: Context, action: Action): Double {
        val mechaStatus = context.state.mechaStatus ?: return 0.0
        return calcBaseScore(context, action, 0.0) + when (action) {
            is Training -> {
                // OD+多人数则执行
                if (action.failureRate >= 10) 0.0 else {
                    val relationCount = action.support.count { it.relation < it.card.requiredRelation }
                    val overdriveBonus = if (isOverdriveAvailableTurn(context)) mechaStatus.overdriveGauge else 0
                    if (DEBUG) println("  MechaJunior ${action.toShortString()} relation $relationCount overdrive ${mechaStatus.overdrive} overdriveGauge $overdriveBonus")
                    if (mechaStatus.overdrive || relationCount + overdriveBonus >= 6) {
                        1000000.0
                    } else 0.0
                }
            }

            is Race -> {
                // 除连续出赛外尽量出赛
                if (DEBUG) println("  MechaJunior ${action.toShortString()} continuousRace ${context.state.continuousRace}")
                if (context.state.continuousRace) -100000.0 else 100000.0
            }

            else -> 0.0
        }
    }
}