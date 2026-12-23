package io.github.mee1080.umasim.scenario

import io.github.mee1080.umasim.data.*
import io.github.mee1080.umasim.simulation2.*
import io.github.mee1080.umasim.simulation2.Calculator.CalcInfo
import io.github.mee1080.utility.mapIf

/**
 * 用于控制剧本特有计算与行为的接口。
 *
 * 各剧本（URA, アオハル, L'Arc等）实现此接口，
 * 进行训练提升值计算、特有行动添加、回合更新时处理等。
 */
interface ScenarioCalculator {

    object Default : ScenarioCalculator

    /**
     * 计算训练带来的剧本特有属性提升量（UI上段显示的值）。
     * 从[io.github.mee1080.umasim.simulation2.Calculator.calcTrainingSuccessStatusSeparated]调用。
     *
     * @param info 训练计算所需的信息（角色、支援卡配置、剧本属性等）
     * @param base 基础属性上升量（UI下段显示的值）
     * @param raw 基础属性上升量的小数值
     * @param friendTraining 是否发生友情训练
     * @return 剧本特有的属性上升量。默认值为 0
     */
    fun calcScenarioStatus(
        info: CalcInfo,
        base: Status,
        raw: ExpectedStatus,
        friendTraining: Boolean,
    ): Status = Status()

    /**
     * 计算剧本特有的比赛提升值。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predictRace]调用。
     * 主要用于控制目标比赛（goal = true）中获得的属性。
     *
     * @param state 当前的模拟状态
     * @param race 出赛的比赛信息
     * @param goal 是否为目标比赛
     * @return 剧本特有的上升值。返回null时使用默认计算。
     */
    fun calcBaseRaceStatus(
        state: SimulationState,
        race: RaceEntry,
        goal: Boolean,
    ): Status? = null

    /**
     * 应用剧本特有的比赛加成。
     * 在[io.github.mee1080.umasim.simulation2.ActionPredictor.predictRace]内，
     * 最后适用于计算出的比赛上升值。
     *
     * @param state 当前的模拟状态
     * @param base 应用前的属性
     * @return 应用加成后的属性
     */
    fun applyScenarioRaceBonus(
        state: SimulationState,
        base: Status,
    ): Status = base

    /**
     * 定义比赛执行时添加的剧本特有效果（槽提升等）。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predictRace]调用。
     * [predictScenarioActionParams]也可替代，但在需要比赛固有参数时使用。
     *
     * @param state 当前的模拟状态
     * @param race 比赛信息
     * @param goal 是否为目标比赛
     * @return 被追加的剧本行动参数。没有时为 null
     */
    fun raceScenarioActionParam(
        state: SimulationState,
        race: RaceEntry,
        goal: Boolean,
    ): ScenarioActionParam? = null

    /**
     * 定义剧本特有的休息/外出效果。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predictSleep]调用。
     * 返回null时，提供默认休息（HP+30〜70、干劲提升等）。
     *
     * @param state 当前的模拟状态
     * @return 提供的行动数组。为null时为默认值。
     */
    fun predictSleep(
        state: SimulationState,
    ): Array<Action>? = null

    /**
     * 为通常行动（训练、比赛、休息等）赋予剧本固有参数。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predict]以及[io.github.mee1080.umasim.simulation2.ActionPredictor.predictNormal]调用。
     * 用于将量表增加等剧本固有效果（[ScenarioActionParam]）关联到各行动的执行结果。
     *
     * @param state 当前的模拟状态
     * @param baseActions 原始行动列表
     * @return 被赋予参数的行动列表
     */
    fun predictScenarioActionParams(
        state: SimulationState,
        baseActions: List<Action>,
    ): List<Action> = baseActions

    /**
     * 添加剧本特有的独立行动。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predictGoal]以及[io.github.mee1080.umasim.simulation2.ActionPredictor.predictNormal]调用。
     * 用于提供海外适应性的习得、料理的制作、女神睿智的发动等与通常菜单不同的行动。
     *
     * @param state 当前的模拟状态
     * @param goal 是否为有目标比赛的回合
     * @return 要追加的行动数组
     */
    fun predictScenarioAction(
        state: SimulationState,
        goal: Boolean,
    ): Array<Action> = emptyArray()

    /**
     * 返回是否禁止参加通常比赛。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.predictNormal]调用。
     * 海外远征中等不想显示通常比赛选项时返回 true。
     *
     * @param state 当前的模拟状态
     * @return 若禁止出赛则为 true
     */
    fun normalRaceBlocked(
        state: SimulationState,
    ): Boolean = false

    /**
     * 回合更新时进行剧本特有处理。
     * 从[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.onTurnChange]调用。
     * 用于在每回合开始时进行量表减少、随机状态变化、剧本变量更新等。
     *
     * @param state 更新前的模拟状态
     * @return 更新后的模拟状态
     */
    fun updateScenarioTurn(
        state: SimulationState,
    ): SimulationState = state

    /**
     * 属性提升时进行剧本特有处理。
     * 从[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.addStatus]调用。
     * 以特定的属性上升为契机转换为剧本固有点数（Twinkle Legends等），
     * 用于进行干劲超过最大值时的处理等。
     *
     * @param state 更新前的模拟状态
     * @param status 被加算的属性
     * @return 更新后的模拟状态
     */
    fun updateOnAddStatus(
        state: SimulationState,
        status: Status,
    ): SimulationState = state

    /**
     * 将训练的基本数据替换为剧本特有数据。
     * 从[io.github.mee1080.umasim.simulation2.ActionPredictor.calcTrainingResult]调用。
     * 像U.A.F.那样，在剧本进度导致训练种类或Lv变化时使用。
     *
     * @param state 当前的模拟状态
     * @param trainingType 对象训练类型
     * @return 替换后的训练数据。不替换时为 null
     */
    fun getTraining(
        state: SimulationState,
        trainingType: StatusType,
    ): TrainingBase? = null

    /**
     * 返回反映到训练基础属性（UI下段）计算中的加成。
     * 在[io.github.mee1080.umasim.simulation2.ActionPredictor.calcTrainingResult]内传递给[io.github.mee1080.umasim.simulation2.Calculator.calcTrainingSuccessStatusAndFriendEnabled]。
     * 可调整干劲加成、训练效果、友情加成乘算系数等。
     *
     * @param baseInfo 训练的计算信息
     * @return 要反映的加成。没有时为 null
     */
    fun getScenarioCalcBonus(
        baseInfo: CalcInfo,
    ): Calculator.ScenarioCalcBonus? = null

    /**
     * 最终修正训练的基础属性（UI下段）结果。
     * 从[io.github.mee1080.umasim.simulation2.Calculator.calcTrainingSuccessStatusSeparated]调用。
     * 用于对特定的属性上升量设上限，或在特定条件下乘以统一倍率等最终调整。
     *
     * @param info 训练的计算信息
     * @param base 计算出的基础属性
     * @param raw 计算出的基础属性的小数值
     * @param friendTraining 是否发生友情训练
     * @return 修正后的基础属性
     */
    fun modifyBaseStatus(
        info: CalcInfo,
        base: Status,
        raw: ExpectedStatus,
        friendTraining: Boolean,
    ): Status = base

    /**
     * 返回得意率提升的剧本修正值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.specialityRateUp]，在决定支援卡配置时使用。
     * 可按支援卡种类（速度、耐力等）抬升其配置到得意训练的概率下限。
     *
     * @param state 当前的模拟状态
     * @param cardType 对象支援卡类型
     * @return 得意率的加算值
     */
    fun getSpecialityRateUp(
        state: SimulationState,
        cardType: StatusType,
    ): Int = 0

    /**
     * 返回每张支援卡的得意率提升的剧本修正值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.specialityRateUp]，在决定支援卡配置时使用。
     * 默认返回将支援卡类型传入 [getSpecialityRateUp] 的值。
     *
     * @param state 当前的模拟状态
     * @param member 对象支援卡
     * @return 得意率的加算值
     */
    fun getMemberSpecialityRateUp(
        state: SimulationState,
        member: MemberState,
    ): Int = getSpecialityRateUp(state, member.card.type)

    /**
     * 返回配置率提升的剧本修正值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.positionRateUp]，在[io.github.mee1080.umasim.simulation2.Calculator.calcCardPositionSelection]中使用。
     * 降低支援卡「不配置在任何位置（NONE）」的概率，使其更容易出现在某个训练中。
     *
     * @param state 当前的模拟状态
     * @return 配置率的提升值
     */
    fun getPositionRateUp(
        state: SimulationState,
    ): Int = 0

    /**
     * 返回提示发生率提升的剧本修正值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.hintFrequencyUp]，用于回合更新时的提示图标显示判定。
     *
     * @param state 当前的模拟状态
     * @param position 所在的训练
     * @return 提示发生率的加算值
     */
    fun getHintFrequencyUp(
        state: SimulationState,
        position: StatusType,
    ): Int = 0

    /**
     * 返回每张支援卡的提示发生率提升的剧本修正值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.hintFrequencyUp]，用于回合更新时的提示图标显示判定。
     * 当修正值因支援卡的担当等而变化时使用。默认为 [getHintFrequencyUp] 的值。
     *
     * @param state 当前的模拟状态
     * @param member 对象支援卡
     * @return 提示发生率的加算值
     */
    fun getHintFrequencyUp(
        state: SimulationState,
        member: MemberState,
    ): Int = getHintFrequencyUp(state, member.position)

    /**
     * 返回训练提示事件中获得的提示个数的加算值。
     * 在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.selectTrainingHint]中使用。
     *
     * @param state 当前的模拟状态
     * @param position 对象训练
     * @param member 参加训练的成员
     * @return 提示个数的加算值
     */
    fun getHintCountUp(
        state: SimulationState,
        position: StatusType,
        member: List<MemberState>,
    ): Int = 0

    /**
     * 返回是否处于全部支援卡都会发生提示的状态。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.allSupportHint]，在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.selectTrainingHint]中使用。
     * 返回true时，可从配置在该训练中的全部支援卡获得提示（技能等）。
     *
     * @param state 当前的模拟状态
     * @param position 对象训练
     * @return 若全员发生提示则为 true
     */
    fun isAllSupportHint(
        state: SimulationState,
        position: StatusType
    ): Boolean = false

    /**
     * [isAllSupportHint]为true时，返回是否为可获得提示的成员。
     * 默认以友人・团体以外的全部成员（包括嘉宾）为对象。
     *
     * @param state 当前的模拟状态
     * @param member 对象成员
     * @return 若为提示获得对象则为 true
     */
    fun isAllSupportHintTarget(
        state: SimulationState,
        member: MemberState,
    ): Boolean = !member.outingType

    /**
     * 返回失败率降低的剧本修正值。
     * 在[io.github.mee1080.umasim.simulation2.ActionPredictor.calcTrainingFailureRate]中使用。
     *
     * @param state 当前的模拟状态
     * @return 将失败率减轻百分之多少（例：返回 20 时，失败率变为 0.8 倍）
     */
    fun getFailureRateDown(
        state: SimulationState,
    ): Int = 0

    /**
     * 返回每个训练的失败率降低的剧本修正值。
     * 在[io.github.mee1080.umasim.simulation2.ActionPredictor.calcTrainingFailureRate]中使用。
     * 当修正值因训练种类或参加成员而变化时使用。默认为 [getFailureRateDown] 的值。
     *
     * @param state 当前的模拟状态
     * @param training 对象训练
     * @param member 参加训练的成员
     * @return 将失败率减轻百分之多少
     */
    fun getFailureRateDown(
        state: SimulationState,
        training: TrainingBase,
        member: List<MemberState>,
    ): Int = getFailureRateDown(state)

    /**
     * 返回体力消耗减轻的剧本修正值。
     * 在[io.github.mee1080.umasim.simulation2.Calculator.calcTrainingHp]中使用。
     *
     * @param scenarioStatus 当前的剧本属性
     * @return 将消耗体力减轻百分之多少
     */
    fun getHpCostDown(
        scenarioStatus: ScenarioStatus,
    ): Int = 0

    /**
     * 返回每个训练的体力消耗减轻的剧本修正值。
     * 在[io.github.mee1080.umasim.simulation2.Calculator.calcTrainingHp]中使用。
     * 当修正值因训练种类或参加成员而变化时使用。默认为 [getHpCostDown] 的值。
     *
     * @param info 训练的计算信息
     * @return 将消耗体力减轻百分之多少
     */
    fun getHpCostDown(
        info: CalcInfo,
    ): Int = info.scenarioStatus?.let { getHpCostDown(it) } ?: 0

    /**
     * 返回追加配置的成员数。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.additionalMemberCount]，在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.shuffleMember]中使用。
     * 用于想让同一支援卡同时出现在多个训练中等情况。
     *
     * @param state 当前的模拟状态
     * @return 追加配置的人数
     */
    fun getAdditionalMemberCount(
        state: SimulationState,
    ): Int = 0

    /**
     * 返回训练带来的羁绊提升量加成值。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.trainingRelationBonus]，在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.applyStatusAction]中使用。
     *
     * @param state 当前的模拟状态
     * @return 羁绊上升量的加算值
     */
    fun getTrainingRelationBonus(
        state: SimulationState,
    ): Int = 0

    /**
     * 返回显示提示图标的最少人数（保证值）。
     * 通过[io.github.mee1080.umasim.simulation2.SimulationState.forceHintCount]，在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.shuffleMember]中使用。
     *
     * @param state 当前的模拟状态
     * @return 保证提示发生的支援卡数量
     */
    fun getForceHintCount(
        state: SimulationState,
    ): Int = 0

    /**
     * 最终调整打乱后成员的配置。
     * 在[io.github.mee1080.umasim.simulation2.SimulationStateUpdater.shuffleMember]的最后（附近）调用。
     * 用于将剧本特有角色强制配置到特定训练，或根据条件覆写配置。
     *
     * @param state 当前的模拟状态
     * @param member 洗牌后的成员列表
     * @return 调整后的成员列表
     */
    fun modifyShuffledMember(
        state: SimulationState,
        member: List<MemberState>,
    ): List<MemberState> = member
}

/**
 * 向指定的训练逐一追加配置编成支援卡
 *
 * 从未配置的编成支援卡中以随机顺序选取，不足时从全部编成支援卡中选取。
 * 配置超过5人时移除客人。
 */
fun addSupportToTrainings(
    memberList: List<MemberState>,
    targetTypes: List<StatusType>,
): List<MemberState> {
    val supportMember = memberList.filter { !it.guest && !it.outingType }
    val candidates = supportMember.filter { it.positions.isEmpty() }.shuffled().toMutableList()
    val positionMap = buildMap {
        memberList.forEach { member ->
            member.positions.forEach { type ->
                getOrPut(type) { mutableListOf() }.add(member)
            }
        }
    }
    var newMemberList = memberList
    targetTypes.forEach { targetType ->
        val positioned = positionMap[targetType] ?: emptyList()
        val positionedSupport = positioned.filter { !it.guest }.map { it.index }.toSet()
        if (positionedSupport.size >= 5) return@forEach
        var targetIndex = candidates.indexOfFirst { !positionedSupport.contains(it.index) }
        if (targetIndex == -1 && candidates.size < 6) {
            candidates += supportMember.shuffled()
            targetIndex = candidates.indexOfFirst { !positionedSupport.contains(it.index) }
            if (targetIndex == -1) return@forEach
        }
        val target = candidates.removeAt(targetIndex)
        newMemberList = newMemberList.mapIf({ it.index == target.index }) {
            it.copy(additionalPosition = it.additionalPosition + targetType)
        }
        if (positioned.size >= 5) {
            val removeIndex = positioned.last { it.guest }.index
            newMemberList = newMemberList.mapIf({ it.index == removeIndex }) {
                it.copy(position = StatusType.NONE)
            }
        }
    }

    return newMemberList
}
