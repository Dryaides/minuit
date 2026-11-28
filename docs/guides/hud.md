# HUD

```java
HudBar thirst = new HudBar("mymod", "thirst", HudAnchor.BOTTOM_CENTER, 81).label("Thirst").tone(HudBar.Tone.ACCENT);
HudLayer.main().add(thirst.visibleWhen(() -> Thirst.enabled()));
// on each client tick
thirst.value(Thirst.level() / 20F);
```

minuit draws `HudLayer.main()` on every frame outside screens, between the game's HUD and its chat, each
part in its mod's theme.

| Part | Use |
|---|---|
| `HudBar(modId, id, anchor, width)` | a filled bar: `label`, `text`, `icon`, `tone`, `color`, `fillColor`, `value(0..1)` |
| `HudPanel(modId, id, anchor, maxLines)` | a box of text lines: `title`, `line(index, words)`, `widths(min, max)` |
| `HudWidget(modId, id, anchor, component)` | any component, such as a `MeterComponent` |
| `HudBubble` | a speech bubble a HUD part draws itself, where no panel or entity can host one |

- A part starts at its `HudAnchor` (nine places), moves past the vanilla HUD and the parts added before it
  with 2 px between, then stays on screen. `at(anchor, dx, dy)` adds an offset; `z(order)` sets the draw order.
- A part added with the same mod and id replaces the old one; `remove(modId, id)` takes it out.
- Render thread only. Update values from a tick; do not rebuild parts.
- `at(leader, dx, dy)` places a part `dx`, `dy` from another part's top left corner, and it follows that part
  wherever it goes: a gauge beside a dial.

## The player's layout

Every part is editable: the player opens "Edit HUD" from the "Other mods" tab, a key (unbound by default)
or your own button through `MinuitClient.editHud(modId)`. They drag parts (the anchor becomes the screen third
holding the part's centre), scale them by whole GUI-scale steps, and hide them. The layout is saved in
`config/minuit-hud.json`, over a modpack's `minuit/modpack/hud.json`. Your `at(...)` is the default: after the
player moved a part, a later `at` changes the default only. The editor names a part from the lang key
`hud.<modId>.<id>`, else from its id with `_` turned to spaces.
