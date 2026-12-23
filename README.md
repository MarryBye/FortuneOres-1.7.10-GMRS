# Fortune Ores Redropped

Ore generation and ore drops for Minecraft 1.7.10. The mod puts its own blocks in place of the ores of Minecraft and
other mods. It can also generate them itself, in small vanilla-like veins or in huge, rare veins like GregTech's. An ore block takes on the texture of the
rock it generates in, whether that is stone, deepslate, granite, netherrack or a rock from another mod. Gems and minerals
drop their finished item, metals drop raw ore. Every ore gives experience according to its rarity.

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
Everything can be set per ore: generation, veins, heights, dimensions, biomes, drops, experience and looks.

### Veins

`VeinType` selects the vein shape for all ores, `OreVeinType` for a single one.

- `VANILLA`: small veins, several per chunk. The vanilla ores use the numbers of Minecraft 1.7.10. Shaped by
  `OreVeinSize`, `OreVeinsPerChunk` and `OreVeinChance`.
- `GREG`: flat veins of a single ore, seven blocks thick and up to several chunks wide. There is at most one per 3x3
  chunks; change that with `GregVeinSpacing` and `GregVeinChance`. Which ore a vein holds is drawn by
  `GregVeinWeight`; `GregVeinSize`, `GregVeinDensity`, `GregMinY` and `GregMaxY` shape it.

### Looks

- `HostRocks` lists the rocks an ore block can sit in, as `modid:name[:meta]`. An ore shows the texture of its rock, also
  from a resource pack. The number of a rock is stored in the world, so add new rocks at the end of the list.
  Inside a rock that is not listed, an ore shows a listed rock next to it, or stone.
- `TexturePattern` (1-20), `TextureColor` (`RRGGBB`) and `TextureAnimation` (`NONE`, `PULSE`, `SHIMMER`) set the pattern
  drawn over the rock.

### Drops

- `EnableRawOre` is on for metals and most minerals, and off for ores that drop a finished item: coal, diamond,
  redstone, lapis, emerald and other gems, quartz of any kind, amber and infused shards. With it, this mod's ore and matching ores of other mods drop raw ore.
  `RawOreForAll` in the general settings turns it on for every ore the pack uses.
- The raw ore item is one of 24 colourless patterns, `RawTexturePattern`, tinted with `TextureColor`: 1-8 lumps, 9-19
  crystals, 20-22 gems, 23 dust, 24 scrap.
- `DropFinishedItem` makes an ore block without raw ore drop its gem, crystal or dust; otherwise it drops itself.
  Mined ore blocks always show the first rock and therefore stack. Silk Touch keeps the rock.

### Generation modes

`GenMode` in the general settings decides where every ore comes from. An ore's own `GenMode` is `DEFAULT` and follows it;
set another value there to treat a single ore differently.

- `CUSTOM`: this mod's veins instead of the same ores from Minecraft and other mods.
- `REPLACE`, the default: ores of Minecraft and other mods generate by their own rules, in the same places and amounts, but as this
  mod's blocks. Vein, height and dimension options have no effect. Gravel ores lying on the surface stay as they are.
- `VANILLA`: other ores are left alone and this mod adds none.
- `DISABLED`: the ore does not generate at all.
Fortune can be disabled per ore or capped with `MaxDropWithFortune`; `0` means no cap. Mining experience is on by
default for every ore and can be disabled or tuned with `EnableXpDrop`, `XpDropMin` and `XpDropMax`: common ores
give 0-2 like coal, uncommon 1-3, rare 2-5 like lapis, precious stones 3-7 like diamond, the rarest 4-8. The same range
applies to this mod's ore blocks and matching vanilla or modded ore blocks. An ore block that drops itself gives none. Options whose tooltip mentions a restart
require a game restart after changing them. Until then, an ore switched to `CUSTOM` or `REPLACE` keeps the pack's own generation.

Each generated ore registers one block, or two when `HostRocks` has more than 16 entries. A server and its clients need the same
`config/fortuneores.cfg`: a client that lacks blocks registered on the server cannot join.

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
