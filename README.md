# Fortune Ores Redropped

Ore drops and ore generation for Minecraft 1.7.10. Mining an ore yields a raw ore chunk instead of the finished item.
Chunks can be smelted or processed, and Fortune and Silk Touch apply. World generation is configurable per ore with
three modes: leave foreign generation untouched, generate custom veins with height, biome and dimension filters, or
disable generation while suppressing foreign ore generation. By default every ore is a raw-ore drop and world
generation stays on `VANILLA`, so the pack's existing generation is left untouched.

## Requirements

Fortune Ores Redropped runs on Minecraft 1.7.10 with Forge 10.13.4.1614 and the GT New Horizons runtime stack. Every
entry below is mandatory: the mod does not work without it.

| Dependency | Minimum version | Manual download |
| --- | --- | --- |
| Minecraft Forge | 10.13.4.1614 | [Forge 1.7.10 downloads](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html) |
| lwjgl3ify | 3.1.1 | [Modrinth](https://modrinth.com/mod/lwjgl3ify) |
| UniMixins | 0.3.2-all | [Modrinth](https://modrinth.com/mod/unimixins) |
| GTNHLib | 0.12.17 | [Modrinth](https://modrinth.com/mod/gtnhlib) |
| Hodgepodge | 2.8.23 | [Modrinth](https://modrinth.com/mod/hodgepodge) |
| Angelica | 2.2.52 | [Modrinth](https://modrinth.com/mod/angelica) |
| MBUI | 2.1.0 | [GitHub releases](https://github.com/MarryBye/MBUI-1.7.10-GMRS/releases) |

## Compatible mods

Fortune Ores Redropped has soft integrations for Tinkers' Construct, Thaumcraft, Not Enough Items, Et Futurum Requiem,
Applied Energistics 2, Mekanism, Thermal Expansion, IndustrialCraft 2, and Immersive Engineering. These integrations stay
inactive when the mod is not installed.

## Configuration

Open the mod configuration screen from the Forge mod list. Every option is also stored in `config/fortuneores.cfg`.
Each ore has `EnableRawOre`, `GenMode`, `EnableFortune`, `MaxDropWithFortune`, `EnableXpDrop`, `XpDropMin`,
`XpDropMax`, drop and smelt counts, heights, vein shape, dimension toggles, dimension ids and biome rules.

Generation modes: `VANILLA` leaves foreign generation alone, `CUSTOM` generates this mod's ore blocks and suppresses the
same ore type from Minecraft and other mods, `DISABLED` suppresses foreign generation without generating own blocks.
Fortune can be disabled per ore or capped with `MaxDropWithFortune`; `0` means no cap. Mining experience is on by
default for every ore and can be disabled or tuned with `EnableXpDrop`, `XpDropMin` and `XpDropMax`; the same range
applies to this mod's ore blocks and matching vanilla or modded ore blocks. Options whose tooltip mentions a restart
require a game restart after changing them. Until then, an ore switched to `CUSTOM` keeps the pack's own generation.

Generated ore blocks are registered from the configuration, so a server and its clients need the same
`config/fortuneores.cfg`. A client that lacks blocks registered on the server cannot join.

## Installation

### From a release

1. Download `FortuneOres-<version>-1.7.10-GMRS.jar` from
   [Releases](https://github.com/MarryBye/FortuneOres-1.7.10-GMRS/releases). The plain jar is the playable one; the
   `-dev` and `-sources` jars are not playable.
2. Put it in the `mods/` folder of the instance.
3. Add every dependency from the table above to the same `mods/` folder.
4. Start the game with Forge 1.7.10.

### From source

1. Install JDK 25. The build pins it in `.java-version` and `gradle/gradle-daemon-jvm.properties`.
2. Build the mod:

   ```bash
   ./gradlew build
   ```

3. The playable jar is written to `build/libs/` as `FortuneOres-<version>-1.7.10-GMRS.jar`. Gradle resolves the
   dependencies from `dependencies.gradle` through remote repositories; assets are part of the repository, so the build
   downloads no assets. Do not place dependency jars in `libs/`.
4. `./gradlew runClient` starts a development client with the dependencies already on the classpath. The dedicated
   server can be started with `./gradlew runServer`.

## Source layout

The root `FortuneOres` class is the Forge entry point. Common code lives under `common/config`, `common/ore`,
`common/world` and `common/compat`; client-only UI and tooltip code lives under `client`; mixins live under `mixins`.
The ore catalogue and its 112 append-only entries are in `common/ore/OreCatalog.java`.

## License

MIT. See [LICENSE](LICENSE).
