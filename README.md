# Carpet FLT Addition

**[简体中文](README.zh-CN.md) | English**

An extension mod for [Carpet](https://github.com/gnembon/fabric-carpet) (fabric-carpet) focused on survival rules, fake-player automation and villager trading.

| Game Version | Development Status |
|---|---|
| 26.3 | In development |

## Dependencies

- [Carpet](https://modrinth.com/mod/carpet) for Minecraft 26.3
- [Fabric Loader](https://fabricmc.net/use/) 0.19.5 or later
- Java 25

## Index

- [Rules and Commands](#rules-and-commands)
- [Building from Source](#building-from-source)
- [License](#license)

## Rules and Commands

Use `/flt` to check the extension version and active settings. `/flt list` shows all registered rules. Both rules below are off by default.

| Enable for the current session | Effect |
|---|---|
| `/flt noCreeperGrief true` | Normal and charged creeper explosions leave blocks intact. Damage, knockback and TNT behavior stay unchanged. |
| `/flt infinityBowNoArrows true` | Infinity bows can fire without ammunition. Existing arrows retain their usual priority and consumption. Survival players cannot pick up arrows created by this rule. |

Replace `true` with `false` to disable a rule. To keep a setting across restarts, use `/flt setDefault noCreeperGrief true` with the desired rule and value. Commands follow Carpet's permissions and language setting. Vanilla clients can use these features on a server running the extension.

## Building from Source

Use JDK 25 and the included Gradle Wrapper.

| Platform | Command |
|---|---|
| Windows (PowerShell) | `.\gradlew.bat clean build` |
| Linux / macOS | `sh ./gradlew clean build` |

The mod JAR is in `build/libs/`. The `-sources.jar` file contains source code only. See [gradle.properties](gradle.properties) for dependency versions.

`build` runs the JUnit tests and `architectureCheck`. The latter checks module dependencies, server references to client classes, and Mixin registration. Verify actual injections on both dedicated and integrated servers.

Profiling is off by default. To measure FLT rule change notifications, add `-Dflt.profile=carpet` to the game's JVM arguments. When the world closes, the log reports separate main-thread and asynchronous timings in nanoseconds for up to 1,200 recent ticks.

The [Build workflow](.github/workflows/build.yml) runs manually and reports the JAR's SHA-256 checksum. Select a matching stable release tag and enable `keep_jar` to retain the artifact for seven days. The workflow does not publish a release.

## License

This project is licensed under **GNU LGPL v3.0 or later** (`LGPL-3.0-or-later`). See [LICENSE](LICENSE) and [COPYING](COPYING).
