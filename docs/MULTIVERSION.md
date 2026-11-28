# minuit per Minecraft version

How the code is split so one library builds for 1.16.5, 1.18.2, 1.19.2, 1.20.1, 1.21.1 and 26.1.2 to 26.3, and how to add or fix a version.

## Layers

| Layer | Path | Holds | Minecraft on the classpath |
|---|---|---|---|
| core | `core/src/main/java` | every behaviour: widgets, themes, input routing, glide, bubble maths, toast timing, nine-slice, part tables. Java 17. | none |
| protocol | `protocol/` | wire format of the data-driven screens. Java 17. | none |
| shared common | `common/src/main` | classes whose Minecraft names are the same on every version (`Screen`, `Entity`, `ItemStack`, `KeyMapping`, `ServerPlayer`). Compiles unchanged against all variants. Java 17 source. | yes |
| port dirs | `common/src/port<dir>/java` and `/resources` | glue only: turn a game object into a core type, call core, apply the result. | yes |
| loader glue | `fabric/src/port<dir>`, `neoforge/src/port<dir>`, `forge/src/port<dir>` | entry points and registration; `forge/src/main` keeps only `mods.toml`. | yes |

Packages keep their names across layers (`dev.dryaides.minuit.client` has classes in core, common and a port dir). A public class keeps its fully qualified name when it moves.

Core reaches the game through the bridges in `core/.../internal/port` (`GamePlatform`, `ScreenBridge`, `TextureBridge`, `SkinBridge`, `ToastBridge`, `WorldView`, `ClientWire`, `KeyCodes`, `KeyStroke`, `CameraPose`, `Speaker`). `Platform` holds one slot per bridge with a no-op default, so benches and the site run without a game. The variant's `port/mc/Bridges.install()` fills the slots, and each loader's client entry calls it first.

## Versions

| Minecraft | `port_dirs` | `port_variant` | Loaders | Java |
|---|---|---|---|---|
| 26.1.2 | `11x-26x,12x-26x,26x,26` | `26` | NeoForge, Fabric, Paper | 25 |
| 26.2 | `11x-26x,12x-26x,26x,26_2` | `26_2` | NeoForge, Fabric, Paper | 25 |
| 26.3 | `11x-26x,12x-26x,26x,26_3` | `26_3` | NeoForge, Fabric, Paper | 25 |
| 1.21.1 | `1165-12x,11x-26x,12x-26x,12x,1201-1211,1204-1211,1211` | `1211` | NeoForge, Fabric | 21 |
| 1.20.4 | `1165-12x,11x-26x,12x-26x,12x,1201-1211,1201-1204,1204-1211,1204` | `1204` | NeoForge | 17 |
| 1.20.1 | `1165-12x,11x-26x,12x-26x,12x,1201-1211,1201-1204,1201` | `1201` | Forge, Fabric | 17 |
| 1.19.2 | `1165-12x,11x-26x,1165-11x,11x,1192` | `1192` | Forge, Fabric | 17 |
| 1.18.2 | `1165-12x,11x-26x,1165-11x,11x,1182` | `1182` | Forge, Fabric | 17 |
| 1.16.5 | `1165-12x,1165-11x,1165` | `1165` | Forge, Fabric | 8 |

1.12.2 (`port_dirs=1122`, Java 8) sits outside this layout: `legacy_forge=true` makes `settings.gradle` include only `:core-java8` and `:forge1122`, which builds Forge 14.23.5.2860 on RetroFuturaGradle with MCP names (stable 39) from `common/src/port1122`, `forge/src/port1122` and three `common/src/main` files that name no Minecraft type.

`gradle/versions/<mc>.properties` sets these. `port_dirs` lists folder suffixes: span dirs widest first, then the generation, version last; the last must equal `port_variant` (`common/build.gradle` throws otherwise). The rule for every port dir: a version compiles the dirs its `port_dirs` lists, and a class or resource exists once among them and `src/main`. A span dir `port<first>-<last>` holds what a range of versions shares: `common/src/port1165-12x` is compiled by every version from 1.16.5 to 1.21.1 and by no other. `<first>` and `<last>` are port tokens; the range runs, in Minecraft version order (1.12.2 left out), from the first version listing `<first>` to the last one listing `<last>`, and every version in it lists the span. A listed span with no folder yet is skipped by Gradle. A new span token comes with its first file and only when it removes about 50 code lines or more. A generation dir (`26x`, `12x`, `11x`) holds what the versions of that generation share, a version dir holds what differs. `11x` is the generation before `GuiGraphics`: `GuiDraw` wraps the frame's `PoseStack` and the `GuiComponent` statics, and carries the pose to the model-view stack for each item draw, which the item renderer of those versions reads instead; the 1.18.2 and 1.19.2 dirs differ only in `GameScreens` (text components, FOV option) and `ThemeReload` (resource listing). A class lives in one dir of a version's list, never two.

Renamed spans. 1.21.11 shares most of its GUI code with 26.x, where the game renamed `GuiGraphics` to `GuiGraphicsExtractor`, `render*` to `extract*` and a few draw calls. The spans 1.21.11 shares with 26.x (`port_renamed_dirs` in `gradle/versions/1.21.11.properties`: `12111-26x`, `12111-26_2`, `12111-26`, in common and the loaders) are written in 26.x names. For 1.21.11 only, Gradle copies them to `build/renamed/port<dir>/java` through the table `gradle/renames/26x-to-12111.tsv` (`port_renames`) and compiles the copy; each row rewrites text inside its line, so compile errors and stack traces carry the span file's line numbers. Rows are literal, applied in file order, and match at word boundaries; the table holds names and mixin target strings, never logic, which goes in a per-version class with the same name and signature (`port/mc/GameAccess` in `port12111` and `port26x`). Short draw calls are renamed with their receiver (`g.text(`, `graphics.text(`), so span code keeps the game context in a variable named `g` or `graphics`. `:common:checkPortRenames` fails the 1.21.11 build on a row that matches nothing. Edit the span dir, never the renamed copy; a 1.21.11 name written in a span compiles on 1.21.11 and breaks the 26.x build. A later port adds rows, or a second table, instead of copies.

`settings.gradle` reads `-Pmc_version` (default 26.1.2) and includes `:forge` when the properties file has `forge_version`, `:neoforge` otherwise, and `:paper` when it has `paper_api_version`. The loader modules (`multiloader-loader.gradle`) recompile the sources of `:core`, `:protocol` and `:common` against their own Minecraft, add `src/port<dir>` for each `port_dirs` entry, and write `META-INF/minuit/build.properties` (`mc_version`, `loader`, `port_variant`, `port_dirs`).

## Build one version

```
./gradlew build -Pmc_version=26.1.2 --no-daemon
```

Replace `26.1.2` with `26.2`, `26.3`, `1.21.1`, `1.20.1`, `1.19.2`, `1.18.2` or `1.16.5`. Use `-Dorg.gradle.jvmargs=-Xmx2G` and at most 4 workers. `build` includes `:common:fence`.

## Fences

`python tools/fence.py <tree>` (also `:common:fence`, run by `check`) enforces:

- `common/fence.tsv`: per file in `common/src/main`, how many distinct Minecraft names it uses (`net.minecraft` and `com.mojang` imports and fully qualified names). A file over its row fails, and a file with no row that names Minecraft fails. The numbers only go down.
- `src/main` stays Java 17 source: no `Math.clamp`, `getFirst`, `getLast`, `removeFirst`, `removeLast`, guarded or record patterns in `case`, or unnamed `_`.
- Port dirs: a version's listed dirs plus `src/main` hold each class and resource path once (`minuit.mixins.json` included); a span token listed by a version outside its range, or missing from a version inside it, fails; a port file with no Minecraft type fails (move it to core; a `main_overrides` stand-in is allowed); two dirs holding the same code fail when a listed dir covers exactly their versions, and the message names it (a span listed before its folder exists leaves the pair to the copy ratchet). The loaders' version dirs (`fabric/`, `forge/`, `neoforge/` `src/port<dir>`) take the same checks, where a loader API import also counts as version-bound.
- Java 8 floor: the files compiled at level 8 (the `1165` and `1122` port dirs of common and the loaders, `common/src/main` less `main_overrides`, `fabric/src/main` and `modmenu-api`) use no `var`, record, sealed type, switch arrow or switch expression, text block, `instanceof` pattern or `List/Set/Map.of`. Every port dir listed by a Java 17 version and a later one (`12x`, `11x-26x`, `12x-26x`, `1165-12x`) takes the Java 17 rules of `src/main`.
- Copy ratchet, `tools/fence-copies.tsv`: same-named classes in two port dirs (common and loaders) are compared on code lines; per class, the lines held by copies beyond the first at 85% and 95% similarity may not rise, and no new pair of copies may appear. A pair that only moved into a span (its dirs meet the versions of a baseline pair) is not new. A rise means the shared part goes to core, to `common/src/main` or to a span dir. When a count falls the check passes and asks for `python tools/fence.py <tree> --write-copies`, which rewrites only that file (`--write` leaves it alone).

Before raising a ceiling, move the logic to core or the file to the generation dir. If the growth is real glue (a new port dir, a new bridge implementation), run `python tools/fence.py <tree> --write`, read the diff of both `.tsv` files, and commit it with the change that justifies it. A new port dir gets its row the same way.

## Java 8 (1.16.5)

1.16.5 runs on Java 8 and predates the 1.17 render rewrite, so it has its own dir `1165` and no generation dir: fixed-function GL (`RenderSystem.pushMatrix`, `color4f`, `TextureManager.bind`), no key constants in `InputConstants` (GLFW's), log4j instead of slf4j.

- Core and protocol are never recompiled there. `:core-java8:java8ModJar` is the JvmDowngrader jar (`java8CoreJar`, stubs under `dev/dryaides/minuit/jvmdg`) with Gson 2.8.9 relocated to `dev/dryaides/minuit/shaded/gson`: 1.16.5 ships Gson 2.8.0, which lacks `JsonParser.parseString`. The loaders compile against it and carry it in their jar (`multiloader-loader.gradle`, `java_version=8`). `settings.gradle` includes `:core-java8` for any version with `java_version=8`.
- `:common` compiles nothing on 1.16.5: neither NeoForm nor ModDevGradle sets up a Minecraft before 1.17. It hands its sources to the loaders, which compile `src/main` and `port1165` at Java 8.
- `main_overrides` in the version file lists `src/main` classes that cannot compile there (`GameItems`: `ItemStack.is(tag)` came in 1.18). The version dir holds its copy; `:common` and the loaders leave the `src/main` one out. The other versions never see the key.
- `forge_loom=true` makes `settings.gradle` build `:forge` from `forge/build-loom.gradle`: Architectury Loom in Forge mode (Forge 36, Mojang names, the jar remapped to SRG with the refmap), because ModDevGradle refuses an MCP config without Mojang names (`NFRT currently does not support MCP versions ... pre 1.17`).

## Obfuscated versions

26.x ships unobfuscated. 1.21.1 and older do not.

- Fabric: `fabric/build.gradle` reads `fabric_obfuscated=true` and applies `dev.architectury.loom-remap` with `loom.officialMojangMappings()`, otherwise `loom-no-remap`. The remapping variant sets `useLegacyMixinAp = true` and `defaultRefmapName = 'minuit.refmap.json'`, the refmap that the 12x and 11x `minuit.mixins.json` name. NeoForge on 1.21.1 runs Mojang names and needs no refmap.
- Forge (1.18.2 to 1.20.1): `forge/build.gradle` applies `net.neoforged.moddev.legacyforge` with `version = <minecraft_version>-<forge_version>`. The jar is reobfuscated to SRG, so the Mixin processor (`org.spongepowered:mixin:0.8.5:processor`) writes the refmap at compile, and the manifest carries `MixinConfigs` because Forge 40 to 47 do not read mixin configs from `mods.toml`. The published jar is `reobfJar` in `build/libs`; `build/devlibs` has Mojang names.
- `:common` compiles against plain vanilla: NeoForm on 1.21.1 and 26.x, ModDevGradle `legacyforge` with `mcpVersion` on 1.18.2 to 1.20.1 (no NeoForm there).

The Forge compile floors are `forge_version=47.1.0` (1.20.1), `43.2.0` (1.19.2) and `40.2.0` (1.18.2). A later patch's API is a compile error on purpose.

## Vanilla light parts

The vanilla family draws the game's own textures so resource packs apply. `core/.../internal/PartTable` maps each `GuiPart` (button idle, hover, disabled, slot, hotbar, tooltip, checkbox, slider, tab, scroller) to art:

| Table | Art | Used by |
|---|---|---|
| `PartTable.ATLAS` | GUI sprite id (`minecraft:widget/button`, `minecraft:container/slot`), drawn with `blitSprite`; the sprite `.mcmeta` does the nine-slice | 26x, 1211 |
| `PartTable.WIDGETS` | region of `textures/gui/widgets.png` or a container texture, with a nine-slice border, drawn by core `NineSlice` | 1201 |
| `PartTable.LEGACY_WIDGETS` | as `WIDGETS`, but the slider uses the button art (no `slider.png` in those jars) and tabs have no row (no `tab_button.png`) | 11x |

The variant's `GuiDraw.guiPart` resolves the part. Renderers without a game (site, bench) get `false` and draw their pixel copies. If 1.21.1 lacks a sprite id, give that part a `Region` row in the 1211 table.

## Version ranges

`gradle/ranges.tsv` lists which game versions each released file covers, one row per (file, game version):

| Column | Meaning |
|---|---|
| `file` | file id, `<loader>-<floor>` |
| `loader` | `forge`, `neoforge`, `fabric` or `paper` |
| `mc` | a game version the file declares |
| `build` | the `gradle/versions/<build>.properties` that game version is built from |
| `from`, `to` | the file's whole range, both closed; `to` is the last version a boot proved |

A one-version file is named `minuit-<loader>-<mc>` and keeps the range its properties file declares. A range file is named `minuit-<loader>-<from>-<to>` (file and Maven artifact) and declares exactly `[from,to]`. `python tools/ranges/gen.py` prints the names and ranges, `--list` the game versions per file (read by the release script), `--check` fails when the properties drift from the table, `--write` rewrites their range keys.

To cover one more game version with an existing file: compile its sources against that version, boot a scripted client on it, then add the row, raise `to` on every row of the file, run `gen.py --write` and `--check`. A failed boot opens a new file (or a new build) from that version instead. Never add a row before its boot passed.

## Add a Minecraft version

1. Pick the generation. Same generation as an existing one (26.4 after 26.3): reuse its generation dir. A new API generation: a new `<gen>x` dir.
2. Create `gradle/versions/<mc>.properties`. Copy the nearest file and set `minecraft_version`, the range keys, `neoform_version` and `neoforge_version` (or `forge_version`), `fabric_version`, `fabric_loader_version`, `port_variant`, `port_dirs`, the `pack_*` formats, `paper_api_version` (26.x), and `fabric_obfuscated=true` if the jar is obfuscated.
3. Create `common/src/port<variant>/java` (and `fabric/src/port<variant>`, `neoforge/src/port<variant>` where the loader glue differs). Start from the nearest version's files.
4. Build with `./gradlew build -Pmc_version=<mc> --no-daemon`. Fix compile errors in the version dir. If the same file serves a range of versions, put it in the narrowest span or generation dir that covers them. The copied version file carries the spans; add the new version to each span its range now reaches.
5. Check the key codes: `KeyCodes` is filled from the version's own `InputConstants.KEY_*`; never write a number by hand.
6. Run the checks below, then update the version table here and in `README.md`.

## Fix a version

Find where the failing symbol lives. In `src/main`, it exists on every version: fix it there. In a span or generation dir, the folder name gives the versions to build. In a version dir, it affects only that version. Behaviour (a rule, a number, an order) belongs in core with a test, never in a port dir.

## Before merging

- `./gradlew build -Pmc_version=<v> --no-daemon` for every version the change touches (all seven for a change in `src/main`, `core` or a bridge). The fence runs inside.
- Core tests: `./gradlew :core:test -Pmc_version=26.1.2 --no-daemon`. The tests have no Minecraft, so one version is enough. `:common:test` only when dialogs change; it runs on 26.x only.
- Testbench (needs the showcase site sources, see the header of `testbench/run.sh`): `bash testbench/run.sh [shots folder]` draws every widget, window, form, reel, bubble and slot scene against the 26.1.2 merged jar. Look at the shots.
