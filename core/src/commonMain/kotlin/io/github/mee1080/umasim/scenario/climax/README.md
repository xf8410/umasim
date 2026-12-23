# 剧本 4：巅峰杯（クライマックス）

本文件夹是剧本 **4 巅峰杯** 的代码，路径：`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/climax/`。

## 本文件夹代码文件（逐个介绍）

| 文件 | 作用 |
| --- | --- |
| [`ClimaxCalculator.kt`](ClimaxCalculator.kt) | 剧本固有计算：训练/比赛/专属行动的收益与参数修正 |
| [`ClimaxScenarioEvents.kt`](ClimaxScenarioEvents.kt) | 剧本事件：固定回合事件与剧本流程事件 |
| [`ClimaxStore.kt`](ClimaxStore.kt) | 剧本静态数据：训练表、专属道具/演目等常量数据 |
| [`RaceAchievement.kt`](RaceAchievement.kt) | 巅峰杯比赛成就/目标判定 |
| [`ShopItem.kt`](ShopItem.kt) | 巅峰杯商店道具定义 |

## 相关文件（不在本文件夹）

- AI 选行动策略：[`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/ClimaxFactorBasedActionSelector.kt`](../../ai/ClimaxFactorBasedActionSelector.kt)
- 剧本注册入口：[`../Scenario.kt`](../Scenario.kt) 中 `scenarioNumber = 4` 一项

## 说明

- 本文件是中文介绍；代码内注释与界面文字仍为日文原文，尚未做程序内汉化。
- 返回总表：[仓库根 README](../../../../../../../../../../README.md#剧本与文件夹对照表)
