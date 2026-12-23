# Tools

## Ore patterns: `BuildPatterns.java`

An ore block has no texture of its own. While the game builds its block atlas, the mod takes the texture of the rock the
ore sits in, lays a colourless pattern over it and tints the pattern with the ore's `TextureColor`.

The patterns live in `src/main/resources/assets/fortuneores/textures/blocks/pattern_<number>.png`. They are derived from
the ore overlays in `texture_input/overlays/`: the script drops the colour, moves the mean brightness to 128, where the
mod shows the configured colour unchanged, and stretches the contrast.

```bash
java tools/BuildPatterns.java
```

To add a pattern, append the name of an overlay to `PATTERNS` in the script, run it and raise
`OreLooks.PATTERN_COUNT`. Numbers are written in players' configs, so never reorder the list.

## Raw ore patterns

The raw ore items work the same way, without a rock behind them: `textures/items/raw_<number>.png`, built by the same
script from the items in `texture_input/raw/`. Files starting with `mojang_` are Minecraft item textures; the others are
the mod's earlier raw ore items. To add one, append it to `RAW_PATTERNS` and raise `OreLooks.RAW_PATTERN_COUNT`.
