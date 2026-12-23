package io.github.mee1080.umasim.scenario.shuntaisai

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.Store
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.umasim.scenario.CalculatorTestBase
import io.github.mee1080.umasim.scenario.Scenario
import io.github.mee1080.umasim.simulation2.Calculator
import io.github.mee1080.umasim.simulation2.MemberState

abstract class ShuntaisaiTrainingTestBase(
    chara: Triple<String, Int, Int>,
    supportCardList: List<Pair<String, Int>>,
) : CalculatorTestBase(Scenario.SHUNTAISAI, chara, supportCardList) {

    protected fun Calculator.CalcInfo.updateShuntaisaiStatus(action: ShuntaisaiStatus.() -> ShuntaisaiStatus): Calculator.CalcInfo {
        return copy(scenarioStatus = shuntaisaiStatus?.run { action() })
    }

    fun Calculator.CalcInfo.initShuntaisaiStatus(): Calculator.CalcInfo {
        return copy(
            scenarioStatus = ShuntaisaiStatus(
                maxLevel = shuntaisaiAzumaMaxLevel,
                supportTypeCount = supportTypeCount,
            )
        )
    }

    /**
     * 设置回合（节目练习的基本值由时期决定）
     */
    fun Calculator.CalcInfo.setTurn(turn: Int) = updateShuntaisaiStatus {
        copy(turn = turn)
    }

    /**
     * 设定编成支援卡的负责演目
     */
    fun Calculator.CalcInfo.setPerformance(index: Int, type: StatusType) = setMemberState(index) {
        copy(scenarioState = ShuntaisaiMemberState(type))
    }

    /**
     * 设定演目Lv（速度、耐力、力量、根性、智力的顺序）
     */
    fun Calculator.CalcInfo.setShuntaisaiLevels(vararg levels: Int) = updateShuntaisaiStatus {
        copy(levels = trainingType.zip(levels.toList()).toMap())
    }

    fun Calculator.CalcInfo.setTeaching(
        type: StatusType,
        teaching: ShuntaisaiTeaching,
        transformedFrom: ShuntaisaiTeaching? = null,
    ) = updateShuntaisaiStatus {
        copy(teachings = teachings + (type to ShuntaisaiTeachingSlot(teaching, transformedFrom)))
    }

    fun Calculator.CalcInfo.setPresentationBonus(index: Int, result: ShuntaisaiPresentationResult) =
        updateShuntaisaiStatus {
            copy(presentationBonus = shuntaisaiPresentationBonus[index][result]!!)
        }

    fun Calculator.CalcInfo.setJoryokuSupport(count: Int) = updateShuntaisaiStatus {
        copy(joryokuSupportCount = count)
    }

    /**
     * 通常训练
     *
     * @param guests 参加的嘉宾（编成外的节目负责人）所负责的节目
     * @param supportIndices 参加的编成支援卡的索引
     * @param friends 发生友情训练的编成支援卡的索引（将羁绊设为100）
     */
    fun testTraining(
        baseCalcInfo: Calculator.CalcInfo,
        type: StatusType,
        level: Int,
        guests: List<StatusType>,
        vararg supportIndices: Int,
        friends: List<Int> = emptyList(),
        base: Status? = null,
        scenario: Status? = null,
    ) {
        testShuntaisaiTraining(baseCalcInfo, type, level, guests, supportIndices.toList(), friends, false, base, scenario)
    }

    /**
     * 演目练习（将对象演目的量表设为最大进行计算）
     *
     * 基本值由时期决定（用[setTurn]设定），演目Lv用[setShuntaisaiLevels]设定
     */
    fun testEnmokuTraining(
        baseCalcInfo: Calculator.CalcInfo,
        type: StatusType,
        guests: List<StatusType>,
        vararg supportIndices: Int,
        friends: List<Int> = emptyList(),
        base: Status? = null,
        scenario: Status? = null,
    ) {
        testShuntaisaiTraining(baseCalcInfo, type, 0, guests, supportIndices.toList(), friends, true, base, scenario)
    }

    private fun testShuntaisaiTraining(
        baseCalcInfo: Calculator.CalcInfo,
        type: StatusType,
        level: Int,
        guests: List<StatusType>,
        supportIndices: List<Int>,
        friends: List<Int>,
        practice: Boolean,
        base: Status?,
        scenario: Status?,
    ) {
        val supportNames = supportCardList.filterIndexed { index, _ -> supportIndices.contains(index) }.map { it.first }
        val friendNames = supportCardList.filterIndexed { index, _ -> friends.contains(index) }.map { it.first }
        val supportMember = baseCalcInfo.member.filter { supportNames.contains(it.name) }.map {
            if (friendNames.contains(it.name)) it.copy(supportState = it.supportState?.copy(relation = 100)) else it
        }
        val guestMember = guests.mapIndexed { index, guestType ->
            val card = Store.guestSupportCardList.first { it.type == guestType }
            MemberState(100 + index, card, type, null, Scenario.SHUNTAISAI.memberState(card, true))
        }
        val shuntaisaiStatus = baseCalcInfo.shuntaisaiStatus!!.let {
            it.copy(gauges = it.gauges + (type to if (practice) shuntaisaiMaxGauge else 0))
        }
        val info = baseCalcInfo.copy(
            training = if (practice) {
                shuntaisaiStatus.practiceTraining(type)
            } else {
                state.training[type.ordinal].base[level - 1]
            },
            member = supportMember + guestMember,
            scenarioStatus = shuntaisaiStatus,
        )
        val bonus = info.scenario.calculator.getScenarioCalcBonus(info)
        val result = Calculator.calcTrainingSuccessStatusSeparated(info, bonus)
        val message = buildString {
            appendLine("expected:")
            appendLine(base)
            appendLine(scenario)
            appendLine("actual:")
            appendLine(result.first.first)
            appendLine(result.second)
            appendLine("params:")
            appendLine(info.chara.name)
            appendLine(info.member.joinToString { "${it.name} ${it.relation}" })
            appendLine(info.training)
            appendLine("motivation=${info.motivation}")
            appendLine(info.shuntaisaiStatus?.toShortString())
        }
        base?.let { assertStatus(it, result.first.first, message) }
        scenario?.let { assertStatus(it, result.second, message) }
    }
}
