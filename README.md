# EOTP Core

[独立源码仓库](https://github.com/dqyxuyu2778/EOTP-Core) · [构建指南](BUILDING.md) · [源码范围](SOURCE-SCOPE.md)

面向 Minecraft 1.21.1、NeoForge 21.1.265 和 Java 21 的 EOTP 核心模组。当前公开版本为 `0.0.270-dev`，模组 ID 为 `eotp_core`。

**本仓库用于阅读、修改、编译和测试源码。** 私有美术、模型资源、音频、关卡数据、整合包配置和实际 KubeJS 脚本均未随源码分发。部分渲染、场景和注册逻辑需要这些外部资源。请勿把生成的 `-code.jar` 装入存档或替换游戏中的模组。

## 从哪里开始

| 目录 | 内容 |
| --- | --- |
| [核心入口](src/main/java/dev/eotp/core/EOTPCore.java) | 注册、生命周期和联动入口 |
| [主源码](src/main/java/dev/eotp/core) | 物品、机器、特殊资源、能力、配方、网络、渲染及其他模组集成 |
| [维度移植](forks) | BetterEnd、BetterNether、Eden Ring 和 More Planets 的适配源码与构建配置 |
| [可选终端适配](src/appliedEffect/java) | 两个应用药水终端适配入口，默认不编入，单独提供对应的 API 时可以启用 |
| [独立测试](src/test/java) | 不需要整合包存档、配方脚本或美术文件的测试 |

[MMCR EOTP Edition](https://github.com/dqyxuyu2778/MMCR-EOTP-Edition) 包含多方块框架、Extra 扩展和相关的机器适配。构建时先编译 Core。Core 无需预装 MMCR 或独立 Extra。

## 2026-12-31 更新

同步 Lychee 6.7.3 的 JEI 槽位与悬停修正。方块和流体保留原有索引，返还容器独立占槽。相关客户端适配只在 Lychee、JEI 和 Ponder 同时加载时生效。[槽位测试](src/test/java/dev/eotp/core/compat/lychee/ConversionSlotsTest.java)覆盖流体、带组件的物品、容器返还和双触发物。

## 构建

按 [构建指南](BUILDING.md) 准备公开编译依赖和 IceAndFire-CE 适配分支，再运行 Gradle Wrapper。仓库中没有第三方模组 JAR、整合包锁文件或部署脚本。依赖的版本和摘要记录在 [编译清单](gradle/public-libraries.json) 及 [冰火编译清单](gradle/iceandfire.json)。

## 许可和改动

EOTP 自有源代码按 [GNU GPL 第 3 版](LICENSE)（`GPL-3.0-only`）发布。第三方代码保留各自的许可、署名和例外，具体见 [NOTICE](NOTICE) 和 [来源索引](notices/README.md)。Gradle Wrapper 保留 [Apache 2.0 许可](gradle/wrapper/LICENSE)。未包含的素材不在此次授权范围内。

公开版于 2026-12-29 整理。为使源码可独立编译，公开版调整了构建输入、两个可选终端适配入口和 BetterEnd 的鞘翅渲染层。详细变更见 [公开范围](SOURCE-SCOPE.md)。OpenAI Codex 协助代码整合、公开版构建、文档和测试。此项目由社区维护，与原模组作者无隶属关系。
