# 剧本 1：URA（URA）

本文件夹是剧本 **1 URA** 的代码，路径：`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ura/`。

## 本文件夹代码文件（逐个介绍）

| 文件 | 作用 |
| --- | --- |
| [`UraScenarioEvents.kt`](UraScenarioEvents.kt) | 剧本事件：固定回合事件与剧本流程事件 |
| [`UraStore.kt`](UraStore.kt) | 剧本静态数据：训练表、专属道具/演目等常量数据 |

## 相关文件（不在本文件夹）

- AI 选行动策略：无本剧本专用文件，使用通用策略（`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/` 下的 Base/FactorBased 等）
- 剧本注册入口：[`../Scenario.kt`](../Scenario.kt) 中 `scenarioNumber = 1` 一项

## 说明

- 本文件是中文介绍；代码内注释与界面文字仍为日文原文，尚未做程序内汉化。
- 返回总表：[仓库根 README](../../../../../../../../../../README.md#剧本与文件夹对照表)
