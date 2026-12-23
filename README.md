# 赛马娘育成与赛道模拟器（umasim）

一个用 Kotlin Multiplatform 编写的赛马娘模拟器，包含两大部分：

- **育成模拟**：模拟一整局育成的回合推进、训练收益、事件、支援卡站位与剧本机制，并用 AI 策略自动选行动，批量跑局统计结果。
- **赛道模拟**：逐帧模拟一匹马在赛道上的位置、速度与耐力（SP）变化，处理技能触发、坡道、位置争抢、存脚、堵车与终盘冲刺。

> 说明：本仓库是上游项目 [mee1080/umasim](https://github.com/mee1080/umasim) 的单提交快照（快照点为上游 `main` 的 `4a401f9`），历史已重置为单个快照提交。模拟参数来自社区整理与逆向推测，**不是官方判定数据**；结论请标注模拟口径，并与游戏主数据（master）及真实比赛数据对账后再使用。

## 在线使用（链接）

- 育成模拟 Web 版：https://xf8410.github.io/umasim/
- 赛道模拟 Web 版：https://xf8410.github.io/umasim/race/
- 技能 Web 版：https://xf8410.github.io/umasim/skill/

## 翻译情况（说清楚）

- 已翻译：本 README、全部文件夹各自的中文介绍（每个文件夹里都有 `README.md`，见下方文件夹索引）、代码注释（含 `.github/workflows` 的日文注释）。
- 未翻译：程序界面文字与 `data/` 数据表仍是日文原文（上游没有多语言框架，界面文字写死在代码里，数据表是游戏数据本身）。程序界面汉化需要改界面代码并重新构建，尚未做，不要当成已汉化版使用。
- 例外：`docs/` 是 Web 版构建产物（自动生成），不加介绍、不改内容。

## 文件夹索引（点进去看机制介绍）

每个文件夹里都有单独的中文介绍文件 `README.md`，写清该文件夹干什么、里面每个文件干什么、子文件夹链接。从这里点顶层文件夹，进去后顺着子文件夹链接往下走。

| 文件夹 | 干什么 | 介绍 |
| --- | --- | --- |
| [`core/`](core/) | 育成模拟核心 | [README.md](core/README.md) |
| [`race/`](race/) | 赛道逐帧模拟 | [README.md](race/README.md) |
| [`compose/`](compose/) | Compose 界面 | [README.md](compose/README.md) |
| [`web/`](web/) | Web 版界面 | [README.md](web/README.md) |
| [`desktop/`](desktop/) | 桌面端 GUI | [README.md](desktop/README.md) |
| [`cli/`](cli/) | 命令行批跑 | [README.md](cli/README.md) |
| [`jvm/`](jvm/) | JVM 入口 | [README.md](jvm/README.md) |
| [`mcp/`](mcp/) | MCP 服务 | [README.md](mcp/README.md) |
| [`data/`](data/) | 数据表与备忘 | [README.md](data/README.md) |
| [`optimize/`](optimize/) | 参数优化脚本 | [README.md](optimize/README.md) |
| [`ocr/`](ocr/) | OCR 辅助 | [README.md](ocr/README.md) |
| [`chat/`](chat/) | 聊天辅助 | [README.md](chat/README.md) |
| [`utility/`](utility/) | 工具库 | [README.md](utility/README.md) |
| [`Library/`](Library/) | 旧版库模块 | [README.md](Library/README.md) |
| [`.github/`](.github/) | GitHub Actions | [README.md](.github/README.md) |
| [`gradle/`](gradle/) | Gradle Wrapper | [README.md](gradle/README.md) |
| [`kotlin-js-store/`](kotlin-js-store/) | JS 依赖锁 | [README.md](kotlin-js-store/README.md) |

剧本文件夹单独见下方「剧本与文件夹对照表」。

## 功能概览

### 育成模拟（`core/`）

- **78 回合状态机**（个别剧本回合数不同，如 L'Arc 为 67 回合）：每回合依次进行回合切换、剧本/通用事件、支援卡成员站位洗牌（支援卡随机落到各训练）、生成候选行动、AI 选行动、按概率抽取结果并结算，直到行动推进回合。
- **候选行动**：五种训练（速度、耐力、力量、根性、智力）、休息、外出、参加比赛，以及各剧本专属行动。
- **训练收益计算**：基础值 × 干劲系数 × 支援卡加成（友情训练、得意率、训练效果提升、初期羁绊、特殊固有条件等）× 人数与训练等级等因素；另提供期望值版计算与支援卡站位概率计算，供 AI 估值使用。
- **AI 选行动**：每个剧本有独立的手写启发式策略（权重因子式、看下一步状态式等），不是神经网络搜索。策略好坏取决于权重调校，批量跑局时用统计结果验证。
- **批量评估**：对多局结果统计五维均值、上位分位（如上位 10%）、分段线性估值（不同属性区间的边际价值不同）与技能提示价值，并输出训练次数、友情训练次数、休息/外出/比赛次数等分布。`optimize/` 下的 Python 脚本在此基础上做参数优化。

### 剧本与文件夹对照表

15 个剧本各一个文件夹，点文件夹进去有单独的中文介绍文件（该文件夹的 `README.md`，逐个介绍里面的代码文件）。

| 编号 | 剧本 | 进哪个文件夹 | 文件夹内介绍 |
| --- | --- | --- | --- |
| 1 | URA | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ura/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ura/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ura/README.md) |
| 2 | 青春杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/aoharu/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/aoharu/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/aoharu/README.md) |
| 3 | 大型 Live（偶像杯） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/live/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/live/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/live/README.md) |
| 4 | 巅峰杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/climax/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/climax/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/climax/README.md) |
| 5 | 贤者（智者杯 / Grand Masters） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/gm/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/gm/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/gm/README.md) |
| 6 | L'Arc（凯旋门） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/larc/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/larc/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/larc/README.md) |
| 7 | UAF（运动会） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/uaf/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/uaf/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/uaf/README.md) |
| 8 | 大豊食祭（种田） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/cook/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/cook/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/cook/README.md) |
| 9 | 机器杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mecha/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mecha/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mecha/README.md) |
| 10 | 传奇杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/legend/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/legend/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/legend/README.md) |
| 11 | 无人岛 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mujinto/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mujinto/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/mujinto/README.md) |
| 12 | 温泉杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/onsen/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/onsen/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/onsen/README.md) |
| 13 | BC（Beyond Dreams） | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/bc/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/bc/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/bc/README.md) |
| 14 | 拉面杯 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ramen/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ramen/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/ramen/README.md) |
| 15 | 骏大祭 | [`core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/shuntaisai/`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/shuntaisai/) | [README.md](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/shuntaisai/README.md) |

每个剧本文件夹内一般是计算器（Calculator）、状态（Status）、静态数据（Store）、事件（ScenarioEvents）四件套，挂进通用回合循环；AI 选行动策略在同级 `ai/` 文件夹，数据备忘在仓库根 `data/`，各剧本介绍里都给了链接。剧本注册表是 [`Scenario.kt`](core/src/commonMain/kotlin/io/github/mee1080/umasim/scenario/Scenario.kt)。

### 赛道模拟（`race/`）

- **逐帧推进**：输入赛道分段（弯道/直道/坡道）、五维、跑法、干劲、适性与技能，按帧推进位置、速度与耐力 SP。
- **比赛过程建模**：起跑、阶段目标速度、坡道加减速、位置争抢（位置意识）、存脚（conserve power）、变道与堵车侧阻、终盘冲刺参数求解（按剩余 SP 反推可维持的冲刺速度，含全力全开候选速度枚举）。
- **技能判定**：技能条件串解析为 AND/OR 组合；随机区条件（弯道/直道/坡道/阶段内的随机 10m 区）预先抽取触发区间，多个技能可共享抽选；检查冷却、持续时间、回耐（溢出浪费量单独计算）与连锁发动其他技能；红技能（降速/降耐等 debuff）可设置触发点。
- **输出**：完赛时间、与基准时间的差、技能触发列表、速度/SP 曲线、单个技能的贡献量，界面可做前后对比与图表展示。

**与真实比赛的差距**：赛道模拟是**单马模拟**，名次、距离差等条件使用近似映射，没有真实对手的逐帧互动，因此堵车、包围、位置意识等涉及多马的判定只是近似。引用结论时请注意这一边界。

## 仓库结构

| 目录 | 内容 |
| --- | --- |
| `core/` | 育成模拟核心：状态机、训练计算、各剧本机制、AI 策略、批量评估 |
| `race/` | 赛道逐帧模拟：赛道数据、技能判定、冲刺求解（移植自 uma-clock-emu，见下方致谢） |
| `compose/` | Compose Multiplatform 界面（桌面/Web 共用 UI） |
| `desktop/`、`web/`、`jvm/` | 桌面端、Web 端与 JVM 入口 |
| `cli/` | 命令行批跑入口 |
| `mcp/` | MCP 服务入口，供外部工具调用模拟 |
| `optimize/` | Python 参数优化脚本（拉面、骏大祭等剧本） |
| `data/` | 文本数据表：马娘、支援卡、技能、赛程与各剧本备忘数据 |
| `docs/` | Web 版构建产物（GitHub Pages） |
| `chat/`、`ocr/`、`utility/`、`Library/` | 辅助模块 |

## 构建与运行

项目使用 Gradle（Kotlin Multiplatform，目标含 JVM / JS / Wasm）：

```bash
# 查看可用任务
./gradlew tasks

# 构建全部模块
./gradlew build
```

Windows 下另有 `build_web.bat`、`build_wasm.bat` 用于构建 Web/Wasm 版。具体的桌面端与 Web 端启动任务以 `./gradlew tasks` 的输出为准（不同版本任务名可能变化）。

## 数据与口径说明

- `data/` 下的数据表为社区维护的文本数据，马娘、支援卡、技能与赛程条目随游戏版本更新可能滞后；使用前请核对数据版本，不要默认是日服最新版。
- 育成评分是模拟器自选的估值口径（分段线性估值 + 技能提示价值），**不是游戏官方评价点**，不能直接与游戏内育成评价分对比。
- 赛道模拟的技能触发与贡献量是单马近似结果；要判断技能在真实多马比赛里是否有效，需要结合真实比赛逐帧数据验证。

## 许可证与致谢

- 本项目采用 **AGPL-3.0** 许可证，详见 [LICENSE](LICENSE)。合并或分发本仓库代码时请注意 AGPL 的传染性要求。
- 原作者：Copyright (c) 2021 mee1080，上游仓库 [mee1080/umasim](https://github.com/mee1080/umasim)。
- `race/` 部分移植自 Romulus Urakagi Tsai（@urakagi）的 [uma-clock-emu](https://github.com/urakagi/uma-clock-emu)。
