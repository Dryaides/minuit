# Frame bench, 1.20.1 Fabric

A dev mod outside common/ and outside the minuit jar. With `config/minuit_bench.properties` in the game dir, it
opens a screen 60 ticks after the player is in a world, turns vsync and the frame cap off, and times one demo state
at a time (bench/demos) in each theme: 120 warm frames, then 600 timed frames per case. For each case it logs the
frame time (render to render, world behind included), the panel's own draw time, and the Draw calls the panel made
per frame (fills, text, blits, images, game GUI parts, items, scissors, pushes). It then logs the median of the
rounds per state, scale and theme, writes `[bench] DONE` and closes its screen. Keys and defaults: FrameBenchMod's
javadoc.

## Run

1. Build the minuit 1.20.1 Fabric jar and the bench:

       ./gradlew -Pmc_version=1.20.1 -Pingame_bench :fabric:build :ingameBench:build

   Both jars land in fabric/build/libs. Builds without `-Pingame_bench` never see the bench.
2. Put both jars in a 1.20.1 Fabric client with `config/minuit_bench.properties`, and enter a world.

To compare a patch: run once, apply it, redo both steps. Only compare runs made on the same machine state.

## Read the result

In the client's `logs/latest.log`:

    grep "\[bench\] MEDIAN" latest.log

One line per state and scale:

    [bench] MEDIAN scale=2 Dialog/<state>: | bubbly:<chroma>:light 2.310 ms/frame, panel 0.840 ms, fills 1234 | bedrock:<chroma>:light 1.100 ms/frame, panel 0.200 ms, fills 210 (frame x0.48, panel x0.24 of the first)

- `ms/frame` is the whole frame; `panel` is the CPU time of the panel's draw call alone, where 1.20.1 pays for each
  fill. `x` figures compare each theme with the first one listed.
- `fills` is the fill count per frame: a patch that folds fills shows here first; the ms show whether it paid.
- The per-case lines (`grep "\[bench\] case"`) give the spread between rounds and the other call counts.
- `[bench] SCRIPT` or `[bench] THREW` lines name a demo script that failed in game; its numbers are not comparable.
