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

Use `/flt` to check the extension version and active settings. `/flt list` shows all registered rules. The list is empty while the gameplay rules are being rebuilt.

Both commands follow Carpet's command permissions and language setting. You can use them with a vanilla client on a server running the extension.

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
