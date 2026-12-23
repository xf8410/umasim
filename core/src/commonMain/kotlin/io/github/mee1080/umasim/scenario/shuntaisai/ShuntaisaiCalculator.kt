package io.github.mee1080.umasim.scenario.shuntaisai

import io.github.mee1080.umasim.data.ExpectedStatus
import io.github.mee1080.umasim.data.RaceEntry
import io.github.mee1080.umasim.data.RaceGrade
import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.TrainingBase
import io.github.mee1080.umasim.data.trainingType
import io.github.mee1080.umasim.scenario.ScenarioCalculator
import io.github.mee1080.umasim.scenario.addSupportToTrainings
import io.github.mee1080.umasim.simulation2.*
import io.github.mee1080.utility.mapIf
import kotlin.math.min
import kotlin.random.Random

object ShuntaisaiCalculator : ScenarioCalculator {

    /**
     * 剧本提升量（上段）
     *
     * 主基础能力: floor(下段 * (1 + 友情加成合计) * (1 + 训练效果合计) * (1 + 主获得量提升合计)) - 下段
     * 副基础能力: floor(下段 * (1 + 友情加成合计) * (1 + 训练效果合计 + 副获得量提升合计)) - 下段
     * 技能Pt: floor(下段 * (1 + 友情加成合计) * (1 + 训练效果合计 + 技能Pt训练效果)) - 下段
     * 演目练习中基础能力+10
     */
    override fun calcScenarioStatus(
        info: Calculator.CalcInfo,
        base: Status,
        raw: ExpectedStatus,
        friendTraining: Boolean,
    ): Status {
        val shuntaisaiStatus = info.shuntaisaiStatus ?: return Status()
        val type = info.training.type
        val practice = shuntaisaiStatus.isPractice(type)
        val effect = shuntaisaiStatus.memberTeachingEffect(info.member)
        val practiceEffect = shuntaisaiStatus.practiceEffect(type)

        var friendBonus = 0
        var trainingEffect = shuntaisaiStatus.joryokuSupportEffect
        var mainStatusUp = effect.mainStatusUp
        var skillPtTrainingEffect = 0
        var statusLimit = 100 + effect.statusLimitUp
        // TODO 不明特化的获得上限提升是否也适用于技能Pt
        var skillPtLimit = 100 + effect.statusLimitUp
        if (friendTraining) {
            friendBonus += shuntaisaiStatus.presentationBonus.friendBonus + effect.friendBonus
        } else {
            trainingEffect += effect.nonFriendTrainingEffect
        }
        if (practice) {
            if (friendTraining) {
                friendBonus += practiceEffect.friendBonus + effect.practiceFriendBonus
            }
            trainingEffect += effect.practiceTrainingEffect
            mainStatusUp += effect.practiceMainStatusUp
            if (shuntaisaiStatus.allTypeBonus) {
                skillPtTrainingEffect += practiceEffect.allTypeSkillPtTrainingEffect
                statusLimit += practiceEffect.allTypeStatusLimitUp
                skillPtLimit += practiceEffect.allTypeSkillPtLimitUp
            }
        }
        val practiceStatusUp = if (practice) practiceEffect.statusUp else 0

        if (Calculator.DEBUG) {
            println("shuntaisai: type=$type practice=$practice friendBonus=$friendBonus trainingEffect=$trainingEffect mainStatusUp=$mainStatusUp subStatusUp=${effect.subStatusUp} skillPtTrainingEffect=$skillPtTrainingEffect")
        }

        fun calcValue(baseValue: Int, rate1: Int, rate2: Int): Int {
            return (baseValue.toLong() * (100 + friendBonus) * rate1 * rate2 / 1000000L).toInt() - baseValue
        }

        fun calcSingleStatus(target: StatusType): Int {
            val value = if (target == type) {
                calcValue(base.get(target), 100 + trainingEffect, 100 + mainStatusUp)
            } else {
                // 副获得量提升（两道之教诲）加算到训练效果中
                calcValue(base.get(target), 100 + trainingEffect + effect.subStatusUp, 100)
            }
            return min(value, statusLimit) + practiceStatusUp
        }

        return Status(
            speed = calcSingleStatus(StatusType.SPEED),
            stamina = calcSingleStatus(StatusType.STAMINA),
            power = calcSingleStatus(StatusType.POWER),
            guts = calcSingleStatus(StatusType.GUTS),
            wisdom = calcSingleStatus(StatusType.WISDOM),
            skillPt = min(calcValue(base.skillPt, 100 + trainingEffect + skillPtTrainingEffect, 100), skillPtLimit),
        )
    }

    override fun updateScenarioTurn(state: SimulationState): SimulationState {
        return state.updateShuntaisaiStatus {
            copy(turn = state.turn)
        }
    }

    override fun predictScenarioActionParams(
        state: SimulationState,
        baseActions: List<Action>,
    ): List<Action> {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return baseActions
        // 目标比赛+4，休息、外出、目标外比赛+1（从演目Lv与量表较低的演目开始依次）
        val lowestParam = ShuntaisaiActionParam(gaugeUp = shuntaisaiStatus.calcLowestGaugeUp(1))
        val goalRaceParam = ShuntaisaiActionParam(gaugeUp = shuntaisaiStatus.calcLowestGaugeUp(4))
        return baseActions.map { action ->
            when (action) {
                is Training -> {
                    val param = calcTrainingParam(shuntaisaiStatus, action)
                    val candidates = action.addScenarioActionParam(param)
                    action.copy(
                        candidates = if (shuntaisaiStatus.isFinals) {
                            // URA决赛：训练时体力+30、干劲+1
                            candidates.mapIf({ it.first.success }) {
                                (it.first as StatusActionResult).copy(
                                    status = it.first.status + shuntaisaiFinalsTrainingStatus
                                ) to it.second
                            }
                        } else candidates
                    )
                }

                is Race -> action.copy(
                    result = action.result.addScenarioActionParam(if (action.goal) goalRaceParam else lowestParam)
                )

                is Sleep -> action.copy(candidates = action.addScenarioActionParam(lowestParam))
                is Outing -> action.copy(candidates = action.addScenarioActionParam(lowestParam))

                else -> action
            }
        }
    }

    /**
     * 每1名参加练习的演目负责人，负责演目的量表+1，友情则+2（剧本关联角色为固定的负责演目）
     *
     * 演目练习中量表不上升（合宿中全部为演目练习）
     */
    fun calcTrainingParam(shuntaisaiStatus: ShuntaisaiStatus, action: Training): ShuntaisaiActionParam {
        val practice = shuntaisaiStatus.isPractice(action.type)
        val gaugeUp = mutableMapOf<StatusType, Int>()
        if (!practice) action.member.forEach { member ->
            val type = member.shuntaisaiPerformance ?: return@forEach
            gaugeUp[type] = (gaugeUp[type] ?: 0) + if (member.isFriendTraining(action.type)) 2 else 1
        }
        val effect = shuntaisaiStatus.memberTeachingEffect(action.member)
        return ShuntaisaiActionParam(
            gaugeUp = gaugeUp,
            practice = if (practice) action.type else null,
            training = true,
            joryokuSupport = practice && effect.joryokuSupport,
            relationUp = effect.relationBonus,
            additionalPracticeTarget = action.type,
            additionalPracticeRate = effect.additionalPracticeRate,
        )
    }

    fun applyScenarioActionParam(state: SimulationState, action: Action, param: ShuntaisaiActionParam): SimulationState {
        var newState = state.updateShuntaisaiStatus {
            (param.practice?.let { executePractice(it) } ?: this)
                .addGauges(param.gaugeUp)
                .let { if (param.training) it.updateJoryokuSupport(param.joryokuSupport) else it }
        }
        // 羁绊的教导: 全编成支援卡的羁绊量表上升
        // 参加的支援卡与通常的羁绊上升合并计算（爱娇的修正已在训练的羁绊上升一侧适用）
        if (param.relationUp > 0) {
            val memberIndices = (action as? Training)?.member?.map { it.index } ?: emptyList()
            newState = newState.copy(member = newState.member.mapIf({ !it.guest }) {
                it.addRelation(param.relationUp + if (memberIndices.contains(it.index)) 0 else newState.charmBonus)
            })
        }
        val additionalPracticeTarget = param.additionalPracticeTarget
        if (additionalPracticeTarget != null && Random.nextInt(100) < param.additionalPracticeRate) {
            newState = newState.applyAdditionalPractice(additionalPracticeTarget)
        }
        return newState
    }

    /**
     * 研鑽的教导: 追加练习
     *
     * 选择上面的选项（体力-5、直前训练对象+20、SP+20、节目Lv较低的节目的槽+1）
     * 忽略理事长羁绊、解除不良状态
     */
    private fun SimulationState.applyAdditionalPractice(target: StatusType): SimulationState {
        return addStatus(
            Status(skillPt = shuntaisaiAdditionalPracticeSkillPt, hp = shuntaisaiAdditionalPracticeHp)
                .add(target to shuntaisaiAdditionalPracticeStatus)
        ).updateShuntaisaiStatus { addLowestGauge() }
    }

    fun applyScenarioAction(state: SimulationState, result: ShuntaisaiActionResult): SimulationState {
        return when (result) {
            is ShuntaisaiAssignTeachingResult -> state.updateShuntaisaiStatus {
                assignTeaching(result.teaching, result.target, result.transformedFrom)
            }

            is ShuntaisaiTransformTeachingResult -> state.updateShuntaisaiStatus {
                transformTeaching(result.teaching, result.target)
            }
        }
    }

    /**
     * 配置的调整
     *
     * * 各节目负责人出现在节目练习中
     * * 吾妻会出现在4人以下的节目练习中随机一处（会从原配置处移动）
     * * 协力的教诲: 节目负责人的编成支援卡还会额外出现在另一处练习
     * * 羁绊的教诲的转成效果: 合宿期间，节目负责人的编成支援卡还会额外出现在另一处练习
     * * URA决赛: 所有节目练习中编成支援卡+1
     * * 节目练习（支援卡类型5种以上）: 除友人与团体外，所有编成支援卡都发生提示
     */
    override fun modifyShuffledMember(
        state: SimulationState,
        member: List<MemberState>,
    ): List<MemberState> {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return member
        var newMember = member
        fun count(type: StatusType) = newMember.count { it.positions.contains(type) }
        fun removePosition(target: MemberState, type: StatusType) {
            newMember = newMember.mapIf({ it.index == target.index }) {
                if (it.position == type) {
                    it.copy(position = StatusType.NONE)
                } else {
                    it.copy(additionalPosition = it.additionalPosition - type)
                }
            }
        }

        val practiceTypes = trainingType.filter { shuntaisaiStatus.isPractice(it) }
        practiceTypes.forEach { type ->
            newMember = newMember.mapIf({ it.shuntaisaiPerformance == type }) {
                it.copy(position = type, additionalPosition = it.additionalPosition - type)
            }
        }
        practiceTypes.forEach { type ->
            while (count(type) > 5) {
                val positioned = newMember.filter { it.positions.contains(type) }
                removePosition(positioned.firstOrNull { it.shuntaisaiPerformance != type } ?: positioned.last(), type)
            }
        }

        val azuma = newMember.firstOrNull { !it.guest && it.charaName == "吾妻" }
        if (azuma != null) {
            practiceTypes.filter { azuma.positions.contains(it) || count(it) <= 4 }.randomOrNull()?.let { type ->
                newMember = newMember.mapIf({ it.index == azuma.index }) {
                    it.copy(position = type, additionalPosition = emptySet())
                }
            }
        }

        trainingType.forEach { type ->
            val effect = shuntaisaiStatus.teachingEffect(type)
            val addMember = effect.addMember + if (shuntaisaiStatus.isCamp) effect.campAddMember else 0
            repeat(addMember) {
                val target = newMember
                    .filter { !it.guest && it.shuntaisaiPerformance == type && it.position != StatusType.NONE && it.additionalPosition.isEmpty() }
                    .randomOrNull() ?: return@repeat
                val additionalType = trainingType.filter { !target.positions.contains(it) && count(it) < 5 }
                    .randomOrNull() ?: return@repeat
                newMember = newMember.mapIf({ it.index == target.index }) {
                    it.copy(additionalPosition = it.additionalPosition + additionalType)
                }
            }
        }

        if (shuntaisaiStatus.isFinals) {
            newMember = addSupportToTrainings(newMember, practiceTypes)
        }

        if (shuntaisaiStatus.allTypeBonus) {
            newMember = newMember.mapIf({ member ->
                !member.guest && !member.outingType && member.positions.any { practiceTypes.contains(it) }
            }) {
                it.copy(supportState = it.supportState?.copy(hintIcon = true))
            }
        }
        return newMember
    }

    /**
     * 演目练习使用专用的基本上升量
     */
    override fun getTraining(state: SimulationState, trainingType: StatusType): TrainingBase? {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return null
        if (!shuntaisaiStatus.isPractice(trainingType)) return null
        return shuntaisaiStatus.practiceTraining(trainingType)
    }

    /**
     * 得意率的教导: 分配了教导的演目负责人的得意率提升
     */
    override fun getMemberSpecialityRateUp(state: SimulationState, member: MemberState): Int {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return 0
        val teachingSpecialityRate = member.shuntaisaiPerformance?.let { shuntaisaiStatus.teachingEffect(it).specialityRate } ?: 0
        return teachingSpecialityRate + shuntaisaiStatus.presentationBonus.specialityRate
    }

    /**
     * 提示之教诲: 分配了教诲的节目担当的提示发生率提升
     */
    override fun getHintFrequencyUp(state: SimulationState, member: MemberState): Int {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return 0
        val teachingHintRate = member.shuntaisaiPerformance?.let { shuntaisaiStatus.teachingEffect(it).hintRate } ?: 0
        return teachingHintRate + shuntaisaiStatus.presentationBonus.hintRate
    }

    /**
     * 提示之教诲的转成效果: 节目练习提示事件中获得的提示个数+1
     */
    override fun getHintCountUp(state: SimulationState, position: StatusType, member: List<MemberState>): Int {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return 0
        if (!shuntaisaiStatus.isPractice(position)) return 0
        return shuntaisaiStatus.memberTeachingEffect(member).practiceHintCountUp
    }

    /**
     * 演目练习（支援卡类型5种以上、演目Lv4以上）: 全部技能提示事件的效果发动
     *
     * 演目Lv3以下仅发生技能提示事件（用[modifyShuffledMember]显示技能提示图标）
     */
    override fun isAllSupportHint(state: SimulationState, position: StatusType): Boolean {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return false
        return shuntaisaiStatus.allTypeBonus && shuntaisaiStatus.isPractice(position) &&
                shuntaisaiStatus.practiceEffect(position).allTypeAllHintEffect
    }

    /**
     * 演目练习的全部技能提示事件发动对象为除友人・团体・客人外的编成支援卡
     */
    override fun isAllSupportHintTarget(state: SimulationState, member: MemberState): Boolean {
        return !member.guest && !member.outingType
    }

    /**
     * * URA决赛: 失败率降低100%
     * * 不屈的教诲: 在节目负责人参加的训练中，体力在一定以上时失败率降低100%
     */
    override fun getFailureRateDown(state: SimulationState, training: TrainingBase, member: List<MemberState>): Int {
        val shuntaisaiStatus = state.shuntaisaiStatus ?: return 0
        if (shuntaisaiStatus.isFinals) return 100
        val hp = shuntaisaiStatus.memberTeachingEffect(member).failureRateDownHp ?: return 0
        return if (state.status.hp >= hp) 100 else 0
    }

    /**
     * 体力之教诲: 节目担当参加的训练体力消耗降低
     */
    override fun getHpCostDown(info: Calculator.CalcInfo): Int {
        val shuntaisaiStatus = info.shuntaisaiStatus ?: return 0
        val effect = shuntaisaiStatus.memberTeachingEffect(info.member)
        return effect.hpCostDown + if (shuntaisaiStatus.isPractice(info.training.type)) effect.practiceHpCostDown else 0
    }

    /**
     * * 目标比赛（URA决赛以外）: 5项属性+5、SP+72
     * * 駿大祭加成效果的比赛加成
     */
    override fun calcBaseRaceStatus(state: SimulationState, race: RaceEntry, goal: Boolean): Status? {
        val raceBonus = state.totalRaceBonus + (state.shuntaisaiStatus?.presentationBonus?.raceBonus ?: 0)
        return if (goal && race.grade != RaceGrade.FINALS) {
            state.raceStatus(5, 5, 72, raceBonus)
        } else {
            state.defaultBaseRaceStatus(race, goal, raceBonus)
        }
    }

    /**
     * 休息变为夏合宿版仅限本来的夏合宿期间（青年期駿大祭合宿、目标比赛导致的延长期间为通常休息）
     */
    override fun predictSleep(state: SimulationState): Array<Action>? {
        return if (state.isLevelUpTurn && !shuntaisaiSummerCampTurns.contains(state.turn)) {
            state.predictNormalSleep()
        } else null
    }
}
