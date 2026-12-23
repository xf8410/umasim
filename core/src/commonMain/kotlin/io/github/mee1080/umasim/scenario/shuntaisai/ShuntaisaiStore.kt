package io.github.mee1080.umasim.scenario.shuntaisai

import io.github.mee1080.umasim.data.Status
import io.github.mee1080.umasim.data.StatusType

/**
 * 演目
 */
enum class ShuntaisaiPerformance(
    val displayName: String,
    val type: StatusType,
) {
    YABUSAME("流鏑馬", StatusType.SPEED),
    SHINKI("神旗争奪戦", StatusType.STAMINA),
    OSAMEMAI("納舞", StatusType.POWER),
    OHIKIMIKOSHI("大曳神輿", StatusType.GUTS),
    HIKAKE("飛駆", StatusType.WISDOM),
    ;

    companion object {
        fun of(type: StatusType) = entries.firstOrNull { it.type == type }
    }
}

/**
 * 教导的效果
 *
 * 分配了教导的演目负责人参加训练时，按参加人数加算（不包括羁绊量表上升、追加练习的发生率）
 *
 * @param relationBonus 全部编成支援卡的羁绊槽上升（不重复）
 * @param practiceMainStatusUp 节目练习中主要基础能力的获得量提升
 * @param practiceHintCountUp 节目练习的提示事件中获得的提示个数
 * @param nonFriendTrainingEffect 未发生友情时的训练效果提升
 * @param joryokuSupport 通过节目练习获得「助力之援」
 * @param hpCostDown 体力消耗降低
 * @param practiceHpCostDown 节目练习的体力消耗降低
 * @param mainStatusUp 主要基础能力的获得量提升
 * @param statusLimitUp 基础能力的获得上限提升
 * @param additionalPracticeRate 额外练习的发生率（不重复）
 * @param practiceFriendBonus 节目练习的友情加成
 * @param addMember 负责节目的编成支援卡额外出现在其他训练中
 * @param campAddMember 集训中，负责节目的编成支援卡额外有1人出现在训练中
 * @param failureRateDownHp 体力在此值以上时，失败率降低100%
 * @param practiceTrainingEffect 节目练习的训练效果提升
 * @param subStatusUp 次要基础能力的获得量提升
 */
data class ShuntaisaiTeachingEffect(
    val relationBonus: Int = 0,
    val practiceMainStatusUp: Int = 0,
    val specialityRate: Int = 0,
    val hintRate: Int = 0,
    val practiceHintCountUp: Int = 0,
    val nonFriendTrainingEffect: Int = 0,
    val joryokuSupport: Boolean = false,
    val hpCostDown: Int = 0,
    val practiceHpCostDown: Int = 0,
    val mainStatusUp: Int = 0,
    val statusLimitUp: Int = 0,
    val additionalPracticeRate: Int = 0,
    val friendBonus: Int = 0,
    val practiceFriendBonus: Int = 0,
    val addMember: Int = 0,
    val campAddMember: Int = 0,
    val failureRateDownHp: Int? = null,
    val practiceTrainingEffect: Int = 0,
    val subStatusUp: Int = 0,
) {
    companion object {
        val Empty = ShuntaisaiTeachingEffect()
    }

    operator fun plus(other: ShuntaisaiTeachingEffect) = ShuntaisaiTeachingEffect(
        relationBonus = maxOf(relationBonus, other.relationBonus),
        practiceMainStatusUp = practiceMainStatusUp + other.practiceMainStatusUp,
        specialityRate = specialityRate + other.specialityRate,
        hintRate = hintRate + other.hintRate,
        practiceHintCountUp = practiceHintCountUp + other.practiceHintCountUp,
        nonFriendTrainingEffect = nonFriendTrainingEffect + other.nonFriendTrainingEffect,
        joryokuSupport = joryokuSupport || other.joryokuSupport,
        hpCostDown = hpCostDown + other.hpCostDown,
        practiceHpCostDown = practiceHpCostDown + other.practiceHpCostDown,
        mainStatusUp = mainStatusUp + other.mainStatusUp,
        statusLimitUp = statusLimitUp + other.statusLimitUp,
        additionalPracticeRate = maxOf(additionalPracticeRate, other.additionalPracticeRate),
        friendBonus = friendBonus + other.friendBonus,
        practiceFriendBonus = practiceFriendBonus + other.practiceFriendBonus,
        addMember = addMember + other.addMember,
        campAddMember = campAddMember + other.campAddMember,
        failureRateDownHp = listOfNotNull(failureRateDownHp, other.failureRateDownHp).minOrNull(),
        practiceTrainingEffect = practiceTrainingEffect + other.practiceTrainingEffect,
        subStatusUp = subStatusUp + other.subStatusUp,
    )
}

/**
 * 教导
 *
 * @param period 传授的时期（0:初级第3回合、1:经典年年初、2:高级年年初）
 * @param effects 节目Lv1～10的效果
 * @param transformEffect 被转成消耗时的效果（转成源的效果变为此效果，与节目Lv无关、固定不变）
 */
enum class ShuntaisaiTeaching(
    val displayName: String,
    val period: Int,
    val description: String,
    private val effects: List<ShuntaisaiTeachingEffect>,
    val transformEffect: ShuntaisaiTeachingEffect,
) {
    KIZUNA(
        "絆", 0,
        "全編成サポカの絆ゲージ+3、演目稽古でメイン基礎能力の獲得量アップ",
        listOf(3, 5, 7, 9, 10, 11, 12, 13, 14, 15).map {
            ShuntaisaiTeachingEffect(relationBonus = 3, practiceMainStatusUp = it)
        },
        ShuntaisaiTeachingEffect(practiceMainStatusUp = 15, campAddMember = 1),
    ),

    TOKUI(
        "得意率", 0,
        "得意率アップ",
        listOf(10, 13, 16, 20, 25, 30, 35, 40, 45, 50).map {
            ShuntaisaiTeachingEffect(specialityRate = it)
        },
        ShuntaisaiTeachingEffect(specialityRate = 50, practiceFriendBonus = 10),
    ),

    HINT(
        "ヒント", 0,
        "ヒント発生率アップ",
        listOf(30, 33, 36, 40, 45, 50, 55, 60, 70, 80).map {
            ShuntaisaiTeachingEffect(hintRate = it)
        },
        ShuntaisaiTeachingEffect(hintRate = 80, practiceHintCountUp = 1),
    ),

    JORYOKU(
        "助力", 0,
        "友情非発生時のトレーニング効果アップ、演目稽古で助力の支え獲得",
        listOf(20, 22, 24, 26, 28, 30, 32, 34, 37, 40).map {
            ShuntaisaiTeachingEffect(nonFriendTrainingEffect = it, joryokuSupport = true)
        },
        ShuntaisaiTeachingEffect(nonFriendTrainingEffect = 20, joryokuSupport = true),
    ),

    TAIRYOKU(
        "体力", 0,
        "体力消費ダウン",
        listOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15).map {
            ShuntaisaiTeachingEffect(hpCostDown = it)
        },
        ShuntaisaiTeachingEffect(practiceHpCostDown = 15),
    ),

    TOKKA(
        "特化", 1,
        "メイン基礎能力の獲得量アップ、基礎能力の獲得上限アップ",
        listOf(5, 6, 7, 8, 9, 10, 13, 16, 20, 25).map {
            ShuntaisaiTeachingEffect(mainStatusUp = it, statusLimitUp = it)
        },
        ShuntaisaiTeachingEffect.Empty,
    ),

    KENSAN(
        "研鑽", 1,
        "演目担当が参加するトレーニングで追加の稽古が発生",
        listOf(20, 22, 24, 27, 30, 35, 40, 50, 65, 80).map {
            ShuntaisaiTeachingEffect(additionalPracticeRate = it)
        },
        ShuntaisaiTeachingEffect.Empty,
    ),

    KYORYOKU(
        "協力", 2,
        "友情ボーナス、演目担当のサポカが別のトレーニングにも追加出現",
        listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).map {
            ShuntaisaiTeachingEffect(friendBonus = it, addMember = 1)
        },
        ShuntaisaiTeachingEffect.Empty,
    ),

    FUKUTSU(
        "不屈", 2,
        "体力が一定以上なら失敗率ダウン",
        listOf(45, 40, 35, 30, 25, 20, 15, 10, 5, 0).zip(listOf(0, 0, 0, 0, 0, 0, 0, 1, 3, 5)) { hp, effect ->
            ShuntaisaiTeachingEffect(failureRateDownHp = hp, practiceTrainingEffect = effect)
        },
        ShuntaisaiTeachingEffect.Empty,
    ),

    RYODO(
        "両道", 2,
        "サブ基礎能力の獲得量アップ、演目稽古のトレーニング効果アップ",
        listOf(1, 2, 3, 4, 5, 8, 11, 15, 20, 25).zip(listOf(1, 2, 3, 4, 5, 7, 9, 11, 13, 15)) { sub, effect ->
            ShuntaisaiTeachingEffect(subStatusUp = sub, practiceTrainingEffect = effect)
        },
        ShuntaisaiTeachingEffect.Empty,
    ),
    ;

    fun effect(level: Int) = effects[(level - 1).coerceIn(0, effects.lastIndex)]

    companion object {
        fun byPeriod(period: Int) = entries.filter { it.period == period }
    }
}

/**
 * 剧本联动角色负责的节目（不论支援卡类型固定）
 */
val shuntaisaiLinkPerformance = mapOf(
    "ダイワスカーレット" to StatusType.SPEED,
    "マヤノトップガン" to StatusType.POWER,
    "ユキノビジン" to StatusType.GUTS,
    "ノーリーズン" to StatusType.STAMINA,
    "ブラストワンピース" to StatusType.WISDOM,
)


/**
 * 可分配到1个节目的编成支援卡最大数（超出部分分配到其他节目）
 */
const val shuntaisaiMaxSupportPerPerformance = 2

/**
 * 负责演目溢出的支援卡的分配目标（按支援卡类型，从最前面开始依次分配到有空位的演目）
 */
val shuntaisaiOverflowPerformances = mapOf(
    StatusType.SPEED to listOf(StatusType.GUTS, StatusType.STAMINA),
    StatusType.STAMINA to listOf(StatusType.SPEED, StatusType.GUTS),
    StatusType.POWER to listOf(StatusType.WISDOM, StatusType.SPEED),
    StatusType.GUTS to listOf(StatusType.POWER, StatusType.WISDOM),
    StatusType.WISDOM to listOf(StatusType.STAMINA, StatusType.POWER),
)

/**
 * 嘉宾（编成外节目担当）的人数（青少年级第3回合，编成友人支援卡时6人，否则5人）
 */
const val shuntaisaiGuestCount = 5
const val shuntaisaiGuestCountWithFriend = 6

/**
 * 演目量表最大值
 */
const val shuntaisaiMaxGauge = 5

/**
 * 演目Lv上限（编成SSR吾妻时为10）
 */
const val shuntaisaiDefaultMaxLevel = 6
const val shuntaisaiAzumaMaxLevel = 10

/**
 * 駿大祭合宿（初级也有合宿）的开始回合与期间
 */
val shuntaisaiCampStartTurns = listOf(13, 37, 61)
const val shuntaisaiCampLength = 4

/**
 * 原本的夏合宿期间（经典级、资深级的7月8月）
 */
val shuntaisaiSummerCampTurns = (37..40) + (61..64)

/**
 * 没有目标比赛时的駿大祭合宿
 */
val shuntaisaiCampTurns = calcShuntaisaiCampTurns(emptySet())

/**
 * 駿大祭合宿的回合
 *
 * 按合宿期间的目标比赛数延长
 */
fun calcShuntaisaiCampTurns(goalRaceTurns: Set<Int>): List<Int> {
    return shuntaisaiCampStartTurns.flatMap { start ->
        buildList {
            var turn = start
            var remaining = shuntaisaiCampLength
            while (remaining > 0) {
                add(turn)
                if (!goalRaceTurns.contains(turn)) remaining--
                turn++
            }
        }
    }
}

/**
 * URA决赛期间的开始回合
 */
const val shuntaisaiFinalsStartTurn = 73

/**
 * URA决赛期间训练时追加的体力、干劲
 */
val shuntaisaiFinalsTrainingStatus = Status(hp = 30, motivation = 1)

/**
 * 追加练习（上方选项）的效果
 */
const val shuntaisaiAdditionalPracticeStatus = 20
const val shuntaisaiAdditionalPracticeSkillPt = 20
const val shuntaisaiAdditionalPracticeHp = -5

/**
 * 助力之支的效果（训练效果提升）与次数
 */
const val shuntaisaiJoryokuSupportEffect = 5
const val shuntaisaiJoryokuSupportCount = 3

/**
 * 演目练习的效果（按演目Lv）
 *
 * 以allType～开头的效果，仅在编成支援卡类型为5种以上时有效
 *
 * @param statusUp 基础能力的上升量（全部基础能力）
 * @param allTypeSkillPtTrainingEffect 技能Pt的训练效果提升
 * @param allTypeAllHintEffect 所选训练的全部提示事件的效果发动（Lv1～3仅发生提示事件）
 * @param allTypeStatusLimitUp 基础能力的获得上限提升
 * @param allTypeSkillPtLimitUp 技能Pt的获得上限提升
 */
data class ShuntaisaiPracticeEffect(
    val statusUp: Int,
    val friendBonus: Int,
    val allTypeSkillPtTrainingEffect: Int,
    val allTypeAllHintEffect: Boolean,
    val allTypeStatusLimitUp: Int,
    val allTypeSkillPtLimitUp: Int,
)

private val shuntaisaiPracticeEffectData = listOf(
    ShuntaisaiPracticeEffect(10, 2, 20, false, 0, 0),
    ShuntaisaiPracticeEffect(10, 3, 25, false, 0, 0),
    ShuntaisaiPracticeEffect(10, 4, 30, false, 0, 0),
    ShuntaisaiPracticeEffect(10, 5, 40, true, 0, 10),
    ShuntaisaiPracticeEffect(10, 6, 50, true, 0, 20),
    ShuntaisaiPracticeEffect(10, 7, 60, true, 0, 30),
    ShuntaisaiPracticeEffect(10, 8, 80, true, 0, 50),
    ShuntaisaiPracticeEffect(10, 10, 100, true, 0, 100),
    ShuntaisaiPracticeEffect(10, 12, 135, true, 20, 120),
    ShuntaisaiPracticeEffect(10, 15, 170, true, 25, 120),
)

fun shuntaisaiPracticeEffect(level: Int) =
    shuntaisaiPracticeEffectData[(level - 1).coerceIn(0, shuntaisaiPracticeEffectData.lastIndex)]

/**
 * 进度发表会/正式演出的大成功条件演目Lv（初级、经典级、正式演出）
 *
 * 若全部节目均达到该Lv以上则大成功，否则成功
 */
val shuntaisaiGreatTargetLevel = listOf(3, 5, 6)

enum class ShuntaisaiPresentationResult(val displayName: String) {
    SUCCESS("成功"),
    GREAT_SUCCESS("大成功"),
}

/**
 * 駿大祭奖励效果
 */
data class ShuntaisaiPresentationBonus(
    val friendBonus: Int = 0,
    val specialityRate: Int = 0,
    val hintRate: Int = 0,
    val raceBonus: Int = 0,
) {
    companion object {
        val Empty = ShuntaisaiPresentationBonus()

        /**
         * 第1回進捗発表会前
         */
        val Initial = ShuntaisaiPresentationBonus(specialityRate = 20)
    }
}

/**
 * 駿大祭奖励效果（第1回进度发表会、第2回进度发表会、午式駿大祭）
 */
val shuntaisaiPresentationBonus = listOf(
    mapOf(
        ShuntaisaiPresentationResult.SUCCESS to ShuntaisaiPresentationBonus(0, 20, 20),
        ShuntaisaiPresentationResult.GREAT_SUCCESS to ShuntaisaiPresentationBonus(5, 40, 50),
    ),
    mapOf(
        ShuntaisaiPresentationResult.SUCCESS to ShuntaisaiPresentationBonus(5, 40, 50),
        ShuntaisaiPresentationResult.GREAT_SUCCESS to ShuntaisaiPresentationBonus(10, 60, 100),
    ),
    mapOf(
        ShuntaisaiPresentationResult.SUCCESS to ShuntaisaiPresentationBonus(10, 60, 100, 30),
        ShuntaisaiPresentationResult.GREAT_SUCCESS to ShuntaisaiPresentationBonus(20, 80, 150, 100),
    ),
)
