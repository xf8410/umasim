package io.github.mee1080.umasim.scenario.shuntaisai

import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.umasim.scenario.Scenario
import io.github.mee1080.umasim.simulation2.MemberState
import io.github.mee1080.umasim.simulation2.ScenarioMemberState
import io.github.mee1080.umasim.simulation2.ScenarioStatus
import io.github.mee1080.umasim.simulation2.SimulationState
import kotlin.math.max
import kotlin.math.min

/**
 * @param performance 负责的节目（未分配时为null）
 */
data class ShuntaisaiMemberState(
    val performance: StatusType? = null,
) : ScenarioMemberState(Scenario.SHUNTAISAI) {
    override fun toShortString() = "ShuntaisaiMemberState(performance=$performance)"
}

/**
 * 担当演目
 *
 * 若已分配则为该演目，若未分配则剧本关联角色为固定演目，其他情况为支援卡的类型
 */
val MemberState.shuntaisaiPerformance: StatusType?
    get() = (scenarioState as? ShuntaisaiMemberState)?.performance ?: defaultShuntaisaiPerformance

private val MemberState.defaultShuntaisaiPerformance: StatusType?
    get() = (if (isScenarioLink) shuntaisaiLinkPerformance[charaName] else null)
        ?: card.type.takeIf { trainingType.contains(it) }

/**
 * 编成支援卡的负责演目分配
 *
 * * 剧本联动角色为固定节目
 * * 除此之外是支援卡类型的节目，但每个节目最多[shuntaisaiMaxSupportPerPerformance]人
 * * 溢出的支援卡按[shuntaisaiOverflowPerformances]的顺序分配到有空位的节目
 *   * 溢出支援卡的选择为随机
 */
fun assignShuntaisaiPerformances(member: List<MemberState>): Map<Int, StatusType> {
    val result = mutableMapOf<Int, StatusType>()
    member.forEach {
        if (it.guest || !it.isScenarioLink) return@forEach
        val performance = shuntaisaiLinkPerformance[it.charaName] ?: return@forEach
        result[it.index] = performance
    }
    fun count(type: StatusType) = result.values.count { it == type }
    member.filter { !it.guest && !result.containsKey(it.index) && trainingType.contains(it.card.type) }
        .shuffled()
        .forEach {
            val candidates = listOf(it.card.type) + shuntaisaiOverflowPerformances.getValue(it.card.type)
            val target = candidates.firstOrNull { type -> count(type) < shuntaisaiMaxSupportPerPerformance }
                ?: trainingType.firstOrNull { type -> count(type) < shuntaisaiMaxSupportPerPerformance }
                ?: it.card.type
            result[it.index] = target
        }
    return result
}

/**
 * 嘉宾（编成外节目担当）负责的节目
 *
 * 各演目各分配1人，其余从负责人数较少的演目（人数相同时为最前面）开始依次分配
 */
fun calcShuntaisaiGuestPerformances(currentCounts: Map<StatusType, Int>, guestCount: Int): List<StatusType> {
    val counts = trainingType.associateWith { currentCounts[it] ?: 0 }.toMutableMap()
    val result = mutableListOf<StatusType>()
    repeat(guestCount) { index ->
        val target = if (index < trainingType.size) trainingType[index] else {
            trainingType.minBy { counts.getValue(it) }
        }
        counts[target] = counts.getValue(target) + 1
        result += target
    }
    return result
}

fun SimulationState.updateShuntaisaiStatus(update: ShuntaisaiStatus.() -> ShuntaisaiStatus): SimulationState {
    val shuntaisaiStatus = this.shuntaisaiStatus ?: return this
    return copy(scenarioStatus = shuntaisaiStatus.update())
}

/**
 * 分配给演目的教导
 *
 * @param transformedFrom 转成中消耗的教导（效果变为转成效果）
 */
data class ShuntaisaiTeachingSlot(
    val teaching: ShuntaisaiTeaching,
    val transformedFrom: ShuntaisaiTeaching? = null,
) {
    fun effect(level: Int) =
        teaching.effect(level) + (transformedFrom?.transformEffect ?: ShuntaisaiTeachingEffect.Empty)

    val displayName
        get() = if (transformedFrom == null) teaching.displayName else {
            "${teaching.displayName}(${transformedFrom.displayName})"
        }
}

/**
 * 保持駿大祭剧本固有状态的类。
 *
 * @param joryokuSupportCount 助力之援的剩余次数
 * @param campTurns 骏大祭集训的回合（包括因目标比赛而延长的部分）
 * @param reassigningTeachings 教导更换中、更换前的分配（非更换中时为空）
 */
data class ShuntaisaiStatus(
    val turn: Int = 1,
    val campTurns: List<Int> = shuntaisaiCampTurns,
    val maxLevel: Int = shuntaisaiDefaultMaxLevel,
    val gauges: Map<StatusType, Int> = trainingType.associateWith { 0 },
    val levels: Map<StatusType, Int> = trainingType.associateWith { 1 },
    val teachings: Map<StatusType, ShuntaisaiTeachingSlot> = emptyMap(),
    val reassigningTeachings: Map<StatusType, ShuntaisaiTeachingSlot> = emptyMap(),
    val presentationResults: List<ShuntaisaiPresentationResult> = emptyList(),
    val presentationBonus: ShuntaisaiPresentationBonus = ShuntaisaiPresentationBonus.Initial,
    val supportTypeCount: Int = 0,
    val joryokuSupportCount: Int = 0,
) : ScenarioStatus {

    override fun toShortString() = buildString {
        append("演目Lv: ${trainingType.joinToString("/") { "${levels[it]}" }}")
        append(", ゲージ: ${trainingType.joinToString("/") { "${gauges[it]}" }}")
        append(", 教え: ${trainingType.joinToString("/") { teachings[it]?.displayName ?: "-" }}")
        if (joryokuSupportCount > 0) {
            append(", 助力の支え: $joryokuSupportCount")
        }
        if (presentationResults.isNotEmpty()) {
            append(", 発表会: ${presentationResults.joinToString("/") { it.displayName }}")
        }
    }

    val period = (turn - 1) / 24

    val isCamp get() = campTurns.contains(turn)

    /**
     * 是否为合宿最终回合
     */
    fun isCampEnd(turn: Int) = campTurns.contains(turn) && !campTurns.contains(turn + 1)

    val isFinals get() = turn >= shuntaisaiFinalsStartTurn

    val minLevel get() = levels.values.minOrNull() ?: 0

    fun gauge(type: StatusType) = gauges[type] ?: 0

    fun level(type: StatusType) = levels[type] ?: 0

    fun isGaugeMax(type: StatusType) = gauge(type) >= shuntaisaiMaxGauge

    /**
     * 是否变为演目练习
     */
    fun isPractice(type: StatusType) = trainingType.contains(type) && (isCamp || isFinals || isGaugeMax(type))

    /**
     * 分配给演目的教导效果（根据演目Lv的值）
     */
    fun teachingEffect(type: StatusType) =
        teachings[type]?.effect(level(type)) ?: ShuntaisaiTeachingEffect.Empty

    /**
     * 训练参加成员带来的教诲效果
     *
     * 每1名演目负责人，加算分配给负责演目的教导效果
     */
    fun memberTeachingEffect(member: List<MemberState>): ShuntaisaiTeachingEffect {
        return member.fold(ShuntaisaiTeachingEffect.Empty) { acc, memberState ->
            val type = memberState.shuntaisaiPerformance
            if (type != null) acc + teachingEffect(type) else acc
        }
    }

    fun practiceEffect(type: StatusType) = shuntaisaiPracticeEffect(level(type))

    /**
     * 演目练习的基本上升量（由时期决定，显示上的训练Lv为演目Lv）
     */
    fun practiceTraining(type: StatusType) =
        shuntaisaiPracticeTraining(type, period, level(type))

    /**
     * 编成5种以上支援卡类型时节目练习效果是否有效
     */
    val allTypeBonus get() = supportTypeCount >= 5

    val joryokuSupportEffect get() = if (joryokuSupportCount > 0) shuntaisaiJoryokuSupportEffect else 0

    fun teachingTarget(teaching: ShuntaisaiTeaching) = teachings.entries.firstOrNull { it.value.teaching == teaching }?.key

    /**
     * 演目量表上升
     */
    fun addGauge(type: StatusType, value: Int): ShuntaisaiStatus {
        if (value <= 0 || !trainingType.contains(type)) return this
        return copy(gauges = gauges + (type to min(shuntaisaiMaxGauge, gauge(type) + value)))
    }

    fun addGauges(values: Map<StatusType, Int>): ShuntaisaiStatus {
        return values.entries.fold(this) { status, (type, value) -> status.addGauge(type, value) }
    }

    /**
     * 演目Lv与量表最低的演目（同值时为最前面），量表最大的演目除外
     */
    fun lowestGaugeTarget(): StatusType? {
        return trainingType.filter { !isGaugeMax(it) }.minWithOrNull(compareBy({ level(it) }, { gauge(it) }))
    }

    /**
     * 从演目Lv与量表较低的演目开始依次量表上升1
     */
    fun addLowestGauge(count: Int = 1): ShuntaisaiStatus {
        var status = this
        repeat(count) {
            val target = status.lowestGaugeTarget() ?: return status
            status = status.addGauge(target, 1)
        }
        return status
    }

    /**
     * 由[addLowestGauge]带来的计量条上升量
     */
    fun calcLowestGaugeUp(count: Int): Map<StatusType, Int> {
        val added = addLowestGauge(count)
        return trainingType.associateWith { added.gauge(it) - gauge(it) }.filterValues { it > 0 }
    }

    fun levelUp(type: StatusType, value: Int = 1): ShuntaisaiStatus {
        return copy(levels = levels + (type to min(maxLevel, level(type) + value)))
    }

    /**
     * 最低的演目Lv+1（吾妻外出）
     *
     * 演目Lv相同时为量表较低的演目，量表也相同时为最前面
     */
    fun levelUpLowest(): ShuntaisaiStatus {
        val target = trainingType.minWithOrNull(compareBy({ level(it) }, { gauge(it) })) ?: return this
        return levelUp(target)
    }

    /**
     * 全演目Lv+1（合宿終了時）
     */
    fun levelUpAll(): ShuntaisaiStatus {
        return trainingType.fold(this) { status, type -> status.levelUp(type) }
    }

    /**
     * 演目稽古実行
     *
     * 合宿中演目Lv不上升，量表也不重置（合宿结束后全演目Lv+1）
     */
    fun executePractice(type: StatusType): ShuntaisaiStatus {
        if (!isPractice(type) || isCamp) return this
        return levelUp(type).copy(gauges = gauges + (type to 0))
    }

    /**
     * 训练执行时助力的支撑的消耗与获得
     */
    fun updateJoryokuSupport(gain: Boolean): ShuntaisaiStatus {
        return copy(
            joryokuSupportCount = if (gain) shuntaisaiJoryokuSupportCount else max(0, joryokuSupportCount - 1),
        )
    }

    fun assignTeaching(
        teaching: ShuntaisaiTeaching,
        target: StatusType,
        transformedFrom: ShuntaisaiTeaching? = null,
    ): ShuntaisaiStatus {
        return copy(teachings = teachings + (target to ShuntaisaiTeachingSlot(teaching, transformedFrom)))
    }

    fun transformTeaching(teaching: ShuntaisaiTeaching, target: StatusType): ShuntaisaiStatus {
        val consumed = teachings[target]?.teaching
        return copy(teachings = teachings + (target to ShuntaisaiTeachingSlot(teaching, consumed)))
    }

    /**
     * 分配了可通过转成消耗的教导的演目
     *
     * 只能消耗未转成的初级教导
     */
    fun transformTargets(teaching: ShuntaisaiTeaching): List<StatusType> {
        return trainingType.filter {
            val slot = teachings[it]
            slot == null || (slot.transformedFrom == null && slot.teaching.period == 0 && teaching.period > 0)
        }
    }

    fun judgePresentation(index: Int): ShuntaisaiPresentationResult {
        return if (minLevel >= shuntaisaiGreatTargetLevel[index]) {
            ShuntaisaiPresentationResult.GREAT_SUCCESS
        } else {
            ShuntaisaiPresentationResult.SUCCESS
        }
    }
}
