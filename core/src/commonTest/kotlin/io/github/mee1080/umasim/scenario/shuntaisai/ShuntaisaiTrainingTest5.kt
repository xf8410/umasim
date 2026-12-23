package io.github.mee1080.umasim.scenario.shuntaisai

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType.*
import io.github.mee1080.umasim.scenario.shuntaisai.ShuntaisaiPresentationResult.GREAT_SUCCESS
import io.github.mee1080.umasim.scenario.shuntaisai.ShuntaisaiTeaching.*
import kotlin.test.Test

class ShuntaisaiTrainingTest5 : ShuntaisaiTrainingTestBase(
    chara = Triple("[ローゼスドリーム]ライスシャワー", 4, 5),
    supportCardList = listOf(
        "[いとどめでたき、まつりかな]吾妻" to 4,
        "[うららか・ぱっしょん♪]ハルウララ" to 1,
        "[トレセン学園]ニシノフラワー" to 4,
        "[トレセン学園]スイープトウショウ" to 4,
        "[トレセン学園]ルーラーシップ" to 4,
        "[トレセン学園]フォーエバーヤング" to 4,
    )
) {

    @Test
    fun test() {
        // WS000000～WS000005.png: 支援卡详情
        // 速度2、耐力1、力量1、智力1、友人（吾妻），因此支援卡为得意节目，嘉宾根性2人、其他各1人
        // 理事长等NPC（无演目图标）有时会出现在训练中，但对上升量没有影响
        // 青少年级: 大曳神輿=助力（流鏑馬、神旗争奪戦、納舞、飛駆为羁绊、得意率、提示、体力之一，对提升量无影响）
        var baseCalcInfo = state.baseCalcInfo.initShuntaisaiStatus()
            .copy(motivation = 2)
            .setPerformance(1, POWER)
            .setPerformance(2, SPEED)
            .setPerformance(3, SPEED)
            .setPerformance(4, STAMINA)
            .setPerformance(5, WISDOM)
            .setTeaching(SPEED, TAIRYOKU)
            .setTeaching(STAMINA, TOKUI)
            .setTeaching(POWER, HINT)
            .setTeaching(GUTS, JORYOKU)
            .setTeaching(WISDOM, KIZUNA)
            .setTurn(11)
            .setShuntaisaiLevels(2, 1, 1, 1, 1)

        // WS000006.png: 青年期 出道前
        testTraining(
            baseCalcInfo, POWER, 2, listOf(STAMINA), 4,
            base = Status(0, 10, 13, 0, 0, 9),
            scenario = Status(0, 0, 0, 0, 0, 0),
        )

        // 青少年级9月前半（已在集训的节目练习中获得助力的支撑）
        baseCalcInfo = baseCalcInfo
            .setTurn(17)
            .setShuntaisaiLevels(3, 3, 2, 3, 2)
            .setJoryokuSupport(1)

        // WS000007.png
        testTraining(
            baseCalcInfo, GUTS, 2, listOf(GUTS), 1,
            base = Status(2, 0, 2, 21, 0, 12),
            scenario = Status(0, 0, 0, 6, 0, 3),
        )

        // WS000008～WS000009.png: 教诲转化（体力→特化、得意率→钻研）
        // 经典期: 流鏑馬=特化(体力)、神旗争奪戦=助力、納舞=提示、大曳神輿=钻研(得意率)、飛駆=羁绊
        // 第1回进度发表会大成功，有助力之支
        baseCalcInfo = baseCalcInfo
            .setTurn(25)
            .setTeaching(SPEED, TOKKA, TAIRYOKU)
            .setTeaching(STAMINA, JORYOKU)
            .setTeaching(POWER, HINT)
            .setTeaching(GUTS, KENSAN, TOKUI)
            .setTeaching(WISDOM, KIZUNA)
            .setShuntaisaiLevels(3, 3, 3, 4, 3)
            .setPresentationBonus(0, GREAT_SUCCESS)

        // WS000010.png
        testTraining(
            baseCalcInfo, POWER, 3, listOf(GUTS, WISDOM), 2, 4,
            base = Status(0, 12, 18, 0, 0, 11),
            scenario = Status(0, 3, 6, 0, 0, 3),
        )

        // WS000011.png
        testTraining(
            baseCalcInfo, GUTS, 3, listOf(STAMINA),
            base = Status(2, 0, 2, 21, 0, 8),
            scenario = Status(0, 0, 0, 6, 0, 2),
        )

        // WS000012.png
        testTraining(
            baseCalcInfo, SPEED, 2, emptyList(), 1,
            base = Status(17, 0, 2, 0, 0, 11),
            scenario = Status(0, 0, 0, 0, 0, 0),
        )

        // 经典期6月后半
        baseCalcInfo = baseCalcInfo
            .setTurn(36)
            .setShuntaisaiLevels(4, 4, 4, 4, 5)
            .setJoryokuSupport(0)

        // WS000013.png
        testTraining(
            baseCalcInfo, GUTS, 4, emptyList(),
            base = Status(3, 0, 2, 21, 0, 8),
            scenario = Status(0, 0, 0, 0, 0, 0),
        )

        // 经典期9月前半
        baseCalcInfo = baseCalcInfo
            .setTurn(41)
            .setShuntaisaiLevels(5, 5, 5, 5, 6)

        // WS000014.png
        testTraining(
            baseCalcInfo, POWER, 4, emptyList(),
            base = Status(0, 9, 14, 0, 0, 8),
            scenario = Status(0, 0, 0, 0, 0, 0),
        )

        // 经典期11月后半
        baseCalcInfo = baseCalcInfo
            .setTurn(46)
            .setShuntaisaiLevels(6, 5, 5, 5, 6)

        // WS000015.png
        testTraining(
            baseCalcInfo, SPEED, 3, listOf(SPEED),
            base = Status(17, 0, 2, 0, 0, 8),
            scenario = Status(1, 0, 0, 0, 0, 0),
        )

        // 资深级: 流鏑馬=不屈(助力)、納舞=協力、大曳神輿=研鑽（根据提升量推定）
        // 流鏑馬与納舞的不屈和協力可能相反，其他演目对上升量无影响
        // 第2回进度发表会大成功（各演目各追加1名客人）
        // 资深级1月前半
        baseCalcInfo = baseCalcInfo
            .setTurn(49)
            .setTeaching(SPEED, FUKUTSU, JORYOKU)
            .setTeaching(STAMINA, RYODO, TAIRYOKU)
            .setTeaching(POWER, KYORYOKU, HINT)
            .setShuntaisaiLevels(7, 5, 5, 5, 6)
            .setPresentationBonus(1, GREAT_SUCCESS)

        // WS000016.png
        testTraining(
            baseCalcInfo, SPEED, 4, listOf(SPEED),
            base = Status(18, 0, 3, 0, 0, 8),
            scenario = Status(3, 0, 0, 0, 0, 1),
        )

        // 资深级1月后半（在大曳神輿的节目练习中获得助力的支撑）
        baseCalcInfo = baseCalcInfo
            .setTurn(50)
            .setShuntaisaiLevels(7, 5, 5, 6, 6)
            .setJoryokuSupport(3)

        // WS000017.png
        testTraining(
            baseCalcInfo, GUTS, 5, listOf(SPEED, SPEED, GUTS),
            base = Status(4, 0, 2, 26, 0, 9),
            scenario = Status(1, 0, 0, 11, 0, 4),
        )

        // 资深级2月前半
        baseCalcInfo = baseCalcInfo
            .setTurn(51)
            .setShuntaisaiLevels(7, 5, 6, 6, 6)
            .setJoryokuSupport(2)

        // WS000018.png
        testTraining(
            baseCalcInfo, POWER, 5, listOf(GUTS), 1, 2, friends = listOf(1, 2),
            base = Status(0, 15, 23, 0, 0, 16),
            scenario = Status(0, 3, 5, 0, 0, 3),
        )

        // 资深级4月前半（状态良好）
        baseCalcInfo = baseCalcInfo
            .copy(motivation = 1)
            .setTurn(55)
            .setShuntaisaiLevels(7, 5, 6, 6, 7)
            .setJoryokuSupport(0)

        // WS000019.png
        testTraining(
            baseCalcInfo, SPEED, 5, emptyList(), 1, friends = listOf(1),
            base = Status(18, 0, 3, 0, 0, 10),
            scenario = Status(0, 0, 0, 0, 0, 0),
        )
    }
}
