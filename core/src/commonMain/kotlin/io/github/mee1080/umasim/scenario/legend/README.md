# 剧本 10：传奇杯（The Twinkle Legends）

本文件夹是剧本 **10 传奇杯** 的代码，路径：`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/legend/`。

## 本文件夹代码文件（逐个介绍）

| 文件 | 作用 |
| --- | --- |
| [`LegendCalculator.kt`](LegendCalculator.kt) | 剧本固有计算：训练/比赛/专属行动的收益与参数修正 |
| [`LegendScenarioEvents.kt`](LegendScenarioEvents.kt) | 剧本事件：固定回合事件与剧本流程事件 |
| [`LegendStatus.kt`](LegendStatus.kt) | 剧本状态：本剧本专属状态字段与成员状态 |
| [`LegendStore.kt`](LegendStore.kt) | 剧本静态数据：训练表、专属道具/演目等常量数据 |

## 相关文件（不在本文件夹）

- AI 选行动策略：[`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/LegendActionSelector.kt`](../../ai/LegendActionSelector.kt)
- 数据备忘（日文原文，未翻译）：[`data/twinkle_legends_memo.md`](../../../../../../../../../../data/twinkle_legends_memo.md)
- 参数优化脚本：[`optimize/old/optimize_legend_red.py`](../../../../../../../../../../optimize/old/optimize_legend_red.py)
- 剧本注册入口：[`../Scenario.kt`](../Scenario.kt) 中 `scenarioNumber = 10` 一项

## 说明

- 本文件是中文介绍；代码内注释与界面文字仍为日文原文，尚未做程序内汉化。
- 返回总表：[仓库根 README](../../../../../../../../../../README.md#剧本与文件夹对照表)
