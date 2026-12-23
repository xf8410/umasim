package io.github.mee1080.umasim.simulation2

import io.github.mee1080.umasim.data.Chara
import io.github.mee1080.umasim.data.StatusType
import io.github.mee1080.umasim.data.SupportCard
import io.github.mee1080.umasim.scenario.Scenario
import io.github.mee1080.umasim.scenario.ScenarioEvents
import kotlin.math.roundToInt

object Runner {

    val shortEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1200),
        StatusType.STAMINA to (1.4 to 400),
        StatusType.POWER to (1.2 to 1200),
        StatusType.GUTS to (0.8 to 600),
        StatusType.WISDOM to (0.9 to 1000),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val gmShortEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1900),
        StatusType.STAMINA to (1.4 to 450),
        StatusType.POWER to (1.0 to 1500),
        StatusType.GUTS to (0.9 to 1250),
        StatusType.WISDOM to (0.85 to 1250),
        StatusType.SKILL to (1.0 to 3200),
    )

    val mileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1600),
        StatusType.STAMINA to (1.4 to 700),
        StatusType.POWER to (1.2 to 1200),
        StatusType.GUTS to (0.6 to 600),
        StatusType.WISDOM to (0.9 to 1200),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val grandLiveMileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 2000),
        StatusType.STAMINA to (1.4 to 600),
        StatusType.POWER to (1.0 to 1100),
        StatusType.GUTS to (0.8 to 800),
        StatusType.WISDOM to (0.8 to 1100),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val gmMileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1800),
        StatusType.STAMINA to (1.4 to 600),
        StatusType.POWER to (1.0 to 1500),
        StatusType.GUTS to (0.9 to 1200),
        StatusType.WISDOM to (0.9 to 1200),
        StatusType.SKILL to (1.0 to 3200),
    )

    val middleEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1200),
        StatusType.STAMINA to (1.4 to 800),
        StatusType.POWER to (1.0 to 1150),
        StatusType.GUTS to (0.8 to 600),
        StatusType.WISDOM to (0.9 to 1000),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val longEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1200),
        StatusType.STAMINA to (1.4 to 1000),
        StatusType.POWER to (1.0 to 1100),
        StatusType.GUTS to (0.8 to 600),
        StatusType.WISDOM to (0.9 to 1000),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val grandLiveLongEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 2000),
        StatusType.STAMINA to (1.4 to 1000),
        StatusType.POWER to (1.0 to 1100),
        StatusType.GUTS to (0.8 to 700),
        StatusType.WISDOM to (0.7 to 1000),
        StatusType.SKILL to (0.4 to Int.MAX_VALUE),
    )

    val gmMiddleEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1800),
        StatusType.STAMINA to (1.4 to 900),
        StatusType.POWER to (1.0 to 1400),
        StatusType.GUTS to (0.7 to 1200),
        StatusType.WISDOM to (1.0 to 1200),
        StatusType.SKILL to (1.0 to 3200),
    )

    val gmLongEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 1800),
        StatusType.STAMINA to (1.4 to 1200),
        StatusType.POWER to (1.0 to 1200),
        StatusType.GUTS to (0.7 to 1200),
        StatusType.WISDOM to (1.0 to 1200),
        StatusType.SKILL to (0.8 to 3200),
    )

    val lArcFlatEvaluateSetting = mapOf(
        StatusType.SPEED to (1.0 to 2000),
        StatusType.STAMINA to (1.0 to 2000),
        StatusType.POWER to (1.0 to 1800),
        StatusType.GUTS to (1.0 to 1800),
        StatusType.WISDOM to (1.0 to 1400),
        StatusType.SKILL to (1.0 to 3600),
    )

    val lArcMileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.2 to 2000),
        StatusType.STAMINA to (1.0 to 750),
        StatusType.POWER to (1.0 to 1800),
        StatusType.GUTS to (1.0 to 1200),
        StatusType.WISDOM to (1.0 to 1300),
        StatusType.SKILL to (0.8 to 3600),
    )

    val lArcMiddleEvaluateSetting = mapOf(
        StatusType.SPEED to (1.0 to 2000),
        StatusType.STAMINA to (1.0 to 1250),
        StatusType.POWER to (1.0 to 1800),
        StatusType.GUTS to (0.8 to 1200),
        StatusType.WISDOM to (1.0 to 1300),
        StatusType.SKILL to (0.8 to 3600),
    )

    val lArcLongEvaluateSetting = mapOf(
        StatusType.SPEED to (1.3 to 2000),
        StatusType.STAMINA to (1.3 to 1600),
        StatusType.POWER to (1.0 to 1400),
        StatusType.GUTS to (0.7 to 1000),
        StatusType.WISDOM to (1.0 to 1100),
        StatusType.SKILL to (0.8 to 3600),
    )

    val uafMileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.1 to 2200),
        StatusType.STAMINA to (1.2 to 900),
        StatusType.POWER to (1.1 to 1800),
        StatusType.GUTS to (1.2 to 1200),
        StatusType.WISDOM to (1.1 to 1400),
        StatusType.SKILL to (0.8 to 4000),
    )

    val uafLongEvaluateSetting = mapOf(
        StatusType.SPEED to (1.1 to 2200),
        StatusType.STAMINA to (1.15 to 1600),
        StatusType.POWER to (1.1 to 1500),
        StatusType.GUTS to (1.2 to 1200),
        StatusType.WISDOM to (1.1 to 1400),
        StatusType.SKILL to (0.8 to 4000),
    )

    val cookShortEvaluateSetting = mapOf(
        StatusType.SPEED to (1.1 to 2400),
        StatusType.STAMINA to (1.2 to 550),
        StatusType.POWER to (1.1 to 2200),
        StatusType.GUTS to (1.1 to 2200),
        StatusType.WISDOM to (1.1 to 1400),
        StatusType.SKILL to (0.8 to 5000),
    )

    val cookMileEvaluateSetting = mapOf(
        StatusType.SPEED to (1.1 to 2400),
        StatusType.STAMINA to (1.2 to 900),
        StatusType.POWER to (1.1 to 2200),
        StatusType.GUTS to (1.1 to 2200),
        StatusType.WISDOM to (1.1 to 1400),
        StatusType.SKILL to (0.8 to 5000),
    )

    val noLimitSetting = mapOf(
        StatusType.SPEED to (1.0 to 10000),
        StatusType.STAMINA to (1.0 to 10000),
        StatusType.POWER to (1.0 to 10000),
        StatusType.GUTS to (1.0 to 10000),
        StatusType.WISDOM to (1.0 to 10000),
        StatusType.SKILL to (0.8 to 10000),
    )

    val mechaSetting = mapOf(
        StatusType.SPEED to (1.2 to 2200),
        StatusType.STAMINA to (1.1 to 2000),
        StatusType.POWER to (1.0 to 1700),
        StatusType.GUTS to (0.9 to 1250),
        StatusType.WISDOM to (1.0 to 1250),
        StatusType.SKILL to (1.3 to 6000),
    )

    val legendSetting = mapOf(
        StatusType.SPEED to (1.0 to 2500),
        StatusType.STAMINA to (1.0 to 2000),
        StatusType.POWER to (1.0 to 2000),
        StatusType.GUTS to (1.0 to 1800),
        StatusType.WISDOM to (1.0 to 1700),
        StatusType.SKILL to (1.0 to 8000),
    )

    val mujintoSetting = mapOf(
        StatusType.SPEED to (1.0 to 2500),
        StatusType.STAMINA to (1.0 to 2200),
        StatusType.POWER to (1.0 to 2200),
        StatusType.GUTS to (1.0 to 2000),
        StatusType.WISDOM to (1.0 to 1500),
        StatusType.SKILL to (2.0 to 10000),
    )

    val onsenSetting = mapOf(
        StatusType.SPEED to (1.0 to 2800),
        StatusType.STAMINA to (1.0 to 2400),
        StatusType.POWER to (1.0 to 2200),
        StatusType.GUTS to (1.0 to 2200),
        StatusType.WISDOM to (1.0 to 1600),
        StatusType.SKILL to (2.0 to 10000),
    )

    val bcSetting = mapOf(
        StatusType.SPEED to (1.0 to 3000),
        StatusType.STAMINA to (1.0 to 2200),
        StatusType.POWER to (1.0 to 2200),
        StatusType.GUTS to (1.0 to 2200),
        StatusType.WISDOM to (1.0 to 2400),
        StatusType.SKILL to (2.0 to 12000),
    )

    val ramenSetting = mapOf(
        StatusType.SPEED to (1.0 to 3100),
        StatusType.STAMINA to (1.0 to 2400),
        StatusType.POWER to (1.0 to 2200),
        StatusType.GUTS to (1.0 to 2200),
        StatusType.WISDOM to (1.0 to 2400),
        StatusType.SKILL to (2.0 to 12000),
    )

    val ramenSettingTemplate = mapOf(
        "s2h2w1" to mapOf(
            StatusType.SPEED to (2.0 to 3100),
            StatusType.STAMINA to (1.0 to 2400),
            StatusType.POWER to (1.5 to 2200),
            StatusType.GUTS to (0.5 to 1400),
            StatusType.WISDOM to (2.0 to 2100),
            StatusType.SKILL to (2.0 to 12000),
        ),

        "s3h1w1" to mapOf(
            StatusType.SPEED to (1.0 to 3100),
            StatusType.STAMINA to (2.0 to 2000),
            StatusType.POWER to (1.0 to 2200),
            StatusType.GUTS to (1.0 to 1400),
            StatusType.WISDOM to (3.0 to 2100),
            StatusType.SKILL to (2.0 to 12000),
        ),
    )

    /**
     * 駿大祭的评估设定
     *
     * 優先順位
     * 1. 确保超过速度3200、耐力2200、力量2000、根性1400、智力2000（每缺少1点相当于技能Pt10）
     * 2. 尽可能提高技能Pt（无上限）
     * 3. 将耐力提升至2500、力量提升至2400、智力提升至2600
     * 4. 尽可能提升根性（无上限）
     *
     * 合计技能提示Lv每1级按技能Pt5相当进行评估
     */
    val shuntaisaiSetting = PiecewiseEvaluateSetting(
        StatusType.SPEED to listOf(3200 to 10.0),
        StatusType.STAMINA to listOf(2200 to 10.0, 2500 to 0.5),
        StatusType.POWER to listOf(2000 to 10.0, 2400 to 0.5),
        StatusType.GUTS to listOf(1400 to 10.0, Int.MAX_VALUE to 0.25),
        StatusType.WISDOM to listOf(2000 to 10.0, 2600 to 0.5),
        StatusType.SKILL to listOf(Int.MAX_VALUE to 1.0),
        skillHint = 5.0,
    )

    /**
     * 駿大祭的评估设定（技能提示优先），用withHintSkills设定支援卡后使用
     *
     * 優先順位
     * 1. 获得所有支援卡的全部技能提示（每个技能相当于技能Pt1000）
     * 2. 超过速度3200、耐力2200、力量2000、根性1400、智力2000（每缺少1点相当于技能Pt10）
     * 3. 尽可能提升技能Pt和合计技能提示Lv（无上限，每1级技能提示Lv相当于技能Pt5）
     * 4. 将耐力提升至2500、力量提升至2400、智力提升至2400
     * 5. 将根性提升至2200
     */
    val shuntaisaiHintSetting = PiecewiseEvaluateSetting(
        StatusType.SPEED to listOf(3200 to 10.0),
        StatusType.STAMINA to listOf(2200 to 10.0, 2500 to 0.5),
        StatusType.POWER to listOf(2000 to 10.0, 2400 to 0.5),
        StatusType.GUTS to listOf(1400 to 10.0, 2200 to 0.25),
        StatusType.WISDOM to listOf(2000 to 10.0, 2400 to 0.5),
        StatusType.SKILL to listOf(Int.MAX_VALUE to 1.0),
        skillHint = 5.0,
        hintSkill = 1000.0,
    )

    /**
     * 駿大祭的评估设定（参数封顶优先），用withHintSkills设定支援卡后使用
     *
     * 優先順位
     * 1. 获得所有支援卡的全部技能提示（每个技能相当于技能Pt1000）
     * 2. 超过速度3200、耐力2500、力量2400、根性2200、智力2400（每缺少1点相当于技能Pt10）
     * 3. 尽可能提升技能Pt和合计技能提示Lv（无上限，每1级技能提示Lv相当于技能Pt5）
     */
    val shuntaisaiParamSetting = PiecewiseEvaluateSetting(
        StatusType.SPEED to listOf(3200 to 10.0),
        StatusType.STAMINA to listOf(2500 to 10.0),
        StatusType.POWER to listOf(2400 to 10.0),
        StatusType.GUTS to listOf(2200 to 10.0),
        StatusType.WISDOM to listOf(2400 to 10.0),
        StatusType.SKILL to listOf(Int.MAX_VALUE to 1.0),
        skillHint = 5.0,
        hintSkill = 1000.0,
    )

    suspend fun runAndEvaluate(
        count: Int,
        scenario: Scenario,
        chara: Chara,
        supportCardList: List<SupportCard>,
        factorList: List<Pair<StatusType, Int>> = emptyList(),
        evaluateSetting: Map<StatusType, Pair<Double, Int>>,
        evaluateUpperRate: Double = 0.2,
        scenarioEvents: ((SimulationState) -> ScenarioEvents)? = null,
        events: (SimulationState) -> SimulationEvents = { RandomEvents(it) },
        selector: () -> ActionSelector,
    ) = runAndEvaluate(
        count, scenario, chara, supportCardList, factorList, evaluateSetting.toPiecewise(),
        evaluateUpperRate, scenarioEvents, events, selector,
    )

    suspend fun runAndEvaluate(
        count: Int,
        scenario: Scenario,
        chara: Chara,
        supportCardList: List<SupportCard>,
        factorList: List<Pair<StatusType, Int>> = emptyList(),
        evaluateSetting: PiecewiseEvaluateSetting,
        evaluateUpperRate: Double = 0.2,
        scenarioEvents: ((SimulationState) -> ScenarioEvents)? = null,
        events: (SimulationState) -> SimulationEvents = { RandomEvents(it) },
        selector: () -> ActionSelector,
    ): Pair<Double, Evaluator> {
        val summaries = run(count, scenario, chara, supportCardList, factorList, scenarioEvents, events, selector)
        val evaluator = Evaluator(summaries, evaluateSetting, evaluateUpperRate)
        return (evaluator.upperSum(1.0, evaluateSetting) * 1000).roundToInt() / 1000.0 to evaluator
    }

    suspend fun run(
        count: Int,
        scenario: Scenario,
        chara: Chara,
        supportCardList: List<SupportCard>,
        factorList: List<Pair<StatusType, Int>> = emptyList(),
        scenarioEvents: ((SimulationState) -> ScenarioEvents)? = null,
        events: (SimulationState) -> SimulationEvents = { RandomEvents(it) },
        selector: () -> ActionSelector,
    ): List<Summary> {
        val summaries = mutableListOf<Summary>()
        repeat(count) {
            summaries.add(
                Simulator(
                    scenario,
                    chara,
                    supportCardList,
                    factorList,
                ).simulate(selector(), scenarioEvents, events)
            )
        }
        return summaries
    }
}