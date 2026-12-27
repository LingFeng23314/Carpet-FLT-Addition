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

使用 `/flt` 查看扩展版本和已更改的规则，使用 `/flt list` 查看全部规则。当前正在重建玩法规则，列表暂为空。

两条命令沿用 Carpet 的命令权限和语言设置。服务端安装扩展后，原版客户端也可使用。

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
