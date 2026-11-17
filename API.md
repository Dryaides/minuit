# minuit API

Mod id `minuit`. Players install minuit as its own mod: depend on it, never bundle it (no jar-in-jar,
no `include`). Accept any 2.x: `[2.0,3.0)` in `mods.toml` or `neoforge.mods.toml`, `">=2.0.0 <3.0.0"` in
`fabric.mod.json`. See the wiki's Getting started page for the Gradle lines per loader.

## A first screen

```java
// core: pure Java, runs in game and in a bench
public class PetPanel extends PanelComponent {
    public PetPanel(Theme theme, Words words, int left, int top) {
        super(theme, words, left, top);
        add(new ToggleComponent(at(new Box("sit", 10, 30, 180, 20)), words.get("mymod.sit"), false, on -> { }));
        add(new SliderComponent(at(new Box("speed", 10, 56, 180, 20)), 0, 10, 5, v -> { }).step(1));
        add(new ButtonComponent(at(new Box("ok", 10, 90, 80, 20)), words.get("gui.done"), () -> { })
                .role(ButtonComponent.Role.PRIMARY));
    }

    @Override public int width() { return 200; }
    @Override public int height() { return 120; }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        theme.frame().panel(d, theme.palette(), left, top, width(), height());
    }
}

// common: the game side
public class PetScreen extends MinuitScreen {
    public PetScreen() { super("mymod.pet.title"); }

    @Override
    protected PanelComponent build(int w, int h) {
        return new PetPanel(Themes.byId("mymod"), words(), (w - 200) / 2, (h - 120) / 2);
    }
}

MinuitScreen.show(new PetScreen());
```

`MinuitScreen.show(screen)` opens a screen on every loader and version; `MinuitScreen.show(null)`
closes it. `build` runs again on every resize. Always get the theme through `Themes.byId("mymod")`: it returns
the look the player picked for your mod. Every `MinuitScreen` draws the theme tab that opens the
theme page; override `showsThemeTab()` to return false where it must not show (read on every
frame, so a screen can hide it while a drawer folds). `MinuitContainerScreen` has the same hook.
To hide the tab over screens you do not own, call `MinuitClient.hideThemeTab(MyScreen.class)` (the
class and its subclasses) or `MinuitClient.hideThemeTabIn("com.example.mymod.")` (every screen class in
that package). Players turn the tab off with `containerTab` in `config/minuit-client.json`.
Override `drawsBackground()` to return false on a screen that must keep the world in view (a paint
mode over the world): no minuit background, no dim, no blur, whatever background the player picked.
`PanelComponent.keyboardNav(false)` leaves Tab, the arrows, Enter and Space to a screen that uses
those keys itself. An open `DialogComponent` draws over everything the panel draws, its
`drawForeground` and overlay included. `@Incubating DialogComponent.open()` opens over the panel that added
it, so a page inside a shell can open a dialog without holding the shell.

For drawing minuit has no op for yet, each port's `GuiDraw` hands out the game's own draw context:
`game()` (the `GuiGraphics` or `GuiGraphicsExtractor`) from 1.20.1 up, `pose()` (the `PoseStack`) on
1.16.5 to 1.19.2, nothing on 1.12.2. The type changes with the Minecraft version, so code calling it is
per-version code; `@Incubating`.

## Components

```java
add(new TabsComponent(at(new Box("tabs", 0, 0, 200, 18)), List.of("A", "B"), 0, i -> page = i));
add(new ListComponent<Pet>(at(new Box("pets", 0, 20, 200, 80)), 14, renderer, pet -> open(pet)));
add(new StepperComponent(at(new Box("rounds", 0, 104, 80, 16)), 1, 20, 3, v -> { }).onCommit(v -> save(v)));
```

A click inside a list, grid, table, tree or reorder list that hits no row or card clears its selection
(`Deselectable`, `@Incubating`); `onDeselect(Runnable)` hears it, the select callback does not run, and
`deselectOnEmpty(false)` keeps a selection that marks the open page. `PanelComponent.deselectOnEmpty(true)`,
off by default, also clears them on a click on empty panel space and on an Escape no field or overlay used,
before Escape goes back: `add(new ListComponent<Pet>(box, 14, renderer, pet -> band.show(pet))).onDeselect(band::hide);`

`disabled(true, "Not enough gold")` (`@Incubating`) on any widget greys it out, as `active = false` does, and shows
the reason as its tip in place of the usual one until `disabled(false)`; with no reason the usual tip stays. It reads
like the `disabled(index, on, tip)` of tabs, menus and toggle groups: `buy.disabled(gold < price, "Not enough gold")`.

`invalid("Name already taken")` (`@Incubating`) on `TextFieldComponent`, `TextAreaComponent`, `NumberFieldComponent`
and `ComboBoxComponent` draws the red ring a `FormFieldComponent` draws round a field in error and shows the message as
the tip; `invalid()` with no message clears it. The field still takes the value: checking stays the mod's.
`OtpInputComponent.invalid("Code refused")` (`@Incubating`) rings each box the same way; its `invalid()` stays the getter, so `invalid(false)` (the older form, kept) clears it.

`@Incubating TextFieldComponent.masked(true)` makes a password field: each character draws as the family's
`FrameStyle.maskGlyph()` (`*` by default), the caret and selection work on the real text, copy and cut do nothing and
no cut-text tip shows the value; `invalid(...)` still draws its ring.

`ToggleComponent`, `SliderComponent`, `ProgressComponent` and `ListComponent` (`@Incubating`) have a chainable method
for each public field, same name, with the no-argument getter: `new ProgressComponent(box).fraction(0.4F).color(c)`.
A value set this way calls no callback. The fields stay until 3.0. `tooltip`, `active` and `disabled` return the
widget's own type on buttons, toggles, sliders and text fields, so `button.tooltip("x").role(PRIMARY)` compiles.

| Group | Classes |
|---|---|
| Buttons and choices | `ButtonComponent` (`role`: `HERO`, `PRIMARY`, `SECONDARY`, `DESTRUCTIVE`; `selected`; `CONTROL_HEIGHT` (20, the standard button height), `small` 16 px lettered or icon faces; `modes` cycles labelled, tinted states), `ToggleComponent`, `ToggleGroupComponent` (`icon`, `tint` per item, `selectedTint` for an era tab row), `TabsComponent` (`tint` per tab, `accented(theme)` for the page of an era tab row), `DropdownComponent`, `CyclerRowComponent` ("< title / description >") |
| Values | `SliderComponent` (`onChange` while dragging, `onCommit` on release; `notches` labels the ticks of a stepped track), `StepperComponent`, `TextFieldComponent`, `ColorPickerComponent` (`addsToRecent(false)`, `hexEditing()`, `onSwatchDrop` to drag a colour out), `RatingComponent`, `CopyFieldComponent`, `SwatchPickerComponent`, `CoordinatesFieldComponent` (X Y Z fields; `yRange`, `decimals`, `relativeToggle`, `here(supplier)`; `parse` reads a pasted "x y z") |
| Layout | `ScrollComponent`, `SectionComponent`, `GridComponent`, `ListComponent`, `WindowComponent` (movable, place saved in `LayoutStore`, follows its content's size; `defaultScale` for open and reset) |
| Feedback | `MeterComponent`, `ProgressComponent`, `TankGaugeComponent`, `ProcessComponent`, `WaveComponent`, `SpinnerComponent`, `RadialComponent`, `ReelComponent`, `CountdownComponent` |
| Pictures | `AsyncImage`, `PlayerHeadComponent`, `PlayerSkins.of(uuid, name)`, `Draw.image` |
| Minecraft | `ItemPickerComponent`, `RichTextComponent`, `ToastSpec` with `client.Toasts.show(modId, spec)`, `EntityPreviewComponent`, `KeybindFieldComponent`, `KbdComponent` |
| Inventory | `SlotLayout`, `SlotComponent`, `SpecialSlot`, `SlotGridComponent`, `PagerComponent`, `PlayerInventoryComponent`, `EquipmentComponent`, `HotbarComponent`, `ExpandableHotbarComponent`, `HotbarDrag`, `client.MinuitContainerScreen` |
| Forms | `CheckboxComponent`, `RadioGroupComponent`, `NumberFieldComponent`, `OtpInputComponent`, `TextAreaComponent`, `RangeSliderComponent`, `FormFieldComponent`, `FormSummaryComponent` |
| Pickers and search | `ComboBoxComponent`, `TagInputComponent`, `DatePickerComponent`, `CalendarComponent`, `CommandPaletteComponent` |
| Lists and tables | `TableComponent`, `TreeComponent`, `TreeTableComponent`, `ReorderListComponent`, `KanbanComponent`, `TransferComponent`, `ItemRenderers` |
| Navigation | `BreadcrumbComponent`, `PaginationComponent`, `MenubarComponent`, `ContextMenuComponent`, `SidebarComponent`, `StepsComponent`, `AccordionComponent`, `SplitPaneComponent` |
| Stacking | `StackComponent` lays children one under another at their own heights and the stack's width (`gap`, `add`; `vertical(false)` lays them side by side, a child added with width 0 fills the leftover width; `@Incubating padding(6)`, `padding(h, v)` or `padding(Insets)` keeps room inside the box, `@Incubating align(Align.CENTER)` places each child across at its own width or height, `STRETCH` by default); it is the one way to put several widgets in a `DrawerComponent.content` or any single-child slot. `PanelComponent` and `ScrollComponent` place children by hand |
| Surfaces | `DialogComponent`, `DrawerComponent`, `PopoverComponent`, `HoverCardComponent` (placed with `SurfaceSide`, `SurfaceAlign`), `CardComponent`, `AlertComponent`, `HudBubble` |
| Pictures and people | `Picture`, `PictureComponent`, `CarouselComponent`, `LightboxComponent`, `AvatarComponent`, `AvatarGroupComponent`, `BadgeComponent`, `SkeletonComponent` |
| Data | `ChartComponent`, `DonutChartComponent`, `GaugeComponent`, `HeatmapComponent`, `SparklineComponent`, `TimelineComponent`, `WheelComponent`, `StatComponent`, `DescriptionListComponent` |
| Settings | `SettingsPanel` (a settings page: tabs in a rail, rows, search, "Changed" filter, undo), `SettingsModel`, `Setting`, `SettingRowComponent`, `ThemePickerPanel` (the theme page, same panel) |
| Incubating | `AmountFormat`, `BalanceComponent`, `BingoBoardComponent`, `Carry`, `Cart`, `CartComponent`, `CheckoutComponent`, `Currency`, `CyclerRowComponent`, `Decor`, `Deselectable`, `DividerComponent`, `EquipmentComponent`, `ExpandableHotbarComponent`, `FullScreen`, `FullScreenPanel`, `Heading`, `HintBarComponent`, `HotbarDrag`, `HudAnchor`, `HudBar`, `HudCountdown`, `HudCounter`, `HudKeyHints`, `HudLayer`, `HudMode`, `HudPanel`, `HudPart`, `HudScoreBar`, `HudTitle`, `HudWidget`, `InputLine`, `MapComponent`, `MapMarker`, `MapSource`, `MapWaypoint`, `MenuComponent`, `Mesh3D`, `Minuit`, `ModelPreviewComponent`, `MouseGlyph`, `MultiStopToggleComponent`, `OverlayLayer`, `PagerComponent`, `PictureBytes`, `PressStyle`, `PriceTag`, `PriceTagComponent`, `ProcessComponent`, `Product`, `ProductCardComponent`, `ProductCellComponent`, `RowCard`, `Scene3DComponent`, `ScreenBackground`, `SeriesPalette`, `Setting`, `SettingRowComponent`, `SettingsModel`, `SettingsPanel`, `ShopFilter`, `ShopFilterBar`, `ShopToast`, `SideRailComponent`, `Skin`, `SlotPlacement`, `Span`, `SpecialSlot`, `StackComponent`, `StackHand`, `TankGaugeComponent`, `TextComponent`, `TierLadderComponent`, `Tip`, `TipInk`, `TipMemo`, `TipPart`, `VanillaHud`, `VoxelModel`, `WorldAnchor`, `WorldClick`, `WorldTag`, `WorldTags`, `ZoneGaugeComponent`; members of `AmountFormat` (`compact`), `AtlasIcon` (`mask`, `tinted`), `BadgeComponent` (`multiplier`, `pulse`), `BaseComponent` (`background`, `cutTip`, `decor`, `disabled`, `enterFrom`, `menuWells`, `overlay`, `skin`, `tipAt`, `tooltip`), `ButtonComponent` (`busy`, `clearProgress`, `clickableWhileFilling`, `compact`, `disabled`, `done`, `failed`, `fillAngle`, `fillColor`, `filling`, `fillSpeed`, `fillStep`, `holdToConfirm`, `loading`, `Mode`, `modes`, `pressWeight`, `progress`, `relief`, `small`), `CardComponent` (`claimable`), `ChartComponent` (`seriesPalette`), `CheckboxComponent` (`chip`, `chipWidth`), `ColorPickerComponent` (`addsToRecent`, `hexEditing`, `onSwatchDrop`, `SwatchDrop`), `ComboBoxComponent` (`disabled`, `invalid`), `Deselectable` (`deselect`), `DialogComponent` (`open`), `DonutChartComponent` (`seriesPalette`), `Draw` (`alpha`, `blitTinted`, `faded`, `imageTinted`, `itemTip`, `maskOf`, `pixelScale`, `popAlpha`, `pushAlpha`, `shadowText`, `spriteTinted`, `tints`, `tip`), `DrawerComponent` (`footer`, `push`), `DropdownComponent` (`of`, `selected`), `FrameStyle` (`headingInk`, `headingStyle`, `maskGlyph`), `FullScreen` (`Look`, `Part`, `theme`), `FullScreenPanel` (`look`), `Glyph` (`turned`), `GridComponent` (`columns`, `deselect`, `deselectOnEmpty`, `emptyText`, `minCellWidth`, `onDeselect`, `thumbnails`), `HudKeyHints` (`status`), `HudPart` (`frameSeconds`, `frameTicks`), `HudScoreBar` (`Member`), `IconArt` (`item`), `KeyBinding` (`restore`, `state`), `ListComponent` (`deselect`, `deselectOnEmpty`, `emptyText`, `fit`, `max`, `onDeselect`, `rowHeights`, `selected`), `MinuitClient` (`faceOpacity`, `fullScreenBlur`, `fullScreenDim`, `hudMode`, `uiScale`, `uiScaleSteps`), `NumberFieldComponent` (`disabled`, `invalid`), `Palette` (`valueInk`), `PanelComponent` (`deselectAll`, `deselectOnEmpty`, `fullScreen`, `keyboardNav`, `tipAt`), `Picture` (`fill`, `hasRegion`, `region`, `slice`, `sliced`, `tint`), `PriceTag` (`draw`), `ProgressComponent` (`color`, `fillColor`, `fraction`, `restColor`, `split`), `ReorderListComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`), `RichText` (`parse`), `ScreenBackground` (`image`), `SettingsPanel` (`fullScreen`, `hint`, `look`, `slider`), `SliderComponent` (`capped`, `disabled`, `notches`, `value`), `SlotComponent` (`large`), `SlotGridComponent` (`menuKey`, `onPage`, `page`, `paged`, `pager`, `pages`, `shows`, `tipLines`), `SlotLayout` (`hudHotbar`, `playerCellsHud`, `playerMenuEquipment`, `Well`), `SpecialSlot` (`large`), `StackComponent` (`Align`, `align`, `padding`, `vertical`), `StepsComponent` (`body`, `state`, `value`), `TableComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`), `TabsComponent` (`accented`, `badge`, `icon`, `labelOnShown`, `selectedTint`, `tint`), `TextAreaComponent` (`invalid`), `TextComponent` (`Align`, `align`, `heading`, `preferredHeight`, `text`, `tint`, `wrap`), `TextFieldComponent` (`clearButton`, `disabled`, `invalid`, `leadingIcon`, `masked`), `Theme` (`withFace`, `withGameHotbar`, `withSkin`), `ThemePickerPanel` (`fullScreenDim`), `TierLadderComponent` (`compact`, `lead`), `Tip` (`Builder`, `Decor`, `RuleStyle`, `titleLines`), `ToastSpec` (`Count`, `count`, `reward`, `stacked`, `variant`), `ToggleComponent` (`disabled`, `label`, `value`), `ToggleGroupComponent` (`icon`, `selectedTint`, `tint`), `TreeComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`), `TreeTableComponent` (`deselectOnEmpty`, `onDeselect`), `UiSound` (`deny`, `press`), `WheelComponent` (`seriesPalette`), `WindowComponent` (`closing`, `defaultScale`, `page`, `tabs`, `tabSlide`, `tabTrailing`), `WorldAnchor` (`at`, `entity`, `Face`, `face`, `lift`, `point`), `WorldClick` (`use`), `WorldTag` (`anchor`, `backFace`, `content`, `fade`, `hint`, `life`, `Mode`, `mode`, `onClick`, `Painter`, `range`, `seeThrough`, `size`, `WorldTag`, `worldWidth`), `WorldTags` (`add`, `aimed`, `clear`, `get`, `remove`, `themes`) |

`ButtonComponent.relief(float)` (incubating) sets the plate depth from 0, completely flat with no outline, to 1, the full plate; a plain button is 1, `Style.GHOST` is 0 and `RAISED` is 1.

`ButtonComponent.progress(float)` (incubating) turns the face into a progress fill, 0 to 1, for a download or an import: the fill grows inside the outline and bevel ring of every family, cut to its rounded corners, in the palette's accent (`fillColor` to change it). `fillAngle` sets the direction in degrees (0 left to right, 90 bottom to top; other angles give a stair-stepped pixel front), `fillStep` moves the front in whole steps of that many GUI pixels (10 on a 100 px face shows 40 for any value from 0.40 to 0.49), and `fillSpeed` is how many whole faces per second the drawn fill catches up with the value, so a jumpy job still grows smoothly. `busy(true)` sweeps a band for a job of unknown length; under reduced motion the value jumps and the band stands still in the middle. The mod sets the label (`"Installing… 42%"`); minuit draws it in one ink over the fill and another beside it. While filling, the button takes no hover or click (`clickableWhileFilling(true)` keeps them, for a Cancel). `clearProgress()` returns to the plain button and `done("Installed", tint)` ends on a finished label and face colour; `failed("Failed")` ends on an error label on the palette's bad colour with the deny sound, until the next `progress`, `busy` or `clearProgress`. `holdToConfirm(ms)` runs the action only after the button is held that long (mouse, or Enter and Space from the keyboard): the hold shows as the same fill, also under reduced motion, and letting go earlier cancels it. `loading(boolean)` is unchanged.

A custom component draws through `Draw`. `Draw.scissor` takes its box in the same coordinates as a fill
at that point: inside a `Draw.push` the clip moves and scales with what it clips, on every game version.
`@Incubating Draw.shadowText(text, x, y, color)` draws the game's drop shadow under the text, for HUD text over
the world. A `HudPart` reads `frameTicks()` or `frameSeconds()` (`@Incubating`), the time since its last HUD frame,
to animate a count-up or a rising "+N" without a clock of its own.
`@Incubating Draw.hasTexture(texture)` tells whether the game or a resource pack has that texture, from a cache the resource reload clears; `ScreenBackground.image` draws no background for a missing one and logs it once.

A component's default texts ("Nothing here", "No results") come from the `minuit.*` lang keys; a setter
gives a mod its own text.

A button takes an item or a texture as its icon (`ItemView`, `SpriteIcon`); the item shrinks to the
largest crisp size the button fits.

A settings screen: two tabs, three rows. A `Setting` pairs an id and a default with a getter and a setter; the
model tracks changes for "Undo changes", "Changed" and the per-row reset. Rows go under the last `tab`.

```java
SettingsModel model = new SettingsModel();
Setting<Boolean> sounds = model.add(Setting.of("sounds", true, cfg::sounds, cfg::sounds));
Setting<Integer> volume = model.add(Setting.of("volume", 80, cfg::volume, cfg::volume));
Setting<Boolean> hints  = model.add(Setting.of("hints", false, cfg::hints, cfg::hints));
model.onChange(cfg::save).begin();                       // begin() marks the state "Undo changes" returns to

// in MinuitScreen.build(w, h)
return new SettingsPanel(theme, words(), SettingsPanel.left(w), SettingsPanel.top(h), model, "My mod",
        () -> MinuitScreen.show(null), null)
    .tab("sound", Icon.SPEAKER, "Sound")
    .toggle(sounds, "Interface sounds", "A click on every button")
    .slider(volume, "Volume", "Master volume of the mod", 0, 100, 5, v -> v + "%")
    .tab("help", Icon.WRENCH, "Help")
    .toggle(hints, "Hints", "Tips on first use");
```
Keep `model` in a field so the page reopens on the same tab, scroll and search. Other rows: `choice`, `steps`,
`cycler`, `dropdown`, `color`, `text`, `keybind`, `action`, `custom`; `master`, `search`, `headerButton`, `footer`
on the panel. All `@Incubating`. A `Setting<Float>` takes the same `slider` with float bounds and step,
`.slider(scale, "Scale", "", 0.5F, 2F, 0.25F, v -> v + "x")`; `choice(mode, "Mode", "", Mode::label)` on an enum
setting shows segments when they fit beside the title and the plain dropdown when they do not.

### Full-screen screens

A full-screen screen owns the whole window, in one of two modes (`@Incubating FullScreen`). `FRAMED` keeps a margin
and a border round the face, for a page that reads as a window over the game; `EDGE_TO_EDGE` lets the face run past
the window edges, for a map or a long settings list. Both have a header with a title and a hint bar at the bottom.
Extend `FullScreenPanel` and fill `body()`, or lay rows in `columns(min, max, most)`:

```java
class AtlasPanel extends FullScreenPanel {
    AtlasPanel(Theme theme, Words words, int w, int h) {
        super(FullScreen.Mode.EDGE_TO_EDGE, theme, words, w, h);
        title("Atlas").hint("M", "Close", () -> MinuitScreen.show(null));
        add(new MapComponent(body()).source(VanillaMaps.INSTANCE).mapId(mapId)); // the map takes the whole body
    }
}
```

A settings page goes full screen with `SettingsPanel.fullScreen`; framed it keeps one centred column, edge to edge it
fills up to two columns beside the rail:

```java
return SettingsPanel.fullScreen(FullScreen.Mode.EDGE_TO_EDGE, theme, words(), w, h, model, "My mod",
        () -> MinuitScreen.show(null), null)
    .hint("Esc", "Close").hint("Ctrl+Z", "Undo")
    .tab("sound", Icon.SPEAKER, "Sound")
    .slider(volume, "Volume", "Master volume of the mod", 0, 100, 5, v -> v + "%");
```

The player sets four things for every full-screen screen on the theme page's Display tab: Background (none, the
game's own, by default), Screen opacity (80), Backdrop dimming (75) and Blur (on). A screen sets its own defaults with
`look(FullScreen.Look)` on either panel: `Look.NONE.faceOpacity(40).dim(30).blur(false).background("stone")`, a
picture of its own with `image(texture, width, height)`, and `barsOnly()` for a body with no face (header and hint
bar keep theirs, widgets their own plates, the game shows sharp between: dimming 0 and blur off unless set). A player who moved a setting off its default
wins over the screen's default; `fixed(FullScreen.Part.FACE_OPACITY, ...)` makes the screen's value win over the
player. Back to front: the game or the panorama, blur, dimming, background, the face.

## Minecraft parts

- `ItemPickerComponent`: a search grid of every item. Plain words search the name, `@mod` the
  namespace, `#tag` an item tag. Sort by game order, name or mod, ascending or descending, remembered
  per box name; `sortBy(key, label, comparator)` adds a mode of yours (by count, by price).
- `@Incubating TextComponent(box, "Applies to every world.")`: plain text in a palette role (`tint(Palette.Role.TEXT_SOFT)`)
  or a colour (`tint(argb)`), `align(TextComponent.Align.CENTER)`, `heading(Heading.SECTION)`, and `wrap(true)` to wrap
  at the box width instead of one cut line. Its height is its lines (`preferredHeight()`), so it stacks in a
  `StackComponent`. `RichTextComponent` is its twin for formatting codes and links.
- `RichTextComponent`: the game's colour and style codes, written with `§` or `&`; a backslash prints
  the next character as is (`\&`). `[label](https://...)` is a link, opened through the game's
  confirm screen. A raw `https://` URL is a link too, shown by its host (`planetminecraft.com/…`),
  the full URL as tooltip; a closing `.` or `)` stays outside. `RichText.parse(text, false)` keeps it
  as written. `DescriptionListComponent` values and tip lines show raw URLs the same way (a tip
  cannot be clicked).
- `ToastSpec` and `client.Toasts.show(modId, spec)`: a toast in the game's own stack, in the player's
  theme. A spec with a key replaces the toast on screen with the same key.
  `@Incubating ToastSpec.count(0.5, 1, "g")` and `reward(title, icon, 0.5, 1, unit)` count up an amount with
  decimals through `AmountFormat.compact(double, decimals)`; `ToastSpec.Count` takes any `DoubleFunction<String>`.
  `@Incubating ToastSpec.variant(AlertComponent.Variant.ERROR)` gives the toast a severity: an accent stripe, the
  title and, with no icon, the alert icon in the theme's good, warn or bad colour (null keeps the plain toast). Pair a
  failure with `@Incubating BaseComponent.sound().deny()`, a low refusal cue (a host that does not map it plays the click).
- `@Incubating DropdownComponent.of(box, List.of("Easy", "Normal", "Hard"), 1, i -> mode = i)`: a plain select that
  opens its own list, no `Entry` or overlay setter to write; `of(box, values, v -> v.name(), current, v -> ...)` takes
  values with a label function. `selected()` reads the index, `selected(i)` sets it without calling back.
- `EntityPreviewComponent`: an entity or a block in 3D; drag to turn it, or let it follow the mouse.
- `KeybindFieldComponent` over `client.MinuitKeys.binding(KeyMapping)`: a key or mouse button, with
  Ctrl, Shift or Alt held first on NeoForge and Forge (`Ctrl + M`); Fabric binds the key alone. A
  modifier let go on its own binds itself. Escape unbinds, a clash with another binding shows in red.
- Inventory parts: `SlotLayout` gives one layout to a menu (both sides) and its screen.
  `SlotGridComponent`, `PlayerInventoryComponent`, `HotbarComponent` and `SlotComponent` draw the
  wells under the game's items in a `MinuitContainerScreen`, where the game keeps every click. Outside
  a menu they show items with a `long` count (1.2k, 34M) and a click only calls back.
  `@Incubating SlotGridComponent.tipLines((index, item) -> lines)` adds lines (`&c` codes allowed) under a
  cell's item tooltip, the game's own lines kept above.
  `@Incubating SlotGridComponent.paged(total)` shows `rows * cols` slots at a time (callbacks take slot numbers;
  `shows(slot)` feeds `showsSlot`; `pager(box)` makes the `< n/m >` buttons). `@Incubating SpecialSlot` adds a role
  border, a green or red glow for the carried stack and a dimmed ghost item; over a menu slot the ghost shows while it is empty
  (`SlotComponent.menuItem` holds the menu stack). `TierLadderComponent.compact()` and `lead(icon, label)` give a one-line ladder,
  step labels in the tooltip. `@Incubating ListComponent.rowHeights(item -> px)`
  gives rows their own height; without it the fixed height applies. `@Incubating ListComponent.emptyText("No pets yet")`
  and `GridComponent.emptyText(...)` show faint centred text while there are no rows or cells; for an icon, a title
  or an action, put an `EmptyStateComponent` over the list instead.
  Machine screens: `@Incubating TankGaugeComponent(box, capacity, unit)` is a vertical tank or energy gauge (`fill`, `striped`,
  `sprite`, `ticks`, `name`; the tooltip reads the exact amount through `AmountFormat.exact`), `@Incubating ProcessComponent`
  is the furnace arrow or flame filled by `fraction`, and `@Incubating SlotComponent.large()` makes the 26 px result slot.
  `AmountFormat` also holds the units (`FE`, `RF`, `MB`, `B`), `exact` (3,250 / 8,000 mB) and `fluid` (3.25 B).
- On a `MinuitContainerScreen`, override `showsSlot(Slot)` to hide menu slots (a merchant's payment
  slots, rows of a folded drawer). The screen reads it on every frame and every pointer event, and
  treats a hidden slot as inactive: no item, hover, tooltip, click, drag or number key on it. The
  menu's own rules still reach it, so a shift-click or a double-click gather can move items in or out
  as the server decides; make the menu refuse them if that must not happen. `drawsCarried()` returning
  false hides the stack the game draws at the pointer (your scene shows it instead).
  `containerLeft()` and `containerTop()` place the container's corner, read on every `init`; vanilla
  centres it, and `build(leftPos, topPos)` gets your corner. `slotOffsetX(Slot)` and
  `slotOffsetY(Slot)` move where the game draws a slot's item, read on every frame; the pointer finds
  the slot where it is drawn. Feed them the `Glide` that slides the slots' wells (below).
- Slot placement on a `MinuitContainerScreen`: `placedByPanel(Slot)` is true when a slot part of the
  panel draws that menu slot's well at the menu's place. `showsSlot` defaults to it (every slot on a
  screen without a panel), so a kit that only lays out the inventory hides the armour, offhand and
  crafting slots; the pointer never finds a slot no part places, even one `showsSlot` shows. The theme
  draws a placed empty slot's outline from the game's sprite (the armour and offhand ones) as it draws a
  `SlotComponent.empty`, and the game's grey one is never drawn; a part that sets `empty` keeps its own.
  Over the game's player menu, `@Incubating EquipmentComponent(name, x, y, leftPos, topPos, layout,
  crafting)` places the four armour slots and the offhand (and the 2x2 grid with its result) anywhere,
  in a `COLUMN` or a `ROW`, with the theme's ghost of the game's outlines. A kit that leaves them out
  still keeps them safe: while an armour or offhand slot of the menu is unplaced, a shift-click on a
  player slot goes rows to hotbar or hotbar to rows by left clicks instead of the menu's quick move,
  and the offhand key does nothing. A modded menu's quick move into its own unplaced slots stays the
  server's: place those slots or make the menu refuse them.
  `@Incubating placement()` gives the frame's `SlotPlacement`: `placed(index)`, `finds(index)`,
  `shiftX/shiftY(index)`, `reachable(x, y)` (false under the open overlay, a window or an interactive
  widget, where the screen finds no slot) and `covers(x, y)` (true over any part of the panel, so a click
  there does not throw the carried stack). A custom component lists its wells with the `@Incubating`
  `menuWells()` (`SlotLayout.Well`: a box and a shift). `@Incubating labelsFollowPanel()` returning true
  puts the inventory title on the panel's `PlayerInventoryComponent` on every `init`. A menu built for the
  HUD look takes `SlotLayout.playerCellsHud(box)` and `hudHotbar(box)`, both `@Incubating`; the screen
  moves the hotbar slots onto the bar by itself. In a development environment the kit logs a line for
  menu slots no component places and for a title drawn under a widget.
- `@Incubating ExpandableHotbarComponent`: a bar at the screen's edge that unfolds 1 to 3 inventory rows
  on hover. `ExpandableHotbarComponent.bottom(width, height, rows, hud)` (or `top(width, rows, hud)`),
  then `menuSlots(box)` with `SlotLayout.playerInventory` at the menu's own slot positions: the menu's
  player slots show in the bar and its rows, wherever they sit. `targets(() -> drops)` lists the scene's
  `ItemDropTarget.Drop` places; the bar lights the one the carried stack fits (`cued(x, y)`). On a
  `MinuitContainerScreen` the screen feeds `carried` and settles a drag with `HotbarDrag`: a stack picked
  from a slot and released or clicked on a target goes to `Drop.acceptDrop`. When it returns true the
  target owns the move: minuit empties the cursor on the client only, and the target removes the stack
  from the player's carried stack on the server through its own form or menu packet (inserting it
  without taking it from the cursor duplicates it). A stack the target refuses, or released over nothing,
  goes back with a left click on a slot that takes all of it: the slot it came from, else the first
  player inventory slot that does; a result slot (crafting, trade, stonecutter, furnace output) is never
  clicked, and with no such slot the stack stays on the cursor. A stack picked any other way (right
  click, a key) and clicked outside is thrown, as in vanilla. Picking and placing stay the game's slot
  clicks. `hold(true)` keeps the rows open; override `hotbarHoldKey()` with a `KeyMapping` your mod
  registers and the rows stay open while it is held (minuit registers no key of its own).
  `@Incubating` options for a scene that draws it as the game's bar: `rowsGap(px)` (space between bar and rows, default 4),
  `barShift(dy)` (moves the bar alone, set per frame; the rows and `offset()` do not follow), `wholeRows(true)` (menu wells keep every
  row cell while the rows show), `slimWhenHidden(true)` (while the game's HUD is hidden, F1, the bar drops 24 px to a 3 px strip and
  returns when the pointer is on its place; the rows then unfold as usual; default off). Draw it under `Theme.withGameHotbar()` for the game's own art.
- `drawsBackground()` returning false removes only the dim and blur; the panel, wells, hover and
  dropdowns still draw. `drawsLabels()` returning false hides the title and the inventory title (your
  scene draws its own). The labels pass is `final` because the panel overlay (open dropdowns) draws in
  it, after the slot items and before the carried item: do not override the vanilla label method.
- For item list mods (JEI, REI, EMI): `itemUnderMouse()`, `extraAreas()` and `dropTargets()` on both
  screens.

Set `tooltip(...)` on any widget. Tab, the arrows, Enter and Escape work on every panel; a custom
widget joins by overriding `navigable` and `activate`. Animations read `BaseComponent.clock()` and
stop under `BaseComponent.reducedMotion()`, which the player sets in `config/minuit-client.json`.

UI scale (`@Incubating`): the player's `uiScale` in `config/minuit-client.json` is a number of GUI scale steps relative
to the game's GUI Scale (0 follows it, whole steps only, clamped to 1 and the largest scale the window holds).
`MinuitClient.uiScaleSteps()` reads it, `MinuitClient.uiScale(gameGuiScale, guiWidth, guiHeight)` gives the scale to
draw at, and `Draw.pixelScale()` gives screen pixels per drawn pixel inside pushes, for `crispScale` and `snap`.
On 1.20.1, 1.21.1 and 26.x a `MinuitScreen` draws its panel, tab and tooltips at that scale; `build` then gets the
screen size in the panel's coordinates (the game's size over the scale), the background stays full screen, and the
kit maps the mouse, `extraAreas()` and `dropTargets()` back to the game's coordinates. Override `usesUiScale()` to
return false on a screen whose panel lines up with the game's HUD. Container screens stay at the game's scale. A `MinuitScreen` subclass that reads the raw mouse itself (`mouseClicked` and the like) converts it with `panelX(gameX)` and `panelY(gameY)` and reads the scale from `uiScale()` (1 on versions that draw at the game's scale).

`HudLayer` draws every part at that scale.

HUD modes (`@Incubating`): `HudMode` is FULL (every part), MINIMAL (only parts kept there, in a compact form),
IMMERSIVE (parts kept there show when woken, hold 2.5 s, then slide away) or HIDDEN (F1: nothing drawn). The player
picks one of the first three (`MinuitClient.hudMode`, saved as `hudMode`); `HudLayer.mode()` is the one drawn now.
A part says where it stays with `showIn(HudMode...)` (FULL alone by default), reads `compact()` in `update` to size
its MINIMAL form, and calls `wake()` when its value matters; `HudBar.value` and `HudCounter.count` wake on a change,
`HudCountdown` when it starts, under `warnUnder` and on `flash`. Parts slide in from their anchor's side and fade in, slide and fade out,
and glide to a new place after a layout; instant under reduced motion.

`d.pushAlpha(0.5F)` ... `d.popAlpha()` multiplies the opacity of every fill, gradient, text, texture and sprite in
between; nested calls multiply, `d.alpha()` reads the product. Items and entities stay opaque, and text whose faded
alpha drops under 4/255 is skipped (the game's fonts would draw it opaque). A `Draw` of your own applies `faded(argb)`
or `faded(alpha)` where it sends a texture colour, once per draw; fills, gradients and text are faded before they
reach it.

```java
HudLayer.main().add(thirst.showIn(HudMode.FULL, HudMode.MINIMAL, HudMode.IMMERSIVE));
```

A tooltip can be a card (`@Incubating`): `tooltip(Tip.card()...build())`, or `tipAt` on a panel.
A title wider than the card wraps, bold kept, to `Tip.TITLE_LINES` (2) lines; `titleLines(n)` changes it.
`@Incubating IconArt.item("minecraft:diamond")` or `IconArt.item(itemView)` makes an item icon for a header or a toast.

```java
Tip.card().center().line(Span.chip("UNCOMMON", Palette.Role.GOOD), Span.of(" Light Helmet", Palette.Role.TEXT).bold())
        .line(Span.of("-13 POWER", Palette.Role.BAD)).rule().left()
        .line(Span.icon(heart), Span.of("+57", Palette.Role.GOOD), Span.of(" Max Health", Palette.Role.TEXT_SOFT))
        .row(Span.of("HONEYGUARD SET 2/4", Palette.Role.ACCENT), Span.icon(helmet), Span.icon(chest),
                Span.icon(legs).dim(), Span.icon(boots).dim())
        .line(Span.chip("4", Palette.Role.TEXT_FAINT).dim(), Span.of(" Kills heal 2.1% of your health", Palette.Role.TEXT_SOFT))
        .rule().hint("{Shift} more details").hint("{mouse:right} Into the goblin's sack", Palette.Role.ACCENT)
        .build();
```

`Span` is a piece of a line: text, `Span.icon` (8 px), `Span.chip` (a filled pill); `dim()` greys it. Icons and
chips never split; `Span.keys("{E}")` puts key caps and mouse glyphs inside a line (`InputLine` template) and the
row grows to hold them. A line's wrapped rows start after its leading icons and chips. `center()` centres the parts added
after it, `left()` goes back. `row(left, right...)` keeps the right side on the first row. `hint` takes an
`InputLine` template and draws key caps and mouse glyphs, also in the game's own box. A card that changes while a
key is held (Shift for details) is rebuilt by the caller with a `TipMemo` key that includes the key state; the
layout is cached per equal tip.

`rule()` takes an optional style and label: `rule(Tip.RuleStyle.DASHED)`, `rule("Set bonus")` (label centred, as
`DividerComponent` draws it), `rule(Tip.RuleStyle.ORNAMENT)` (a centred mark, ends fading out, as under a title).
`decor(role or rgb, looks...)` dresses the frame in one colour, kept at 3:1 on the face: `Tip.Decor.BORDER`, `GLOW`,
`CORNERS`, `BAND` (behind the header or the first part; its words re-inked to 4.5:1). Each frame family draws them
in its own shape: `card().decor(Palette.Role.GOOD, Tip.Decor.BORDER, Tip.Decor.BAND)` for an uncommon item,
`decor(0xFF55FF, Tip.Decor.GLOW)` for a rarity colour of your own.

`Glide` slides anything in and out, eased on the clock: `new Glide(Slide.DOWN, 170)`, then `show()`
and `hide()`, which turn back mid-way without a jump, `replay()` for something that opens, and
`snap(shown)` for no motion. `widget.glide(glide, 58)` draws a widget 58 px off its place while away;
it takes no click or keyboard stop until it rests at its place. For your own drawing, read
`offsetX(distance)`, `offsetY(distance)` or `progress()` on each frame. Easings: `OUT_CUBIC`
(default), `IN_OUT_CUBIC`, `LINEAR`. Tab pages glide the same way.

## Tags in the world

A tag (`@Incubating WorldTag`) is a minuit component shown at a place in the world. It faces the camera, keeps its
size on screen, wears the player's theme and is drawn on the same layer as the speech bubbles. The mod adds it with
`WorldTags.add`; the one under the crosshair is aimed: its content gets the crosshair as its mouse point, so hover
frames and tooltips work, and its hint line shows.

A price plate on the north face of a block, opened with the use key:

```java
WorldTags.add(new WorldTag("mymod", "plate:" + x + ":" + z,
        WorldAnchor.face(x, y, z, WorldAnchor.Face.NORTH).at(0.5, 0.5).lift(0.3),
        new PriceTagComponent(new Box(0, 0, 40, 12), cost))
    .range(5).hint("Buy")
    .onClick(click -> {                       // true consumes the key, so the game does not act on it
        if (!click.use()) return false;       // click.attack() is the other key
        Net.sendBuy(x, z);
        return true;
    }));
```

A label above a position, gone after 30 ticks:

```java
WorldTags.add(new WorldTag("mymod", "spawn", WorldAnchor.point(0.5, 70, 0.5), label).life(30).seeThrough(true));
```

Anchors: `WorldAnchor.face(x, y, z, Face)` (`.at(u, v)` is a point of the face, 0 to 1 across and up it, default 0.5, 0.5;
`.lift(blocks)` moves it off the face, default 0.05), `WorldAnchor.point(x, y, z)`, and `WorldAnchor.entity(networkId,
over)` (`over` blocks above the entity's head; hidden while the client has no such entity). `Face` has the game's
`Direction` order: DOWN, UP, NORTH, SOUTH, WEST, EAST.

Options, all setters returning the tag:

| Option | Default | Meaning |
|---|---|---|
| `range(blocks)` | 8 | hidden past this distance from the camera |
| `fade(blocks)` | 1 | fades out over the last blocks of the range; 0 is a hard edge |
| `seeThrough(on)` | false | drawn through blocks; off, a block between the camera and the tag hides it |
| `backFace(on)` | false | a face tag stays drawn when the eye is behind its face |
| `size(guiScale)` | 1 | constant size on screen, as a multiple of the GUI scale |
| `worldWidth(blocks)` | off | as wide as this in the world, so it shrinks with distance (never under half the GUI size) |
| `life(ticks)` | forever | removed after this many client ticks |
| `hint(line)` | none | one line under the tag while it is aimed |
| `onClick(handler)` | none | gets the attack and use keys while the tag is aimed |

`new WorldTag(modId, id, anchor, w, h, painter)` takes a `WorldTag.Painter` (`paint(Draw, Theme, Box, boolean aimed)`)
in place of a component, for content you draw yourself. `tag.anchor(...)` moves a tag and `tag.content(...)` swaps its
component.

Lifecycle: tags are client side and keyed by mod id and id; adding a second tag with the same pair replaces the first.
The mod adds and removes its own (`WorldTags.remove(modId, id)`, `clear(modId)`, `get(modId, id)`). Minuit clears
every tag on disconnect and when the client's level changes (dimension, respawn). Packets that tell the client which
tags to show are the mod's. `WorldTags.themes(Function<String, Theme>)` picks the theme per mod id; the player's
theme is the default.

Versions: tags display on every port. The click needs an input mixin (`WorldTagInputMixin`), present on 1.16.5 and
later and absent on 1.12.2, where `onClick` never fires.

A mode that lays the tag flat on the face is planned for a later release; `mode(WorldTag.Mode.FACING)` is the only
value now.

## Checking a layout

A text that does not fit is cut with an ellipsis, and minuit shows its full text as a tooltip on hover with no code
from you. `cutTip(false)` on a component (`@Incubating`) turns that off for it and its children, for a marquee or a
teaser cut on purpose.

To find cuts while you build, start the game with `-Dminuit.layoutCheck=true`: each cut text is logged once. With
`-Dminuit.inspect=true` (the Inspector, a dev tool) F8 toggles an outline on every widget, a red one on each cut text,
and a card for the widget under the pointer with its class, box and palette roles; `-Dminuit.inspect.key=<code>`
picks another key. The inspector also turns the layout check on. Both are for development and are not API.

## Speech bubbles

```java
WorldBubbles.say(pet.getId(), "Sit!");                                  // over an entity, client side
add(new BubbleComponent(at(new Box("hint", 10, 30, 160, 40)), "Pick a card")); // inside a panel
```

A new phrase over the same entity replaces its bubble. `say(id, text, lifeTicks)` sets how long it
stays; `clear(id)` and `clearAll()` remove bubbles.

## Server side

```java
Form form = Form.custom("mymod:settings")
        .title(Text.lit("Settings"))
        .toggle("pvp", Text.lit("PvP"), false)
        .button("save", Text.lit("Save"), Role.PRIMARY)
        .build();
MinuitServer.forms().open(player, form, new FormHandler() {
    @Override public void pressed(FormSession session, String id) {
        if (id.equals("save")) save(session.value("pvp"));
    }
});
```

`MinuitServer.forms()` shows a form on a player's screen. minuit draws it when the player's client has
minuit, else the player gets a vanilla dialog. Call it on the server thread. `Form.menu(...)` builds a
list of buttons, `Form.notice(...)` a yes or no question. Form types live in
`dev.dryaides.minuit.form`.

`MinuitServer.client(player)` returns the player's `ClientInfo`, empty when their client has no
minuit: `MinuitServer.client(player).filter(c -> c.has(ClientInfo.FORMS))`.

A Paper plugin opens the same forms through `PaperForms.of(plugin).forms()`.

### Paper plugins

A plugin shades `minuit-paper` and `minuit-protocol` into its jar and relocates both under its own
package, so its copy never resolves to another plugin's classes:

```groovy
plugins { id 'com.gradleup.shadow' version '<current>' }
dependencies {
    implementation 'dev.dryaides:minuit-paper-26.1.2:2.0.1'
    compileOnly 'io.papermc.paper:paper-api:26.1.2.build.74-stable'
}
shadowJar {
    relocate 'dev.dryaides.minuit', 'com.example.myplugin.libs.minuit'
}
```

Several plugins on one server can each shade a copy. The copies find each other through one Bukkit
service of the JDK type `ConcurrentMap`, which relocation leaves alone: they share the session ids
and the record of which plugin's form each player sees, so a form from one plugin ends another's as
`REPLACED` and only the plugin that showed a form reads its input. A copy built on another wire
protocol than the first one enabled throws at `PaperForms.of`; update the plugins together.

A form encodes to at most 256 KiB on `minuit:screen`, under the 1 MiB that vanilla and Bukkit allow
for a plugin message. `open` throws `IllegalArgumentException` for a bigger form and leaves the shown
one in place; split it into tabs or several forms.

`DialogCommand` shows any of the plugin's forms as the vanilla dialog, to check the fallback:
register it under a command such as `/minuit dialog <form id> [player]` (permission `minuit.dialog`).

## What is API

The API is stable within 2.x: no 2.x minor release breaks it. That covers public types in
`dev.dryaides.minuit`, `dev.dryaides.minuit.client`, `dev.dryaides.minuit.server` and
`dev.dryaides.minuit.form` (forms and `ClientInfo`). Not API: anything in a package named `internal`,
`dev.dryaides.minuit.wire` (see `FORMS_WIRE.md`), and types marked `@Internal`, which are minuit's host and
loader glue, public only because another minuit package names them. Host state (sound cues, clock, held
keys, motion) is read through `BaseComponent`'s static getters; only minuit's host sets it. Methods added to `Draw` or `PanelComponent`
within 2.x always have a body, so subclasses keep compiling.

Types marked `@Incubating` may change in a minor release; they leave incubation by losing the mark.
`FrameStyle` parts added after 1.0 (`plate`, `dot`, `row`, `popup`, the mixed `checkbox`, `radio`)
have a default drawn from the palette and `corner()`, so a family needs no new code.

Themes: see `THEMES.md`.

## Credits

The first widgets were inspired by the mod Laura by Vyrriox (MIT). Its licence ships in the jar at
`META-INF/licenses/mods-mc-laura-MIT.txt`.

The paint bucket icon comes from [Pixel Icons](https://nikoichu.itch.io/pixel-icons) by nikoichu (CC0).
