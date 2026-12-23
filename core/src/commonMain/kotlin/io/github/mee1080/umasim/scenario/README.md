# 剧本代码总览（scenario/）

15 个剧本各一个子文件夹，点进去有该文件夹的中文介绍（README.md）。

| 编号 | 剧本 | 文件夹 |
| --- | --- | --- |
| 1 | URA | [`ura/`](ura/) |
| 2 | 青春杯 | [`aoharu/`](aoharu/) |
| 3 | 大型 Live（偶像杯） | [`live/`](live/) |
| 4 | 巅峰杯 | [`climax/`](climax/) |
| 5 | 贤者（智者杯 / Grand Masters） | [`gm/`](gm/) |
| 6 | L'Arc（凯旋门） | [`larc/`](larc/) |
| 7 | UAF（运动会） | [`uaf/`](uaf/) |
| 8 | 大豊食祭（种田） | [`cook/`](cook/) |
| 9 | 机器杯 | [`mecha/`](mecha/) |
| 10 | 传奇杯 | [`legend/`](legend/) |
| 11 | 无人岛 | [`mujinto/`](mujinto/) |
| 12 | 温泉杯 | [`onsen/`](onsen/) |
| 13 | BC（Beyond Dreams） | [`bc/`](bc/) |
| 14 | 拉面杯 | [`ramen/`](ramen/) |
| 15 | 骏大祭 | [`shuntaisai/`](shuntaisai/) |

同级通用文件：`Scenario.kt`（剧本注册表）、`ScenarioCalculator.kt`（剧本计算接口）、`ScenarioEvents.kt`（剧本事件接口）。
