/*
 * Copyright 2021 mee1080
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
package io.github.mee1080.umasim.simulation2

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.SupportCard
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.umasim.data.trainingTypeOrSkill

/**
 * 按属性分段线性评价的设置
 *
 * @param segments 每种属性的区间列表。将（区间的上限值, 区间内每1点的评价价值）按上限值升序排列。超过最后区间上限的部分不评价
 * @param skillHint 每1级合计技能提示Lv的评价价值
 * @param hintSkill hintSkills中每获得1个技能提示时的评价价值
 * @param hintSkills hintSkill的评价对象技能（用withHintSkills设置）
 */
class PiecewiseEvaluateSetting(
    val segments: Map<StatusType, List<Pair<Int, Double>>>,
    val skillHint: Double = 0.0,
    val hintSkill: Double = 0.0,
    val hintSkills: Set<String> = emptySet(),
) {

    constructor(
        vararg segments: Pair<StatusType, List<Pair<Int, Double>>>,
        skillHint: Double = 0.0,
        hintSkill: Double = 0.0,
    ) : this(segments.toMap(), skillHint, hintSkill)

    /**
     * 将支援卡的提示技能设为hintSkill的评价对象
     */
    fun withHintSkills(support: List<SupportCard>) =
        PiecewiseEvaluateSetting(segments, skillHint, hintSkill, support.flatMap { it.skills }.toSet())

    fun evaluate(type: StatusType, value: Int): Double {
        var result = 0.0
        var lower = 0
        for ((upper, factor) in segments[type] ?: return 0.0) {
            if (value <= lower) break
            result += (kotlin.math.min(value, upper) - lower) * factor
            lower = upper
        }
        return result
    }

    fun evaluate(status: Status) =
        segments.keys.sumOf { evaluate(it, status.get(it)) } + skillHint * status.skillHint.values.sum() +
                hintSkill * hintSkills.count { it in status.skillHint }
}

/**
 * 将(每1点的评价值, 上限值)形式的评价设置转换为分段线性的评价设置
 */
fun Map<StatusType, Pair<Double, Int>>.toPiecewise() =
    PiecewiseEvaluateSetting(mapValues { listOf(it.value.second to it.value.first) })

class Evaluator(val summaries: List<Summary>) {

    constructor(summaries: List<Summary>, evaluateSetting: PiecewiseEvaluateSetting, rate: Double) : this(
        summaries.sortedByDescending { evaluateSetting.evaluate(it.status) }
            .slice(0 until (summaries.size * rate).toInt())
    )

    constructor(summaries: List<Summary>, evaluateSetting: Map<StatusType, Pair<Double, Int>>, rate: Double) : this(
        summaries, evaluateSetting.toPiecewise(), rate,
    )

    companion object {
        val outputStatus = arrayOf(
            StatusType.SPEED to 1.0,
            StatusType.STAMINA to 1.0,
            StatusType.POWER to 1.0,
            StatusType.GUTS to 1.0,
            StatusType.WISDOM to 1.0,
            StatusType.SKILL to 0.4,
        )

        val defaultSetting = mapOf(
            StatusType.SPEED to (1.0 to Int.MAX_VALUE),
            StatusType.STAMINA to (1.0 to Int.MAX_VALUE),
            StatusType.POWER to (1.0 to Int.MAX_VALUE),
            StatusType.GUTS to (1.0 to Int.MAX_VALUE),
            StatusType.WISDOM to (1.0 to Int.MAX_VALUE),
            StatusType.SKILL to (0.4 to Int.MAX_VALUE),
        )
    }

    val results = lazy { summaries.map { it.status } }

    private val status = mutableMapOf<StatusType, List<Int>>()

    private fun getStatus(type: StatusType) = status.getOrPut(type) { results.value.map { it.get(type) } }

    fun max(type: StatusType) = getStatus(type).maxOrNull() ?: 0

    fun average(type: StatusType) = getStatus(type).average()

    fun average() = trainingTypeOrSkill.map { average(it) }

    fun upper(type: StatusType, rate: Double) = getStatus(type).sortedDescending()
        .slice(0 until (summaries.size * rate).toInt()).average()

    fun upper(rate: Double) = trainingTypeOrSkill.map { upper(it, rate) }

    private fun getStatusSum(vararg type: StatusType) = results.value.map { result ->
        type.sumOf { result.get(it) }
    }

    private fun getStatusSum(vararg typeToFactor: Pair<StatusType, Double>, limit: Int = Int.MAX_VALUE) =
        results.value.map { result ->
            typeToFactor.sumOf { kotlin.math.min(result.get(it.first), limit) * it.second }
        }

    fun getStatusSum(typeToFactorLimit: Map<StatusType, Pair<Double, Int>>) = getStatusSum(typeToFactorLimit.toPiecewise())

    fun getStatusSum(evaluateSetting: PiecewiseEvaluateSetting) = results.value.map { evaluateSetting.evaluate(it) }

    fun upperSum(rate: Double, vararg type: StatusType) = getStatusSum(*type).sortedDescending()
        .slice(0 until (summaries.size * rate).toInt()).average()

    fun upperSum(rate: Double, vararg typeToFactor: Pair<StatusType, Double>, limit: Int = Int.MAX_VALUE) =
        getStatusSum(*typeToFactor, limit = limit).sortedDescending()
            .slice(0 until (summaries.size * rate).toInt()).average()

    fun upperSum(rate: Double, typeToFactorLimit: Map<StatusType, Pair<Double, Int>>) =
        upperSum(rate, typeToFactorLimit.toPiecewise())

    fun upperSum(rate: Double, evaluateSetting: PiecewiseEvaluateSetting) =
        getStatusSum(evaluateSetting).sortedDescending()
            .slice(0 until (summaries.size * rate).toInt()).average()

    fun upperSum(rate: Double, limit: Int = Int.MAX_VALUE) = upperSum(rate, *outputStatus, limit = limit)

    fun averageSum(vararg typeToFactor: Pair<StatusType, Double>) = getStatusSum(*typeToFactor).average()

    fun averageTrainingCount(type: StatusType) = summaries.map { it.trainingCount[type]!! }.average()

    fun averageFriendTrainingCount(type: StatusType) = summaries.map { it.trainingFriendCount[type]!! }
        .fold(IntArray(6)) { acc, value -> acc.mapIndexed { index, i -> i + value[index] }.toIntArray() }
        .map { it / summaries.size.toDouble() }

    fun averageSleepCount() = summaries.map { it.sleepCount }.average()

    fun averageOutingCount() = summaries.map { it.outingCount }.average()

    fun averageRaceCount() = summaries.map { it.raceCount }.average()

    private val skillHints by lazy {
        results.value.map { it.skillHint.values.sum() }
    }

    private val averageSkillHint by lazy { skillHints.average() }

    fun toSummaryString(separator: String = ","): String {
        val skillFactor = 1.0
        return arrayOf<Any>(
            // 属性
            average(StatusType.SPEED),
            average(StatusType.STAMINA),
            average(StatusType.POWER),
            average(StatusType.GUTS),
            average(StatusType.WISDOM),
            average(StatusType.SKILL),
            averageSkillHint,

            // 训练
            trainingType.joinToString(separator) { type ->
                val averageTrainingCount = averageTrainingCount(type)
                val friendTrainingCount = averageFriendTrainingCount(type)
                "$averageTrainingCount$separator${friendTrainingCount.joinToString(separator)}"
            },

            // 速度评价
            averageSum(StatusType.SPEED to 1.0, StatusType.POWER to 1.0, StatusType.SKILL to skillFactor),

            // 耐力评价
            averageSum(StatusType.STAMINA to 1.0, StatusType.GUTS to 1.0, StatusType.SKILL to skillFactor),

            // 力量评价
            averageSum(StatusType.STAMINA to 1.0, StatusType.POWER to 1.0, StatusType.SKILL to skillFactor),

            // 根性評価
            averageSum(
                StatusType.SPEED to 1.0,
                StatusType.POWER to 1.0,
                StatusType.GUTS to 1.0,
                StatusType.SKILL to skillFactor
            ),

            // 智力评估
            averageSum(StatusType.SPEED to 1.0, StatusType.WISDOM to 1.0, StatusType.SKILL to skillFactor),

            // 全合計
            averageSum(
                StatusType.SPEED to 1.0,
                StatusType.STAMINA to 1.0,
                StatusType.POWER to 1.0,
                StatusType.GUTS to 1.0,
                StatusType.WISDOM to 1.0,
                StatusType.SKILL to skillFactor
            ),

            // 休息・外出・比赛
            averageSleepCount(),
            averageOutingCount(),
            averageRaceCount(),
        ).joinToString(separator)
//        val averageSpeed = average(StatusType.SPEED)
//        val upperSpeed = upper(StatusType.SPEED, 0.2)
//        val averagePower = average(StatusType.POWER)
//        val upperPower = upper(StatusType.POWER, 0.2)
//        val averageStamina = average(StatusType.STAMINA)
//        val upperStamina = upper(StatusType.STAMINA, 0.2)
//        val averageGuts = average(StatusType.GUTS)
//        val upperGuts = upper(StatusType.GUTS, 0.2)
//        val averageWisdom = average(StatusType.WISDOM)
//        val upperWisdom = upper(StatusType.WISDOM, 0.2)
//        val trainingInfo = trainingType.map { type ->
//            val averageTrainingCount = summaries.map { it.trainingCount[type]!! }.average()
//            val friendTrainingCount = summaries.map { it.trainingFriendCount[type]!! }
//                .fold(IntArray(6)) { acc, value -> acc.mapIndexed { index, i -> i + value[index] }.toIntArray() }
//                .map { it / summaries.size.toDouble() }
//            "$averageTrainingCount,${friendTrainingCount.joinToString(",")}"
//        }.joinToString(",")
//        val averageSpeedPower = averageSum(StatusType.SPEED, StatusType.POWER)
//        val upperSpeedPower = upperSum(0.2, StatusType.SPEED, StatusType.POWER)
//        val averageSpeedStamina = averageSum(StatusType.SPEED, StatusType.STAMINA)
//        val upperSpeedStamina = upperSum(0.2, StatusType.SPEED, StatusType.STAMINA)
//        val averageSpeedPowerStamina = averageSum(StatusType.SPEED, StatusType.POWER, StatusType.STAMINA)
//        val upperSpeedPowerStamina = upperSum(0.2, StatusType.SPEED, StatusType.POWER, StatusType.STAMINA)
//        val averageSpeedPowerStaminaGuts =
//            averageSum(StatusType.SPEED, StatusType.POWER, StatusType.STAMINA, StatusType.GUTS)
//        val upperSpeedPowerStaminaGuts =
//            upperSum(0.2, StatusType.SPEED, StatusType.POWER, StatusType.STAMINA, StatusType.GUTS)
//        return "$averageSpeed,$averageStamina,$averagePower,$averageGuts,$averageWisdom,$upperSpeed,$upperStamina,$upperPower,$upperGuts,$upperWisdom,$trainingInfo,$averageSpeedPower,$upperSpeedPower,$averageSpeedStamina,$upperSpeedStamina,$averageSpeedPowerStamina,$upperSpeedPowerStamina,$averageSpeedPowerStaminaGuts,$upperSpeedPowerStaminaGuts"
    }
}
