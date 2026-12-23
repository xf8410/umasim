package io.github.mee1080.umasim.ai

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.umasim.scenario.shuntaisai.*
import io.github.mee1080.umasim.simulation2.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 駿大祭剧本的AI
 *
 * 按每个行动以评估值（技能Pt1=3.0）计算结果候选的期望值并选择最大者
 */
open class ShuntaisaiActionSelector(
    vararg val options: Option = defaultOptions,
) : ActionSelector {

    companion object {
        const val DEBUG = false

        private val S = StatusType.SPEED
        private val H = StatusType.STAMINA
        private val P = StatusType.POWER
        private val G = StatusType.GUTS
        private val W = StatusType.WISDOM

        val defaultOptions = arrayOf(
            // 青少年级
            Option(
                speed = 0.94,
                stamina = 1.66,
                wisdom = 0.5,
                hp = 2.1,
                level = 27.5,
                levelUrgency = 169.0,
                teachings = listOf(
                    ShuntaisaiTeaching.JORYOKU,
                    ShuntaisaiTeaching.TAIRYOKU,
                    ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.TOKUI,
                    ShuntaisaiTeaching.KIZUNA,
                ),
            ),
            // 经典期
            Option(
                speed = 0.82,
                stamina = 1.87,
                power = 1.9,
                guts = 1.26,
                wisdom = 2.4,
                skillPt = 2.1,
                hp = 5.7,
                gauge = 103.0,
                level = 13.0,
                levelUrgency = 92.0,
                teachings = listOf(
                    ShuntaisaiTeaching.TOKKA,
                    ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.TAIRYOKU,
                    ShuntaisaiTeaching.JORYOKU,
                    ShuntaisaiTeaching.KENSAN,
                ),
                campTeachings = listOf(
                    ShuntaisaiTeaching.TOKKA,
                    ShuntaisaiTeaching.TAIRYOKU,
                    ShuntaisaiTeaching.KENSAN,
                    ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.JORYOKU,
                ),
                transforms = mapOf(
                    ShuntaisaiTeaching.TOKKA to ShuntaisaiTeaching.TOKUI,
                    ShuntaisaiTeaching.KENSAN to ShuntaisaiTeaching.KIZUNA,
                ),
            ),
            // 资深级
            Option(
                speed = 0.378,
                stamina = 1.22,
                power = 1.0,
                guts = 0.84,
                wisdom = 1.41,
                skillPt = 2.3,
                targetBonus = 0.25,
                hp = 6.8,
                gauge = 103.0,
                gaugeDecayTurns = 3,
                teachings = listOf(
                    ShuntaisaiTeaching.KYORYOKU,
                    ShuntaisaiTeaching.TOKKA,
                    ShuntaisaiTeaching.RYODO,
                    ShuntaisaiTeaching.FUKUTSU,
                    ShuntaisaiTeaching.KENSAN,
                ),
                campTeachings = listOf(
                    ShuntaisaiTeaching.KYORYOKU,
                    ShuntaisaiTeaching.TOKKA,
                    ShuntaisaiTeaching.KENSAN,
                    ShuntaisaiTeaching.FUKUTSU,
                    ShuntaisaiTeaching.RYODO,
                ),
                transforms = mapOf(
                    ShuntaisaiTeaching.FUKUTSU to ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.RYODO to ShuntaisaiTeaching.JORYOKU,
                    ShuntaisaiTeaching.KYORYOKU to ShuntaisaiTeaching.TAIRYOKU,
                ),
            ),
            // URA决赛
            Option(
                stamina = 1.5,
                power = 1.5,
                guts = 0.75,
                wisdom = 1.5,
                skillPt = 3.0,
                targetBonus = 5.0,
                risk = 2.1,
                relation = 0.0,
                outingRelation = 0.0,
                gauge = 0.0,
                level = 0.0,
                levelUrgency = 0.0,
            ),
        )

        /**
         * Runner.shuntaisaiHintSetting（提示优先）用设置（shuntaisai_hint_1前20次试行的中位数）
         */
        val hintOptions = arrayOf(
            // 青少年级
            defaultOptions[0].copy(
                speed = 1.61,
                stamina = 1.25,
                power = 2.34,
                guts = 2.93,
                wisdom = 1.16,
                hp = 4.3,
                level = 14.25,
                levelUrgency = 208.0,
                hintSkill = 44.5,
            ),
            // 经典期
            defaultOptions[1].copy(
                speed = 0.57,
                stamina = 2.14,
                power = 0.95,
                guts = 0.87,
                wisdom = 1.5,
                skillPt = 2.23,
                hp = 5.45,
                gauge = 103.0,
                level = 12.75,
                levelUrgency = 140.75,
                hintSkill = 60.0,
            ),
            // 资深级
            defaultOptions[2].copy(
                speed = 0.441,
                stamina = 1.285,
                power = 1.4,
                guts = 1.87,
                wisdom = 1.749,
                skillPt = 2.15,
                targetBonus = 0.375,
                hp = 7.7,
                gauge = 109.0,
                gaugeDecayTurns = 4,
                hintSkill = 29.0,
            ),
            // URA决赛
            defaultOptions[3].copy(
                guts = 3.325,
                targetBonus = 4.5,
                hintSkill = 128.0,
            ),
        ).map {
            it.copy(gutsCap = 2200, wisdomCap = 2400, skillHint = 6.5)
        }.toTypedArray()

        /**
         * Runner.shuntaisaiParamSetting（参数满值优先）用设置（shuntaisai_param_1前20次试行的中位数）
         */
        val paramOptions = arrayOf(
            // 青少年级
            defaultOptions[0].copy(
                speed = 0.91,
                stamina = 1.805,
                power = 1.92,
                guts = 3.5,
                wisdom = 1.12,
                hp = 3.7,
                level = 11.0,
                levelUrgency = 92.0,
                hintSkill = 21.5,
            ),
            // 经典期
            defaultOptions[1].copy(
                speed = 0.49,
                stamina = 1.12,
                power = 1.9,
                guts = 3.91,
                wisdom = 1.9,
                skillPt = 1.75,
                hp = 5.2,
                gauge = 95.5,
                level = 25.5,
                levelUrgency = 85.5,
                hintSkill = 61.5,
                campTeachings = listOf(
                    ShuntaisaiTeaching.KENSAN,
                    ShuntaisaiTeaching.TAIRYOKU,
                    ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.JORYOKU,
                    ShuntaisaiTeaching.TOKKA,
                ),
            ),
            // 资深级
            defaultOptions[2].copy(
                speed = 0.594,
                stamina = 1.175,
                power = 1.6,
                guts = 2.53,
                wisdom = 1.93,
                skillPt = 1.15,
                targetBonus = 0.8,
                hp = 7.3,
                gauge = 106.0,
                gaugeDecayTurns = 6,
                hintSkill = 32.0,
                teachings = listOf(
                    ShuntaisaiTeaching.RYODO,
                    ShuntaisaiTeaching.TOKKA,
                    ShuntaisaiTeaching.KYORYOKU,
                    ShuntaisaiTeaching.FUKUTSU,
                    ShuntaisaiTeaching.KENSAN,
                ),
                campTeachings = null,
                transforms = mapOf(
                    ShuntaisaiTeaching.FUKUTSU to ShuntaisaiTeaching.HINT,
                    ShuntaisaiTeaching.RYODO to ShuntaisaiTeaching.TAIRYOKU,
                    ShuntaisaiTeaching.KYORYOKU to ShuntaisaiTeaching.JORYOKU,
                ),
            ),
            // URA决赛
            defaultOptions[3].copy(
                guts = 1.5,
                targetBonus = 21.25,
                hintSkill = 45.5,
            ),
        ).map {
            it.copy(
                staminaCap = 2500,
                powerCap = 2400,
                gutsCap = 2200,
                wisdomCap = 2400,
                staminaTarget = 2500,
                powerTarget = 2400,
                gutsTarget = 2200,
                wisdomTarget = 2400,
                skillHint = 1.75,
            )
        }.toTypedArray()

        val defaultOption = defaultOptions[0]

        private val json = Json {
            ignoreUnknownKeys = false
            encodeDefaults = true
        }

        fun decodeOptions(serialized: String) = json.decodeFromString<Array<Option>>(serialized)

        fun encodeOptions(options: Array<Option>) = json.encodeToString(options)

        val defaultGenerator = object : ActionSelectorGenerator {
            override fun generateSelector() = ShuntaisaiActionSelector()
        }
    }

    /**
     * 评估值的单位为技能Pt1=3.0（Runner.shuntaisaiSetting的3倍）
     *
     * @param statusCapMargin 超过评价上限减去此值所得值的属性部分不评价
     * @param targetMargin 将必达线（xxxTarget）加上此值以内的部分作为必达部分评价
     * @param targetBonus 必达部分每1点属性的追加评价价值
     * @param statusCapMarginPerTurn 每剩余1回合的statusCapMargin追加量（今后预计的上升量）
     * @param hp 每1点体力的评价价值（超过最大体力的部分不评价）
     * @param hpKeep 行动后体力低于hpKeepThreshold时，每不足1点的扣分
     * @param risk 乘以评价价值为负的结果的倍率
     * @param relation 羁绊低于可触发友情训练值时，每张支援卡的评价价值（参加训练时）
     * @param gauge 每1点节目槽的评价价值
     * @param level 每1级节目Lv的评价价值
     * @param levelUrgency 下一次进度发表会大成功所缺的每1级节目Lv的追加评价价值
     * @param race 非目标比赛的追加评价价值
     * @param joryokuSupport 获得助力之援的评价价值
     * @param skillHint 每1级技能提示Lv的评价价值
     * @param hintSkill 获得未获得技能的提示时，每个技能的评价价值
     * @param hpDecayTurns 在URA总决赛（训练可恢复体力、失败率为0）前的这几个回合内，使体力的评价趋近于0
     * @param holdPractice 不执行节目练习、使槽保持在最大值的节目（为了将目标比赛等的槽上升转移到其他节目；大成功所需节目Lv不足的情况除外）
     * @param holdPracticePenalty 执行holdPractice的节目练习时的扣分
     * @param gaugeDecayTurns 在URA总决赛前的这几个回合内，使节目槽的评价趋近于0（为0时无衰减）
     * @param teachings 教导的分配（按训练种类顺序）
     * @param campTeachings 集训前更换时的教导分配（为null时与teachings相同）
     * @param transforms 转成的组合（新教导→消耗的教导）
     */
    @Serializable
    data class Option(
        val speed: Double = 2.0,
        val stamina: Double = 1.05,
        val power: Double = 1.0,
        val guts: Double = 0.98,
        val wisdom: Double = 0.98,
        val skillPt: Double = 2.1,
        val speedCap: Int = 3200,
        val staminaCap: Int = 2500,
        val powerCap: Int = 2400,
        val gutsCap: Int = Int.MAX_VALUE,
        val wisdomCap: Int = 2600,
        val statusCapMargin: Int = 100,
        val speedTarget: Int = 3200,
        val staminaTarget: Int = 2200,
        val powerTarget: Int = 2000,
        val gutsTarget: Int = 1400,
        val wisdomTarget: Int = 2000,
        val targetMargin: Int = 0,
        val targetBonus: Double = 0.0,
        val statusCapMarginPerTurn: Double = 0.0,
        val hp: Double = 3.0,
        val hpKeepThreshold: Int = 62,
        val hpKeep: Double = 5.6,
        val motivation: Double = 42.0,
        val risk: Double = 1.029,
        val relation: Double = 20.0,
        val outingRelation: Double = 30.0,
        val gauge: Double = 53.782,
        val level: Double = 17.15,
        val levelUrgency: Double = 105.0,
        val race: Double = -100.0,
        val joryokuSupport: Double = 30.0,
        val skillHint: Double = 7.0,
        val hintSkill: Double = 0.0,
        val hpDecayTurns: Int = 5,
        val holdPractice: List<StatusType> = emptyList(),
        val holdPracticePenalty: Double = 0.0,
        val gaugeDecayTurns: Int = 0,
        val teachings: List<ShuntaisaiTeaching> = emptyList(),
        val campTeachings: List<ShuntaisaiTeaching>? = null,
        val transforms: Map<ShuntaisaiTeaching, ShuntaisaiTeaching> = emptyMap(),
    ) : SerializableActionSelectorGenerator {

        fun weight(type: StatusType) = when (type) {
            StatusType.SPEED -> speed
            StatusType.STAMINA -> stamina
            StatusType.POWER -> power
            StatusType.GUTS -> guts
            StatusType.WISDOM -> wisdom
            StatusType.SKILL -> skillPt
            else -> 0.0
        }

        fun cap(type: StatusType) = when (type) {
            StatusType.SPEED -> speedCap
            StatusType.STAMINA -> staminaCap
            StatusType.POWER -> powerCap
            StatusType.GUTS -> gutsCap
            StatusType.WISDOM -> wisdomCap
            else -> Int.MAX_VALUE
        }

        fun target(type: StatusType) = when (type) {
            StatusType.SPEED -> speedTarget
            StatusType.STAMINA -> staminaTarget
            StatusType.POWER -> powerTarget
            StatusType.GUTS -> gutsTarget
            StatusType.WISDOM -> wisdomTarget
            else -> 0
        }

        override fun generateSelector() = ShuntaisaiActionSelector(this)
        override fun serialize() = serializer.encodeToString(this)
        override fun deserialize(serialized: String) = serializer.decodeFromString<Option>(serialized)
    }

    private fun optionAt(index: Int) = options[min(index, options.lastIndex)]

    private fun getOption(state: SimulationState) = optionAt(
        when {
            state.turn <= 24 -> 0
            state.turn <= 48 -> 1
            state.turn <= 72 -> 2
            else -> 3
        }
    )

    /**
     * 用于教导分配的设定（年末的传授・更换为下一年的设定）
     */
    private fun getTeachingOption(state: SimulationState) = optionAt(
        when {
            state.turn < 24 -> 0
            state.turn < 48 -> 1
            else -> 2
        }
    )

    override suspend fun select(state: SimulationState, selection: List<Action>): Action {
        return selectWithScore(state, selection).first
    }

    override suspend fun selectWithScore(
        state: SimulationState,
        selection: List<Action>,
    ): Triple<Action, List<Double>, Double> {
        val option = getOption(state)
        val context = Context(option, state)
        val scores = selection.map { calcScore(context, it) }
        var selectedIndex = scores.indices.maxBy { scores[it] }
        val selected = selection[selectedIndex]

        // 休息时可进行友人外出时则友人外出
        if (selected is Sleep) {
            val outingIndex = selection.indexOfFirst { it is Outing && it.support != null }
            if (outingIndex >= 0) selectedIndex = outingIndex
        }
        if (DEBUG) {
            println("turn ${state.turn}")
            selection.forEachIndexed { index, action -> println("  ${scores[index]} ${action.toShortString()}") }
            println("  -> ${selection[selectedIndex].name}")
        }
        return Triple(selection[selectedIndex], scores, scores[selectedIndex])
    }

    private class Context(
        val option: Option,
        val state: SimulationState,
    ) {
        val shuntaisaiStatus = state.shuntaisaiStatus

        val capMargin = option.statusCapMargin + (option.statusCapMarginPerTurn * (78 - state.turn)).toInt()

        val hpFactor = ((shuntaisaiFinalsStartTurn - 1 - state.turn).toDouble() / option.hpDecayTurns).coerceIn(0.0, 1.0)

        val gaugeDecay = if (option.gaugeDecayTurns <= 0) 1.0 else {
            ((shuntaisaiFinalsStartTurn - 1 - state.turn).toDouble() / option.gaugeDecayTurns).coerceIn(0.0, 1.0)
        }

        /**
         * 下一次进度发表会大成功所不足的演目Lv（考虑之后合宿结束带来的上升）
         */
        val levelDeficit: Map<StatusType, Int> = run {
            val status = shuntaisaiStatus ?: return@run emptyMap()
            val index = status.presentationResults.size
            if (index >= shuntaisaiGreatTargetLevel.size) return@run emptyMap()
            val deadline = listOf(24, 48, 68)[index]
            val target = shuntaisaiGreatTargetLevel[index]
            val campBonus = status.campTurns.count { status.isCampEnd(it) && it >= state.turn && it <= deadline }
            trainingType.associateWith { max(0, target - status.level(it) - campBonus) }
        }
    }

    private fun calcScore(context: Context, action: Action): Double {
        return when (action) {
            is ShuntaisaiAssignTeaching -> calcAssignTeachingScore(context, action)
            is ShuntaisaiTransformTeaching -> calcTransformTeachingScore(context, action)
            else -> {
                if (!action.turnChange) return 0.0
                val total = action.candidates.sumOf { it.second }.toDouble()
                action.candidates.sumOf { (result, rate) ->
                    calcResultScore(context, action, result) * rate / total
                } + calcActionBonus(context, action)
            }
        }
    }

    private fun calcAssignTeachingScore(context: Context, action: ShuntaisaiAssignTeaching): Double {
        val option = getTeachingOption(context.state)
        val status = context.shuntaisaiStatus
        val teachings = if (status?.isCampStartReassign(context.state.turn) == true) {
            option.campTeachings ?: option.teachings
        } else option.teachings
        val index = trainingType.indexOf(action.target)
        return if (teachings.getOrNull(index) == action.teaching) 1.0 else 0.0
    }

    private fun ShuntaisaiStatus.isCampStartReassign(turn: Int) = shuntaisaiCampStartTurns.contains(turn)

    private fun calcTransformTeachingScore(context: Context, action: ShuntaisaiTransformTeaching): Double {
        val option = getTeachingOption(context.state)
        return if (option.transforms[action.teaching] == action.consumed) 1.0 else 0.0
    }

    private fun calcResultScore(context: Context, action: Action, result: ActionResult): Double {
        val (option, state) = context.option to context.state
        val status = result.status
        val (hintStatus, hintLevel, hintSkills) = expectedHint(context, action)
        var score = calcStatusScore(context, state.status, status + hintStatus)
        score += hintLevel * option.skillHint
        score += hintSkills * option.hintSkill
        score += calcHpScore(option, state.status, status.hp) * context.hpFactor
        score += status.motivation * option.motivation
        if (result.success && action is Training) {
            score += action.support.sumOf {
                if (it.relation >= it.card.requiredRelation) 0.0 else {
                    if (it.outingType) option.outingRelation else option.relation
                }
            }
        }
        val param = result.scenarioActionParam as? ShuntaisaiActionParam
        if (param != null) {
            score += calcScenarioScore(context, action, param, result.success)
        }
        return if (score < 0) score * option.risk else score
    }

    private fun calcStatusScore(context: Context, current: Status, diff: Status): Double {
        val option = context.option
        var score = diff.skillPt * option.skillPt
        trainingType.forEach { type ->
            val value = diff.get(type)
            val currentValue = current.get(type)
            val target = option.target(type) + option.targetMargin
            if (value <= 0) {
                score += value * (option.weight(type) + if (currentValue <= target) option.targetBonus else 0.0)
            } else {
                // 必达部分为追加评估，之后到评估上限为止为通常评估
                val targetValue = min(value, max(0, target - currentValue))
                val rest = max(0, option.cap(type) - context.capMargin - currentValue - targetValue)
                score += targetValue * (option.weight(type) + option.targetBonus)
                score += min(value - targetValue, rest) * option.weight(type)
            }
        }
        return score
    }

    private fun calcHpScore(option: Option, current: Status, diff: Int): Double {
        val after = min(current.maxHp, current.hp + diff)
        var score = (after - current.hp) * option.hp
        if (after < option.hpKeepThreshold) {
            score -= (option.hpKeepThreshold - after) * option.hpKeep
        }
        return score
    }

    /**
     * 训练提示可获得的属性、技能提示Lv、未获得技能的提示获得数的期望值
     */
    private fun expectedHint(context: Context, action: Action): Triple<Status, Double, Double> {
        if (action !is Training) return Triple(Status(), 0.0, 0.0)
        val state = context.state
        val target = action.member.filter { it.hint }
        if (target.isEmpty()) return Triple(Status(), 0.0, 0.0)
        return if (state.allSupportHint(action.type)) {
            // 全部提示: 对每个对象支援卡从未获得技能中取(1+提示数提升)个，属性已由Calculator计算完毕
            val count = 1 + state.hintCountUp(action.type, action.member)
            val members = target.filter { state.isAllSupportHintTarget(it) }
            var hintLevel = 0.0
            var hintSkills = 0.0
            members.forEach { member ->
                val skills = min(count, member.unacquiredHintSkills(state.status))
                hintLevel += skills * min(5, 1 + member.card.hintLevel)
                hintSkills += skills
            }
            Triple(members.fold(Status()) { acc, member -> acc + member.card.hintStatus }, hintLevel, hintSkills)
        } else {
            // 随机1人份
            val baseCount = 1 + state.hintCountPlus + state.hintCountUp(action.type, action.member)
            var hintStatus = Status()
            var hintLevel = 0.0
            var hintSkills = 0.0
            target.forEach { member ->
                val available = member.availableHintSkills(state.status).size
                val (skillPicks, statusPicks) = expectedHintPicks(
                    baseCount + member.card.hintCountUp(member.relation),
                    available,
                )
                hintStatus += member.card.hintStatus.scale(statusPicks / target.size)
                hintLevel += skillPicks * member.averageHintLevelUp(state.status) / target.size
                if (available > 0) {
                    hintSkills += skillPicks * member.unacquiredHintSkills(state.status) / available / target.size
                }
            }
            Triple(hintStatus, hintLevel, hintSkills)
        }
    }

    /**
     * 每次提示从「未选择且Lv5未满的技能＋属性」中等概率选择时，(技能选择次数, 属性选择次数)的期望值
     */
    private fun expectedHintPicks(count: Int, skills: Int): Pair<Double, Double> {
        if (count <= 0) return 0.0 to 0.0
        if (skills <= 0) return 0.0 to count.toDouble()
        val skillRate = skills / (skills + 1.0)
        val (skillA, statusA) = expectedHintPicks(count - 1, skills - 1)
        val (skillB, statusB) = expectedHintPicks(count - 1, skills)
        return (skillRate * (1 + skillA) + (1 - skillRate) * skillB) to
                (skillRate * statusA + (1 - skillRate) * (1 + statusB))
    }

    private fun MemberState.availableHintSkills(status: Status) =
        card.skills.filter { status.skillHint.getOrElse(it) { 0 } < 5 }

    private fun MemberState.unacquiredHintSkills(status: Status) =
        card.skills.count { !status.skillHint.containsKey(it) }

    /**
     * 技能提示1次提升的Lv平均值（不含超过Lv5的部分）
     */
    private fun MemberState.averageHintLevelUp(status: Status): Double {
        val skills = availableHintSkills(status)
        if (skills.isEmpty()) return 0.0
        return skills.map { min(1 + card.hintLevel, 5 - status.skillHint.getOrElse(it) { 0 }) }.average()
    }

    private fun Status.scale(rate: Double) = Status(
        speed = (speed * rate).roundToInt(),
        stamina = (stamina * rate).roundToInt(),
        power = (power * rate).roundToInt(),
        guts = (guts * rate).roundToInt(),
        wisdom = (wisdom * rate).roundToInt(),
        skillPt = (skillPt * rate).roundToInt(),
    )

    private fun calcScenarioScore(
        context: Context,
        action: Action,
        param: ShuntaisaiActionParam,
        success: Boolean,
    ): Double {
        val option = context.option
        val status = context.shuntaisaiStatus ?: return 0.0
        var score = 0.0
        param.gaugeUp.forEach { (type, value) ->
            val up = min(value, shuntaisaiMaxGauge - status.gauge(type))
            // 即使演目Lv已达上限，由于演目练习本身很强也要评估
            if (up > 0) {
                score += up * (option.gauge * context.gaugeDecay +
                        (context.levelDeficit[type] ?: 0).coerceAtMost(1) * option.levelUrgency / shuntaisaiMaxGauge)
            }
        }
        val practice = param.practice
        if (practice != null && !status.isCamp && !status.isFinals &&
            option.holdPractice.contains(practice) && (context.levelDeficit[practice] ?: 0) == 0
        ) {
            score -= option.holdPracticePenalty
        }
        if (success && practice != null && !status.isCamp && status.level(practice) < status.maxLevel) {
            score += option.level
            if ((context.levelDeficit[practice] ?: 0) > 0) score += option.levelUrgency
        }
        if (success && param.joryokuSupport) {
            score += option.joryokuSupport
        }
        val additionalTarget = param.additionalPracticeTarget
        if (success && additionalTarget != null && param.additionalPracticeRate > 0) {
            val additional = calcStatusScore(
                context, context.state.status,
                Status(skillPt = shuntaisaiAdditionalPracticeSkillPt).add(additionalTarget to shuntaisaiAdditionalPracticeStatus),
            ) + shuntaisaiAdditionalPracticeHp * option.hp * context.hpFactor + option.gauge
            score += additional * param.additionalPracticeRate / 100.0
        }
        if (success && param.relationUp > 0) {
            val members = (action as? Training)?.support?.map { it.index } ?: emptyList()
            score += context.state.support.count {
                !members.contains(it.index) && it.relation < it.card.requiredRelation
            } * option.relation * 0.3
        }
        return score
    }

    /**
     * 不包含在结果候选中的效果
     */
    private fun calcActionBonus(context: Context, action: Action): Double {
        val option = context.option
        if (action is Race && !action.goal) return option.race
        val status = context.shuntaisaiStatus ?: return 0.0
        // 吾妻的外出: 最低的演目Lv+1
        if (action is Outing && action.support?.charaName == "吾妻") {
            val target = trainingType.minWithOrNull(compareBy({ status.level(it) }, { status.gauge(it) }))
            if (target != null && status.level(target) < status.maxLevel) {
                return option.level + if ((context.levelDeficit[target] ?: 0) > 0) option.levelUrgency else 0.0
            }
        }
        return 0.0
    }
}
