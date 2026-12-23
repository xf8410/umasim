# 剧本 2：青春杯（アオハル）

本文件夹是剧本 **2 青春杯** 的代码，路径：`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/aoharu/`。

## 本文件夹代码文件（逐个介绍）

| 文件 | 作用 |
| --- | --- |
| [`AoharuBurnTeam.kt`](AoharuBurnTeam.kt) | 青春杯燃队（团队）相关状态/判定 |
| [`AoharuCalculator.kt`](AoharuCalculator.kt) | 剧本固有计算：训练/比赛/专属行动的收益与参数修正 |
| [`AoharuScenarioEvents.kt`](AoharuScenarioEvents.kt) | 剧本事件：固定回合事件与剧本流程事件 |
| [`AoharuStore.kt`](AoharuStore.kt) | 剧本静态数据：训练表、专属道具/演目等常量数据 |
| [`AoharuTeamStatusRank.kt`](AoharuTeamStatusRank.kt) | 青春杯队伍状态评级 |
| [`AoharuTraining.kt`](AoharuTraining.kt) | 青春杯训练数据结构 |
| [`AoharuTrainingTeam.kt`](AoharuTrainingTeam.kt) | 青春杯训练队伍结构 |

## 相关文件（不在本文件夹）

- AI 选行动策略：无本剧本专用文件，使用通用策略（`core/src/commonMain/kotlin/io/github/mee1080/umasim/ai/` 下的 Base/FactorBased 等）
- 数据备忘（日文原文，未翻译）：[`data/aoharu_memo.md`](../../../../../../../../../../data/aoharu_memo.md)
- 剧本注册入口：[`../Scenario.kt`](../Scenario.kt) 中 `scenarioNumber = 2` 一项

## 说明

- 本文件是中文介绍；代码内注释与界面文字仍为日文原文，尚未做程序内汉化。
- 返回总表：[仓库根 README](../../../../../../../../../../README.md#剧本与文件夹对照表)
