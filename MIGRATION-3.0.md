# Moving from minuit 2.x to 3.0

```java
// 2.x
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.theme.Themes;

// 3.0
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.theme.Themes;
```

minuit 3.0 moves most types out of `dev.dryaides.minuit` into `widget`, `theme`, `draw` and `internal`.
Your code changes its imports and its reads and writes of public fields (section 5).
The binary names change, so a 2.x jar of your mod cannot run on minuit 3.0.
Your 2.x jar declares `[2.0,3.0)`, so the loader refuses the mix instead of crashing.
Build your mod against 3.0 and declare `[3.0,4.0)`.

## 1. Run the codemod

```
python -I tools/migrate_minuit3.py path/to/your/src --map tools/minuit3-packages.tsv --dry-run --diff
python -I tools/migrate_minuit3.py path/to/your/src --map tools/minuit3-packages.tsv
```

The first line shows the changes, the second writes them.
The codemod needs Python 3 and nothing else.

What it rewrites in every `.java` file under the folder you give:
- single-type, nested and static imports;
- fully qualified names in code;
- `import dev.dryaides.minuit.*;` becomes one import per minuit type the file uses
  (`--wildcard` gives one `.*` import per new package instead).

It leaves strings and comments alone; `--strings` and `--comments` rewrite names there too.
It prints the names it cannot resolve. It never writes outside the folder or through a symlink.

On three mods with 7 to 33 minuit files, the dry run left 0 names unresolved.

## 2. Where each type went

These types stay in `dev.dryaides.minuit`:
`AmountFormat`, `Box`, `Ease`, `Feature`, `Glide`, `HeldKeys`, `Incubating`, `InputKey`, `Insets`, `Internal`, `KeyBinding`, `KeyPress`, `Minuit`, `MotionStyle`, `Slide`, `Spring3`, `UiSound`, `Words`.

Every other public type moved:

| New package | Types |
|---|---|
| `dev.dryaides.minuit.draw` | `AsyncImage`, `AtlasIcon`, `Draw`, `EntityView`, `FramedIcon`, `Glyph`, `Hit3D`, `Icon`, `IconArt`, `ItemView`, `MaskIcon`, `Mesh3D`, `Picture`, `PictureBytes`, `RichText`, `Shapes`, `SpriteIcon`, `TextMeasure`, `TextureIcon`, `TileIcon`, `VoxelModel` |
| `dev.dryaides.minuit.internal` | `GlassFrame`, `GlassPalette`, `ItemTipLook`, `ThemeChoices`, `ThemeTab`, `TipDelay`, `TipLayout` |
| `dev.dryaides.minuit.theme` | `BubbleStyle`, `Decor`, `FillColor`, `FrameStyle`, `FrameStyles`, `Heading`, `OrbitFrame`, `Palette`, `Paper`, `PressStyle`, `ScreenBackground`, `SeriesPalette`, `Skin`, `Theme`, `ThemeChoice`, `ThemeFamily`, `Themes` |
| `dev.dryaides.minuit.widget` | `AccordionComponent`, `AlertComponent`, `AttitudeComponent`, `AvatarComponent`, `AvatarGroupComponent`, `BadgeComponent`, `BalanceComponent`, `BaseComponent`, `BingoBoardComponent`, `BreadcrumbComponent`, `Bubble`, `BubbleComponent`, `ButtonComponent`, `CalendarComponent`, `CardComponent`, `CarouselComponent`, `Carry`, `Cart`, `CartComponent`, `ChartComponent`, `CheckboxComponent`, `ChecklistComponent`, `CheckoutComponent`, `ColorPickerComponent`, `ComboBoxComponent`, `CommandPaletteComponent`, `ContextMenuComponent`, `CoordinatesFieldComponent`, `CopyFieldComponent`, `CountdownComponent`, `Currency`, `CyclerRowComponent`, `DatePickerComponent`, `DescriptionListComponent`, `Deselectable`, `DialogComponent`, `DialogueComponent`, `DividerComponent`, `DonutChartComponent`, `DrawerComponent`, `DropdownComponent`, `EditableLabelComponent`, `Effect`, `Effects`, `EmptyStateComponent`, `EntityPreviewComponent`, `EquipmentComponent`, `ExpandableHotbarComponent`, `FillPattern`, `FloatingParticlesComponent`, `FootprintGridComponent`, `FootprintState`, `FormFieldComponent`, `FormSummaryComponent`, `FullScreen`, `FullScreenPanel`, `GaugeComponent`, `GraphLayout`, `GridComponent`, `HeatmapComponent`, `HeldItemCard`, `HintBarComponent`, `HotbarComponent`, `HotbarDrag`, `HoverCardComponent`, `HudAnchor`, `HudBar`, `HudBubble`, `HudCamera`, `HudCombo`, `HudCompass`, `HudCountdown`, `HudCounter`, `HudDamageNumbers`, `HudEventLog`, `HudKeyHints`, `HudLayer`, `HudMode`, `HudPanel`, `HudPart`, `HudRewardReveal`, `HudScoreBar`, `HudTitle`, `HudWaypoint`, `HudWidget`, `IconTileComponent`, `InputLine`, `ItemDropTarget`, `ItemLookup`, `ItemPickerComponent`, `ItemRenderers`, `ItemSource`, `ItemTipRules`, `KanbanComponent`, `KbdComponent`, `KeybindFieldComponent`, `LabeledButtonRowComponent`, `LayoutStore`, `LightboxComponent`, `ListComponent`, `MapComponent`, `MapMarker`, `MapSource`, `MapViewComponent`, `MapWaypoint`, `MarkSize`, `MenuComponent`, `MenubarComponent`, `MeterComponent`, `ModelPreviewComponent`, `MouseGlyph`, `MultiStopToggleComponent`, `NodeGraphComponent`, `NoticeComponent`, `NumberFieldComponent`, `On`, `OnceHints`, `OtpInputComponent`, `OverlayLayer`, `PageStackComponent`, `PagerComponent`, `PaginationComponent`, `PanelComponent`, `PartyListComponent`, `PictureComponent`, `PlayerEntry`, `PlayerHeadComponent`, `PlayerInventoryComponent`, `PlayerListOverlay`, `PlayerListPart`, `PopoverComponent`, `PriceTag`, `PriceTagComponent`, `ProcessComponent`, `Product`, `ProductCardComponent`, `ProductCellComponent`, `ProgressComponent`, `RadarComponent`, `RadialComponent`, `RadioGroupComponent`, `RangeSliderComponent`, `Rarity`, `RatingComponent`, `ReelComponent`, `ReorderListComponent`, `RewardReveal`, `RewardStripComponent`, `RichTextComponent`, `RowCard`, `RowItemStrip`, `Scene3DComponent`, `ScreenAreas`, `ScrollComponent`, `SectionComponent`, `Setting`, `SettingRowComponent`, `SettingsFile`, `SettingsModel`, `SettingsPanel`, `SettingsTemplate`, `ShopFilter`, `ShopFilterBar`, `ShopToast`, `SideRailComponent`, `SidebarComponent`, `SkeletonComponent`, `SliderComponent`, `SlotComponent`, `SlotGridComponent`, `SlotLayout`, `SlotPlacement`, `Span`, `SparklineComponent`, `SpecialSlot`, `SpinnerComponent`, `SplitPaneComponent`, `StackComponent`, `StackHand`, `StatComponent`, `StatusBarComponent`, `StepperComponent`, `StepsComponent`, `SurfaceAlign`, `SurfaceSide`, `SwatchPickerComponent`, `TableComponent`, `TabsComponent`, `TagInputComponent`, `TankGaugeComponent`, `TextAreaComponent`, `TextComponent`, `TextFieldComponent`, `TextLayout`, `TextStyle`, `ThemePickerPanel`, `ThemePreview`, `TierLadderComponent`, `TimelineComponent`, `Tip`, `TipCardComponent`, `TipFrame`, `TipInk`, `TipMemo`, `TipPart`, `TipStat`, `TitleFont`, `ToastArt`, `ToastComponent`, `ToastSpec`, `ToggleComponent`, `ToggleGroupComponent`, `TransferComponent`, `TreeComponent`, `TreeTableComponent`, `UnitFrameComponent`, `VanillaHud`, `WaveComponent`, `WheelComponent`, `WindowComponent`, `ZoneGaugeComponent` |

The full map, one row per type, is `tools/minuit3-packages.tsv`.
Types in `internal` are not API: if you used one, tell us what for.

## 3. Removed

| Removed | Use instead |
|---|---|
| The 20 deprecated `ThemePickerPanel` boxes | The theme picker's current page (deprecated since 2.0) |
| `Themes.LEATHER`, `FrameStyles.LEATHER` | Another family. A player's saved leather choice opens as Bubbly cream. |
| `MenubarComponent.popup()`, `popup(Box)`, `TagInputComponent.popup()` | Nothing: the menus and the suggestion list open on the overlay layer. Remove the `add(bar.popup())` line. |
| `HudPanel.stripe(argb)`, `RowCard.edge(argb)` | `tint(argb)`: the whole frame takes the colour, in the theme's shape. |
| `HudLayer.positions(LayoutStore)` | Nothing: the player places HUD parts in minuit's HUD editor, saved in `config/minuit-hud.json`. Declare a part's default with `at(...)`. |
| `Draw.itemTooltipLines(item)` (for renderers) | `Draw.itemTip(item)`, lines of `Span`s. |
| `iconArt(...)` on `Crumb`, `ComboBoxComponent`, `Command`, `ContextMenuComponent.Item`, `KanbanComponent`, `SidebarComponent.Item`, `TableComponent.Column` | `icon(IconArt)`, or `icon(Function)` where it took a function. |
| `TapeComponent.marker(value)`, `marker(value, argb)` | `mark(0, value, Mark.LINE)`, `mark(0, value, Mark.LINE, argb)`. The line is now drawn in the warn colour, not the good colour. |
| `GaugeComponent.marker(value)`, `marker()` | `mark(0, value, Mark.LINE)`; `mark(0)` reads the value back. The line is now drawn in the warn colour. |
| `CentredBarComponent.marker(value)` | `mark(0, value, Mark.LINE)`. The line is now drawn in the warn colour. |
| `SettingsPanel.railBadge(IntFunction<IconArt>)` | Nothing: the method is gone and 3.0 has no replacement. |
| `ModIcons` | Nothing: the type moved to `internal` and is not API. |
| `ThemePickerPanel.chatBubbles(on, set)`, `wholeGame(on, set)` | `chatBubbles(on, back, source, set)`, `wholeGame(on, back, source, set)`: `back` is the default the setting returns to, `source` (`ThemePickerPanel.Source(boolean modpack, Set<String> mods)`) says who asked for the setting. |
| `ToastSpec` canonical constructor (10 components) | The record has 11: `accent` (an ARGB colour for the card's frame, 0 for none) is last. The 5, 7, 8 and 9-argument constructors stay; a call to the old 10-argument one (`..., variant, width, keyHint`) needs a trailing `0`, and a record pattern needs the 11th name. |
| `SlotLayout.Well` record (4 components) | 5 components: `(box, shiftX, shiftY, ghost, ownsItem)`. The 3-argument and 4-argument constructors stay; a record pattern needs the 5th name. |
| `HudWaypoint.Waypoint` | New type in 3.0, so no 2.x code names it. The nested record is not public: read markers through the `HudWaypoint` methods. |
| 110 public fields on 44 types | Private. Read with `x()`, write with `x(v)`; section 5 lists them all. Examples: `toggle.value` becomes `toggle.value()`; `button.label = "Save"` becomes `button.label("Save")`; `ListComponent.selected = 2` becomes `selected(2)`. |

`ReorderListComponent`, `TimelineComponent` and `TreeComponent` keep `iconArt(Function)`: they already have `icon(Function<T, Icon>)`, and a second `icon(Function<T, IconArt>)` would clash for a lambda.

## 4. Behaviour changes

| Change in 3.0 | To get the 2.x behaviour |
|---|---|
| A `ScrollComponent` keeps its declared height. | `scroll.fit(true)` shrinks it to 80% past its maximum. |
| Built-in icons draw from their 16 x 16 art, fitted into the row. | `Icon.withGlyphs9(theme)` brings back the 9 x 9 art; `iconSize(9)` keeps rows compact. |
| A screen whose mod registers no theme, and whose player picked none, wears Bedrock (light) instead of Vanilla: `Themes.defaultTheme()` is `Themes.BEDROCK`. | Register `Themes.VANILLA.as("mymod")` at client init. |
| The inventory theme tab is off until your players turn it on. | Nothing to do in code. |
| A feature lights up only when a mod uses it. | Nothing to do if your mod calls the feature. |
| Game-wide looks (theme tab, themed tooltips and toasts, whole-game theme, player list, held item card, chat bubbles, Bedrock hotbar) stay off unless the player, the modpack or a mod turns them on. | List the ones your players should get in your metadata, `minuit_features` (API.md, "What lights by use"), or call `Minuit.features().turnOn`. A player's or modpack's setting still wins. |
| Client settings are typed `ClientKey<T>` values, replacing `ClientConfigFile.Settings`. | Read settings through their `ClientKey`. A 2.x settings file is upgraded on first launch. |
| The UI scale picker gains Auto, stored as `uiScale` = 1000 (`MinuitClient.UI_SCALE_AUTO`). | Going back to 2.x reads Auto as the largest scale; pick a step again. |

## 5. Fields become methods

```java
// 2.x
button.label = "Save";
if (toggle.value) { ... }
hud.guiWidth = width;

// 3.0
button.label("Save");
if (toggle.value()) { ... }
hud.guiWidth(width);
```

The public fields of 2.x are private in 3.0.
Each one is read with a method of its name and set with the same name and one argument.
Instance setters return the component, so calls chain: `new ToggleComponent(...).value(true).tooltip("Sound")`.
A setter does what the field write did, except that `visible(...)` runs the component's appear and disappear effects,
`StepperComponent.value(...)` and `RangeSliderComponent.low(...)` and `high(...)` clamp to the range, and
`TextMeasure.font(...)` drops the measured-text caches. No setter calls the component's change callback.

`BaseComponent.x`, `y`, `w` and `h` stay readable as fields inside a component class that extends it, for draw code.
Code outside the component uses `x()` and `x(int)`.
`visible`, `active`, `focused`, `tooltip` and `motionStyle` do not stay readable that way: a subclass that reads
`visible` or `focused` calls `visible()` or `focused()`.
`HudCamera` and `HudCamera.Point` are new since 2.3.0, so no 2.x code reads their fields; the rows below are for 3.0 code.

The codemod does not rewrite field accesses: it cannot tell a component's `x` from another type's.
The compiler lists every one; each fix follows the table.

| Type | Fields |
|---|---|
| `BaseComponent` | `x`, `y`, `w`, `h`, `visible`, `active`, `motionStyle`, `focused`; `tooltip` is set with `tooltip(List)` and read with `tooltipLines()` |
| `BubbleComponent` | `text`, `anchorX`, `style` |
| `ButtonComponent` | `label`, `role`, `icon`, `content`, `style`, `selected`, `maxScale`; `themeIcon` is set with `icon(Icon)` and read with `themeIcon()` |
| `CheckboxComponent` | `label` |
| `CyclerRowComponent` | `wrap` |
| `DropdownComponent` | `label`, `primary`, `lines` |
| `EntityPreviewComponent` | `view`, `yaw`, `pitch` |
| `ExpandableHotbarComponent` | `unfoldsOnHover` |
| `GridComponent` | `selected` |
| `HotbarComponent` | `selected`, `framesSelection` |
| `HudCamera` | `ready`, `x`, `y`, `z`, `yaw`, `pitch`, `fov` |
| `HudCamera.Point` | `x`, `y`, `onScreen`, `behind`, `dirX`, `dirY`, `distance` |
| `IconTileComponent` | `label` |
| `ItemPickerComponent` | `selected` |
| `KeybindFieldComponent` | `listening` |
| `ListComponent` | `selected`, `fit`, `max` |
| `MeterComponent` | `live` |
| `MultiStopToggleComponent` | `label` |
| `PlayerHeadComponent` | `skin` |
| `PlayerInventoryComponent` | `label` |
| `ProcessComponent` | `fraction`, `color` |
| `ProgressComponent` | `fraction`, `color`, `fillColor`, `restColor` |
| `RangeSliderComponent` | `low`, `high` |
| `ReorderListComponent` | `fit`, `max` |
| `ScrollComponent` | `fit`, `max`, `step`, `bottomRoom` |
| `SectionComponent` | `title`, `open` |
| `ShopFilter` | `query`, `sort`, `inStockOnly`, `affordableOnly` |
| `SliderComponent` | `value`, `capped` |
| `SlotComponent` | `item`, `count`, `menuItem`, `marked`, `dragged`, `empty` |
| `SpinnerComponent` | `color` |
| `StepperComponent` | `value`, `caption` |
| `TextFieldComponent` (static) | `clipboard` |
| `TextMeasure` (static) | `font`; setting it also drops the measured-text caches |
| `ThemePreview` | `look`, `name`, `selected` |
| `ToastComponent` | `toast` |
| `ToggleComponent` | `label`, `value` |
| `ToggleGroupComponent` | `required` |
| `VanillaHud` | `guiWidth`, `guiHeight`, `hidden`, `statusBars`, `healthRows`, `armour`, `air`, `mountRows`, `contextualBar`, `offhand`, `attackIndicator`, `bossBars`, `goodEffects`, `badEffects`, `chat`, `chatWidth`, `chatHeight`, `chatBottom`, `subtitles`, `sidebar`, `crosshair`, `playerList` |
| `WaveComponent` | `live`, `color` |
| `WindowComponent` (static) | `layouts` |
| `ZoneGaugeComponent` | `fill`, `fillColor` |

## 6. What the codemod cannot do

- Rebuild and republish your mod with the `[3.0,4.0)` range, in the same week as minuit 3.0.
- Replace what section 3 removes.
- Turn field accesses into method calls (section 5).
- Check your screens after the behaviour changes in section 4, mostly scroll boxes and icon rows.
- Names built at run time (reflection, class names in strings): run with `--strings` or fix them by hand.

## 7. Leaving `@Incubating`

These types follow semantic versioning from 3.0: the HUD set (`HudAnchor`, `HudLayer`, `HudMode`, `HudPart`,
`HudWidget`, `HudBar`, `HudPanel`, `HudTitle`, `HudKeyHints`, `HudCounter`, `HudCountdown`), settings (`Setting`,
`SettingsModel`, `SettingsPanel`, `SettingRowComponent`, `SettingsFile`), `Effect`, `Effects`, `On`, `Heading`,
`FullScreen`, `FullScreenPanel`, `TextComponent`, `TextStyle`, `Tip`, `Span`, `Currency`, `Product`, `Rarity`,
`SpecialSlot`, `Carry`, `SideRailComponent`, `TierLadderComponent`, `DividerComponent`, `NoticeComponent`,
`MenuComponent`, `PagerComponent`, `StatusBarComponent`, `HintBarComponent`, `LabeledButtonRowComponent`,
`EditableLabelComponent`, `StackComponent`, `PageStackComponent`, `OverlayLayer`, `Minuit`, `OnceHints`, `Skin`,
`PressStyle`, `SeriesPalette`.
A few of their methods keep the mark where they hand out a type that is still incubating.

## 8. Adopters

The counts come from a source scan of each adopter's files (removed names, and reads and writes of the 110 fields on
variables declared with a minuit type), not from a build. The compiler's own list may differ: the scan misses fields
reached through getters or untyped chains. Every adopter also needs its range raised to `[3.0,4.0)` (or
`>=3.0.0 <4.0.0` for Fabric) and a rebuild.

| Mod | Range declared today | Removed names | Field accesses (scan) | What to change |
|---|---|---|---|---|
| Bargain | `[1.1.0,2)`, built against 1.1.0 | 0 | 0 | The step from 1.1.0 is larger than this guide covers; replace the 1.1.0 jar by 3.0 and read the changes since 2.0 |
| Good Boy | `[2.2,3.0)` | 2 | 2 | `Themes.LEATHER` in `GoodBoyClient.java:25` and `testbench/NotebookBench.java:35`; `orders.selected = ...` becomes `orders.selected(...)` (`NotebookPanel.java:268`); a subclass read of `focused` becomes `focused()` (`:768`) |
| Polly | `[2.2,3.0)` | 1 | 0 | `FrameStyles.LEATHER` in `MemoryPanel.java:41` |
| Sesame | `[2.2,3.0)` | 0 | 9 | Field writes in `ReceiverPanel.java` (`visible`, `active`, `tooltip`, `capped`) |
| Voice Potions | none, no minuit code | 0 | 0 | None |
| voicecore | `[2.2,3.0)`, built 2.2.1 | 1 | 39 (17 main, 22 testbench) | `Themes.LEATHER` in `testbench/UiBench.java:56`; field accesses in `DeskPanel`, `DownloadsPanel`, `VoicePanel` and `UiBench`. The voice mods get minuit through it, so it moves first |
| idle-mc | Fabric `>=2.0.0 <3.0.0`, built 2.1.0 | 0 | 31 | Field accesses in `GeneratorScreen`, `ShopPanel`, `StorePage` and the shop pages; the `ToastSpec` constructor still compiles |
| round-earth | 1.21.1 `[2.3,3.0)` and 26.1.2 `[2.1,3.0)`, jars 2.3.0 and 2.3.0 RC | 3 | 44 (31 in 1.21.1, 13 in 26.1.2) | `FlightGauges.java`: `speedTape.marker(m, c)` becomes `mark(0, m, Mark.LINE, c)` (or `Mark.BUG`), `altTape.marker(m)` becomes `mark(0, m, Mark.LINE)`; field accesses in the console pages; subclass reads of `visible` in `DestinationsPage`, `GlobeView` and `PlanetMap` become `visible()`; check the 6 `ScrollComponent` uses for the fixed height (`fit(true)` keeps the old one) |
| vertige | `[2.2.1,3.0)`, all loaders | 0 | 0 | None |
| mycompanion | Fabric `>=2.2.0 <3.0.0`, built 2.2.1 | 0 | 38 (the same count in each `ml26-*` copy) | Field accesses |

round-earth's third removed name, `vsBar.marker(floor)` on a `CentredBarComponent` (`FlightGauges.java:83`), belongs to
the `marker()` removals on `GaugeComponent` and `CentredBarComponent`; its replacement is `mark(0, floor, Mark.LINE)`.

Sections 1 and 2 apply once the package split lands; none of the adopters uses `ClientConfigFile`, the `internal`
types or the deprecated `ThemePickerPanel` boxes.
