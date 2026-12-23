# 剧本 12：温泉杯（ごくらく♪ゆこま温泉郷）

本文件夹是剧本 **12 温泉杯** 的代码，路径：`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/onsen/`。

## 本文件夹代码文件（逐个介绍）

| 文件 | 作用 |
| --- | --- |
| [`OnsenCalculator.kt`](OnsenCalculator.kt) | 剧本固有计算：训练/比赛/专属行动的收益与参数修正 |
| [`OnsenScenarioEvents.kt`](OnsenScenarioEvents.kt) | 剧本事件：固定回合事件与剧本流程事件 |
| [`OnsenStatus.kt`](OnsenStatus.kt) | 剧本状态：本剧本专属状态字段与成员状态 |
| [`OnsenStore.kt`](OnsenStore.kt) | 剧本静态数据：训练表、专属道具/演目等常量数据 |
| [`OnsenTrainingData.kt`](OnsenTrainingData.kt) | 训练基础数据表（各训练等级的收益与体力消耗） |

## 相关文件（不在本文件夹）

- AI 选行动策略：[`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/OnsenActionSelector.kt`](../../ai/OnsenActionSelector.kt)
- AI 选行动策略：[`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/OnsenActionSelector2.kt`](../../ai/OnsenActionSelector2.kt)
- 数据备忘（日文原文，未翻译）：[`data/onsen_memo.md`](../../../../../../../../../../data/onsen_memo.md)
- 参数优化脚本：[`optimize/old/optimize_onsen.py`](../../../../../../../../../../optimize/old/optimize_onsen.py)
- 剧本注册入口：[`../Scenario.kt`](../Scenario.kt) 中 `scenarioNumber = 12` 一项

## 说明

- 本文件是中文介绍；代码内注释与界面文字仍为日文原文，尚未做程序内汉化。
- 返回总表：[仓库根 README](../../../../../../../../../../README.md#剧本与文件夹对照表)
