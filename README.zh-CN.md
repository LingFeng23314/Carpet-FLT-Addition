# Carpet FLT Addition

**简体中文 | [English](README.md)**

这是一个基于 [Carpet](https://github.com/gnembon/fabric-carpet) (fabric-carpet) 的扩展模组，主要面向生存规则、假人自动化和村民交易。

| 游戏版本 | 开发状态 |
|---|---|
| 26.3 | 开发中 |

## 依赖

- 适用于 Minecraft 26.3 的 [Carpet](https://modrinth.com/mod/carpet)
- [Fabric Loader](https://fabricmc.net/use/) 0.19.5 或更高版本
- Java 25

## 索引

- [规则与命令](#规则与命令)
- [从源码构建](#从源码构建)
- [许可证](#许可证)

## 规则与命令

使用 `/flt` 查看扩展版本和已更改的规则，使用 `/flt list` 查看全部规则。以下规则默认关闭。

| 本次开服启用 | 效果 |
|---|---|
| `/flt noCreeperGrief true` | 普通和高压苦力怕爆炸不破坏方块，伤害和击退不变，TNT 不受影响。 |
| `/flt infinityBowNoArrows true` | 无限弓无箭也能射击。有箭时保留原版弹药优先级和消耗方式。无箭时射出的箭不能在生存模式下拾取。 |
| `/flt lavaStrider true` | 深海探索者在岩浆中也能提高移动速度，岩浆伤害照常。远端玩家需在客户端安装 FLT 和 Carpet 才能获得加速。 |
| `/flt missingToolsPlus pickaxe` | 选择镐 `pickaxe`、斧 `axe`、锹 `shovel` 或锄 `hoe` 加速挖掘玻璃和玻璃板。掉落条件不变，`#none` 关闭。 |
| `/flt leashableMinecarts true` | 手持拴绳右键矿车即可牵引，再次右键解绳。关闭规则后保留已有牵引关系。原版客户端可拴绳、解绳，显示绳线需客户端安装 FLT 和 Carpet。 |
| `/flt limitPillagerPatrolSpawn true` | 每名巡逻队成员生成前都要检查所在维度和附近玩家的怪物上限。没有刷怪统计时跳过本次生成。 |

布尔规则设为 `false` 即可关闭。要让设置在重启后生效，可用 `/flt setDefault noCreeperGrief true`，按需替换规则名和值。命令沿用 Carpet 的权限和语言设置。

原版客户端可以加入并使用服务端功能。要获得完整的玻璃挖掘加速，客户端也需安装 FLT 和 Carpet。工具速度达到瞬挖条件时，原版客户端仍可由服务端直接破坏玻璃。

## 从源码构建

使用 JDK 25 和项目自带的 Gradle Wrapper。

| 平台 | 命令 |
|---|---|
| Windows (PowerShell) | `.\gradlew.bat clean build` |
| Linux / macOS | `sh ./gradlew clean build` |

构建产物位于 `build/libs/`，安装时选择不带 `-sources` 的 JAR。依赖版本见 [gradle.properties](gradle.properties)。

`build` 包含 JUnit 测试和 `architectureCheck`。后者检查模块依赖、服务端对客户端类的引用及 Mixin 注册。真实注入还需分别在独立服和单人内置服验证。

内部性能统计默认关闭。需要诊断 FLT 规则变更通知时，在运行游戏的 JVM 参数中加入 `-Dflt.profile=carpet`。退出存档时，日志分别汇总最近 1,200 个已记录游戏刻的主线程和异步耗时，单位为纳秒。

可手动运行 [Build 工作流](.github/workflows/build.yml) 构建并查看 JAR 的 SHA-256 校验值。选择与正式版号匹配的标签并勾选 `keep_jar` 后，构建产物会保留 7 天。工作流不会自动发布 Release。

## 许可证

本项目采用 **GNU LGPL 第 3 版或任何后续版本**（`LGPL-3.0-or-later`），详见 [LICENSE](LICENSE) 和 [COPYING](COPYING)。
