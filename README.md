# Fortune Ores Redropped

Ore drops and ore generation for Minecraft 1.7.10 on the GT New Horizons stack.

Mining an ore yields a raw ore chunk instead of the finished item. Chunks can be smelted or processed, and Fortune and Silk Touch apply. Ore generation is configurable per ore: replace a vanilla ore, suppress duplicate generation, or leave an ore untouched. Defaults cover the vanilla ores and keep emerald as a raw-only drop.

## Build

```bash
./gradlew build
```

The jar is written to `build/libs/`. Dependencies are declared in `dependencies.gradle`.

## License

See `LICENSE`.
