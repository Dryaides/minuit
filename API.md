# minuit API

Mod id `minuit`. Players install minuit as its own mod: depend on it, never bundle it (no jar-in-jar,
no `include`). Accept any 3.x: `[3.0,4.0)` in `mods.toml` or `neoforge.mods.toml`, `">=3.0.0 <4.0.0"` in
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
that package). On the game's own container screens the tab shows only when the player turns it on (theme page,
Display) or a modpack does (THEMES.md, "A modpack's settings").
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

Widget state is read and set through methods, never fields: a getter of the state's name and a setter of the same
name with one argument, which returns the widget so calls chain: `new ProgressComponent(box).fraction(0.4F).color(c)`,
`if (toggle.value()) ...`. A setter clamps as the widget does (`StepperComponent.value`, `RangeSliderComponent.low`)
and calls no callback. `BaseComponent.x`, `y`, `w` and `h` are protected fields for the draw code of subclasses;
other code uses `x()` and `x(int)`. 2.x fields and their methods: MIGRATION-3.0.md section 5.
`tooltip`, `active` and `disabled` return the widget's own type on buttons, toggles, sliders and text fields, so
`button.tooltip("x").role(PRIMARY)` compiles.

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
| Incubating | `AmountFormat`, `AttitudeComponent`, `BalanceComponent`, `BarListComponent`, `BingoBoardComponent`, `Carry`, `Cart`, `CartComponent`, `CheckoutComponent`, `Currency`, `CyclerRowComponent`, `Decor`, `Deselectable`, `DividerComponent`, `EquipmentComponent`, `ExpandableHotbarComponent`, `FullScreen`, `FullScreenPanel`, `Heading`, `HintBarComponent`, `HotbarDrag`, `HudAnchor`, `HudBar`, `HudCountdown`, `HudCounter`, `HudKeyHints`, `HudLayer`, `HudMode`, `HudPanel`, `HudPart`, `HudScoreBar`, `HudTitle`, `HudWidget`, `InputLine`, `MapComponent`, `MapMarker`, `MapSource`, `MapWaypoint`, `MenuComponent`, `Hit3D`, `Mesh3D`, `Minuit`, `ModelPreviewComponent`, `MouseGlyph`, `MultiStopToggleComponent`, `OverlayLayer`, `PagerComponent`, `PictureBytes`, `PressStyle`, `PriceTag`, `PriceTagComponent`, `ProcessComponent`, `Product`, `ProductCardComponent`, `ProductCellComponent`, `RowCard`, `RowItemStrip`, `Scene3DComponent`, `ScreenBackground`, `SeriesPalette`, `Setting`, `SettingRowComponent`, `SettingsModel`, `SettingsPanel`, `ShopFilter`, `ShopFilterBar`, `ShopToast`, `SideRailComponent`, `Skin`, `SlotPlacement`, `Span`, `SpecialSlot`, `StackComponent`, `StackHand`, `TankGaugeComponent`, `TextComponent`, `TierLadderComponent`, `Tip`, `TipInk`, `TipMemo`, `TipPart`, `PlayerEntry`, `PlayerListPart`, `client.ClientPlayers`, `VanillaHud`, `VoxelModel`, `WorldAnchor`, `WorldClick`, `WorldTag`, `WorldTags`, `ZoneGaugeComponent`, `ChecklistComponent`, `DialogueComponent`, `EditableLabelComponent`, `HudRewardReveal`, `LabeledButtonRowComponent`, `NoticeComponent`, `OnceHints`, `RewardReveal`, `RewardStripComponent`, `Quest`, `QuestBookComponent`, `HelpPage`, `MaskIcon`, `TextureIcon`, `TileIcon`, `TipCardComponent`, `RecipeComponent`, `UnitFrameComponent`, `MapViewComponent`, `OrbitFrame`; members of `AmountFormat` (`compact`), `AtlasIcon` (`mask`, `tinted`), `BadgeComponent` (`multiplier`, `pulse`, `icon`), `BaseComponent` (`background`, `cutTip`, `decor`, `disabled`, `enterFrom`, `menuWells`, `overlay`, `skin`, `tipAt`, `tooltip`, `reasonCaption`, `REASON_CAPTION_HEIGHT`), `ButtonComponent` (`busy`, `clearProgress`, `clickableWhileFilling`, `compact`, `disabled`, `done`, `failed`, `fillAngle`, `fillColor`, `filling`, `fillSpeed`, `fillStep`, `holdToConfirm`, `loading`, `Mode`, `modes`, `pressWeight`, `progress`, `relief`, `small`, `armed`, `clickToConfirm`, `disarm`, `shortcut`), `CardComponent` (`claimable`), `ChartComponent` (`curve`, `seriesPalette`), `CheckboxComponent` (`chip`, `chipWidth`), `ColorPickerComponent` (`addsToRecent`, `hexEditing`, `onSwatchDrop`, `SwatchDrop`), `ComboBoxComponent` (`disabled`, `invalid`), `BreadcrumbComponent` (`iconSize`), `BreadcrumbComponent.Crumb` (`icon`), `CommandPaletteComponent` (`iconSize`), `ContextMenuComponent` (`iconSize`), `Deselectable` (`deselect`), `DialogComponent` (`holdToConfirm`, `open`, `input`, `inputError`, `inputField`), `DonutChartComponent` (`seriesPalette`, `tooltips`, `Tooltips`), `Draw` (`alpha`, `blitTinted`, `dashedLine`, `line`, `polyline`, `faded`, `imageTinted`, `itemTip`, `maskOf`, `pixelScale`, `popAlpha`, `pushAlpha`, `shadowText`, `spriteTinted`, `tints`, `tip`, `blitTintedTiles`, `fills`), `DrawerComponent` (`footer`, `push`), `DropdownComponent` (`icon`, `iconSize`, `of`, `popupHeight`, `selected`), `FrameStyle` (`disabledButton`, `headingInk`, `headingStyle`, `maskGlyph`), `FullScreen` (`Look`, `Part`, `theme`), `FullScreenPanel` (`look`), `Glyph` (`turned`, `FLIGHT_PATH`, `FLIGHT_PATH_RETRO`), `GridComponent` (`columns`, `deselect`, `deselectOnEmpty`, `emptyText`, `minCellWidth`, `onDeselect`, `thumbnails`), `HudCountdown` (`text`), `HudKeyHints` (`status`), `HudPart` (`frameSeconds`, `frameTicks`), `HudScoreBar` (`Member`), `Icon` (`glyph16`, `hasGlyph16`, `USERS`, `withGlyphs16`, `withGlyphs9`), `FramedIcon` (`of(Icon, int)`), `IconArt` (`item`, `mask`, `texels`, `texture`, `tile`), `KeyBinding` (`restore`, `state`), `ListComponent` (`deselect`, `deselectOnEmpty`, `emptyText`, `fit`, `max`, `onDeselect`, `rowHeights`, `selected`), `Minuit.Features` (`turnOn`), `MinuitClient` (`faceOpacity`, `fullScreenBlur`, `fullScreenDim`, `hudMode`, `uiScale`, `uiScaleSteps`), `NumberFieldComponent` (`disabled`, `invalid`), `Palette` (`valueInk`), `PanelComponent` (`deselectAll`, `deselectOnEmpty`, `fullScreen`, `keyboardNav`, `tipAt`, `notice`, `noticeLine`, `noticeOnce`), `Picture` (`fill`, `hasRegion`, `region`, `slice`, `sliced`, `tint`), `PriceTag` (`draw`), `ProgressComponent` (`color`, `fillColor`, `fraction`, `restColor`, `split`), `ReorderListComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`), `RichText` (`parse`), `ScreenBackground` (`image`), `SettingsPanel` (`fullScreen`, `hint`, `look`, `slider`), `SideRailComponent` (`iconSize`), `SidebarComponent` (`iconSize`), `Span` (`icon(IconArt, int)`), `SliderComponent` (`capped`, `disabled`, `notches`, `value`), `SlotComponent` (`large`), `SlotGridComponent` (`emptyText`, `menuKey`, `onPage`, `page`, `paged`, `pager`, `pages`, `shows`, `tipLines`), `SlotLayout` (`hudHotbar`, `playerCellsHud`, `playerMenuEquipment`, `Well`), `SpecialSlot` (`large`), `SparklineComponent` (`curve`), `StatComponent` (`decimals`, `set`, `unit`, `value`), `RichTextComponent` (`naturalHeight`), `SettingRowComponent` (`DESCRIPTION_LINES`, `heightFor`, `textWidth`), `StackComponent` (`Align`, `align`, `padding`, `vertical`), `StepsComponent` (`body`, `state`, `value`), `TableComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`, `rowWidgets`, `widgetsOf`), `TabsComponent` (`accented`, `badge`, `hidden`, `icon`, `iconSize`, `isHidden`, `labelOnShown`, `selectedTint`, `tint`), `TextAreaComponent` (`invalid`), `TextComponent` (`Align`, `align`, `heading`, `preferredHeight`, `text`, `tint`, `wrap`), `TextFieldComponent` (`clearButton`, `disabled`, `iconSize`, `invalid`, `leadingIcon`, `masked`), `Theme` (`mark`, `withFace`, `withGameHotbar`, `withSkin`), `ThemePickerPanel` (`fullScreenDim`), `TierLadderComponent` (`compact`, `lead`), `Tip` (`Builder`, `Decor`, `RuleStyle`, `titleLines`), `Tip.Builder` (`component`), `TipInk` (`theme`), `ToastSpec` (`cardWidth`, `cardHeight`, `Count`, `count`, `reward`, `stacked`, `variant`, `keyHint`), `ToggleComponent` (`disabled`, `label`, `value`, `caption`, `CAPTION_HEIGHT`), `ToggleGroupComponent` (`icon`, `selectedTint`, `tint`), `TreeComponent` (`deselect`, `deselectOnEmpty`, `onDeselect`, `iconRole`, `marked`, `tag`), `TreeTableComponent` (`deselectOnEmpty`, `onDeselect`), `UiSound` (`deny`, `press`), `WheelComponent` (`seriesPalette`), `WindowComponent` (`closeIcon`, `resetIcon`, `closing`, `defaultScale`, `dragAnywhere`, `page`, `tabs`, `tabSlide`, `tabTrailing`, `banner`, `hasBanner`, `tabTrailingRow`), `Words` (`count`, `language`), `WorldAnchor` (`at`, `entity`, `Face`, `face`, `lift`, `point`), `WorldClick` (`use`), `WorldTag` (`anchor`, `backFace`, `backing`, `content`, `fade`, `hideWhileSneaking`, `hint`, `horizontalRange`, `life`, `Mode`, `mode`, `onClick`, `Painter`, `range`, `seeThrough`, `size`, `WorldTag`, `worldWidth`), `WorldTags` (`add`, `aimed`, `budget`, `clear`, `get`, `remove`, `themes`) |

`ButtonComponent.relief(float)` (incubating) sets the plate depth from 0, completely flat with no outline, to 1, the full plate; a plain button is 1, `Style.GHOST` is 0 and `RAISED` is 1.

`ButtonComponent.progress(float)` (incubating) turns the face into a progress fill, 0 to 1, for a download or an import: the fill grows inside the outline and bevel ring of every family, cut to its rounded corners, in the palette's accent (`fillColor` to change it). `fillAngle` sets the direction in degrees (0 left to right, 90 bottom to top; other angles give a stair-stepped pixel front), `fillStep` moves the front in whole steps of that many GUI pixels (10 on a 100 px face shows 40 for any value from 0.40 to 0.49), and `fillSpeed` is how many whole faces per second the drawn fill catches up with the value, so a jumpy job still grows smoothly. `busy(true)` sweeps a band for a job of unknown length; under reduced motion the value jumps and the band stands still in the middle. The mod sets the label (`"Installing… 42%"`); minuit draws it in one ink over the fill and another beside it. While filling, the button takes no hover or click (`clickableWhileFilling(true)` keeps them, for a Cancel). `clearProgress()` returns to the plain button and `done("Installed", tint)` ends on a finished label and face colour; `failed("Failed")` ends on an error label on the palette's bad colour with the deny sound, until the next `progress`, `busy` or `clearProgress`. `holdToConfirm(ms)` runs the action only after the button is held that long (mouse, or Enter and Space from the keyboard): the hold shows as the same fill, also under reduced motion, and letting go earlier cancels it. `loading(boolean)` is unchanged.

A custom component draws through `Draw`. `Draw.scissor` takes its box in the same coordinates as a fill
at that point: inside a `Draw.push` the clip moves and scales with what it clips, on every game version.
`@Incubating Draw.shadowText(text, x, y, color)` draws the game's drop shadow under the text, for HUD text over
the world. A `HudPart` reads `frameTicks()` or `frameSeconds()` (`@Incubating`), the time since its last HUD frame,
to animate a count-up or a rising "+N" without a clock of its own.
`@Incubating Draw.line(x0, y0, x1, y1, width, argb)` draws a straight line of whole pixels, both ends included;
`dashedLine(x0, y0, x1, y1, width, on, off, phase, argb)` dashes it (`phase` carries the pattern from one leg to the
next) and `polyline(xs, ys, count, closed, width, argb)` joins points, for a route, a track or a plot. They are built on
`fill`, so every port draws them.
`@Incubating Draw.hasTexture(texture)` tells whether the game or a resource pack has that texture, from a cache the resource reload clears; `ScreenBackground.image` draws no background for a missing one and logs it once.

Added in 2.2 (`@Incubating`):

- `HintBarComponent.hint("Esc", "Close", null)` (the third argument, a `Runnable`, runs on a click or the key; null for none) with a bare key (no braces) now reads as one key cap, as `"{Esc}"` does.
- `TextComponent.heading(Heading.SECTION).tint(Palette.Role.GOOD)`: a role tint now colours a heading too, for a state line.
- `StatComponent.decimals(2)` reads the value as fixed point (`value(12345)` shows `123.45`; `value(double)` and
  `set(double)` round to the places), and `unit("km/h")` draws a unit after the number at the text size.
- `AttitudeComponent`: an artificial horizon for a flight or ship HUD, `attitude(-camera.pitch(), camera.roll())` in degrees (nose up and
  right wing down positive; the game's pitch is positive nose down, hence the minus), `pitchRange(deg)` from the middle to the top edge (30), `colors(sky, ground)`.
- `BarListComponent`: rows of `label | bar | value`, thin bars (`barHeight(1..4)`) under a label column sized to the
  widest label. `row(label[, HudBar.Tone])`, `set(row, fraction)`, `warnBelow(row, f)`, `valueFormat(row, f -> text)`,
  `segments(row, n)`, bare by default (no well; shadowed white text over the world, the panel's text colours on a panel), `bare(false)` (a sunken well), `vertical(true)` (bars side by side,
  fill from the bottom, value above, label under, `barHeight` is then the width), `captions(row, min, max)` (small
  captions at the track's ends, off by default). Core only.
- `TabsComponent.hidden(index, true)` takes a tab out of the strip: the others reflow, clicks, Tab and Ctrl+Tab skip it,
  indexes never change; a hidden shown tab hands over to the nearest shown one and the select callback runs for it.
  `isHidden(index)`. The strip of `WindowComponent.tabs(...)` takes it the same way.
- `WindowComponent.dragAnywhere(true)` moves the window from a press anywhere that no control takes (empty space, a
  label); a press on a button, field, slot or any widget the keyboard reaches never starts a move. Off by default.
- `SettingRowComponent.heightFor(shape, description, textWidth, controlHeight)` and `textWidth(shape, rowWidth,
  controlWidth, resettable)` size a row whose description wraps to `DESCRIPTION_LINES` (2) lines; past them it is cut
  and shown whole in its tip. `SettingsPanel` rows use it, so long descriptions next to a slider wrap instead of being cut.
- `RichTextComponent.naturalHeight(width)`: the height its text takes wrapped at that width, to size a box before drawing.
- `DrawerComponent.message(text)` draws rich text: colour codes and links, a raw URL shown as a short link.
- `TableComponent.rowWidgets(build)` gives each row widgets (a per-row button, a badge), as `ListComponent.rowWidgets` does; they follow sort and scroll and take clicks, keys and Tab first. `widgetsOf(index)` in view order.
- `DonutChartComponent.tooltips(Tooltips.ALWAYS)`: when a slice or legend row shows its name and value as a tooltip. `WHEN_CUT`, the default and the 2.1 behaviour, shows it only where the centre or the legend cuts the name, since the legend already names every slice; `ALWAYS` shows it on every slice and row; `NEVER` turns it off. `sliceTooltips(name -> lines)` gives a slice the mod's own tooltip, for what the legend does not say; a null answer leaves that slice to the mode.
- `ChartComponent.curve(false)` joins the samples of a line or an area with straight segments, as 2.1 did. On by default, the line bends through each sample as a monotone cubic that never rises or dips past one, still one GUI pixel wide; with a sample per pixel column or more nothing changes. Hover and dots stay on the samples.
- `SparklineComponent.curve(false)`: the same switch for a sparkline's line and area, on by default.
- `SlotGridComponent.emptyText("No upgrades yet")` draws a text over the grid when no page holds an item.
- `ToastSpec.width(px)` sets the card width (160 by default, `ToastArt.MIN_W` 96 at least; `cardWidth()` reads the width drawn), for toasts stacked beside a wide panel. The game's toast slot takes that width on 1.20.1 and later; older versions keep a 160 wide slot.
- `DialogComponent.holdToConfirm(actionIndex, ms)` makes one action run only after a hold, as `ButtonComponent.holdToConfirm(ms)`, for Reset or New Game+.
- `Draw.blitTintedTiles(texture, boxes, count, texW, texH, argb)`: `count` non-overlapping `blitTinted` calls of one texture and colour (`boxes` holds x, y, w, h, u, v, regionW, regionH per tile). A hook for ports: `NineSlice` calls it, a mod never does; the default draws the tiles one by one, the 26.x port sends them to the game as one group.
- `Draw.fills(rects, count)` (x0, y0, x1, y1, argb per box) with the protected `rects(...)`: the runs of a pixel-art picture as one group. A hook for ports: `Glyph` calls it, a mod keeps calling `fill`; the default sends each box to `rect`.

### HUD reward reveal and a labelled button row (2.2, `@Incubating`)

A reward opening on the HUD: the container shakes and opens in a card, the lines fill in one by one with their amounts counting up, the card stays 3.5 s and fades. `HudRewardReveal` is a `HudPart`: it takes no input and reaches the screen wherever the HUD layer does.

```java
HudRewardReveal reveal = HudLayer.main().add(new HudRewardReveal("mymod", "reward", HudAnchor.CENTER));
// on the payload, render thread:
reveal.show(RewardReveal.of("Gold crate").container(ItemView.of("minecraft:chest"))
        .amount(ItemView.of("minecraft:gold_nugget"), "Coins", 1250, "$")
        .line(ItemView.of("minecraft:diamond", 3), "3 Diamonds"));
```

- `RewardReveal` (immutable): `of(title)`, `container(IconArt)` (null: no opening, the list shows at once), `line(icon, label)`, `amount(icon, label, long, unit)`, `amount(icon, label, double, decimals, unit)`, `with(Line)`, `merge(other)`.
- `HudRewardReveal.show(reveal)` opens it or folds it into the one on screen: a line with the same icon, label and unit adds to the line there and counts on from its shown value, other lines join the end, the stay starts again. Five crates opened at once read as one list.
- `skip()` jumps to the end state; call it from the mod's own key or click. `stay(ms)`, `maxLines(n)` (6, the rest fold into a "+N more" line), `moreText("+%d more")` (pass a translated string), `motionStyle(MotionStyle)`, `showing()`, `clear()`, `reveal()`. Times by default: `OPEN_MS` (700, the shake), `LINE_MS` (180 between lines), `STAY_MS` (3500), `FADE_MS` (300).
- The player's motion setting applies: `NONE` or reduced motion shows the end state at once and leaves without fading; `BOUNCY` lifts the container as it opens.

`LabeledButtonRowComponent`: a label on the left and buttons of one width filling the rest of the line. Widths are whole pixels, the remainder goes one pixel each to the last buttons. Under `minButtonWidth` the buttons wrap onto more lines beside the label and the row grows.

```java
LabeledButtonRowComponent row = panel.add(new LabeledButtonRowComponent(new Box("boost", 8, 40, 240, 0), "XP boost"));
row.add("x2", () -> boost(2));
row.add("x5", () -> boost(5)).role(ButtonComponent.Role.SECONDARY);
```

`add(label, action)` and `add(ButtonComponent)` return the button; `gap(px)` (2), `labelGap(px)` (6), `labelWidth(px)` (the label's own width when unset; give the rows of a page one column), `buttonHeight(px)` (`BUTTON_H`, 20), `minButtonWidth(px)` (`MIN_BUTTON_W`, 40), `buttons()`. The buttons are focus stops in reading order.

### 16 px icons and icon art (3.0, `@Incubating`)

In 3.0 every theme draws the built-in icons from their 16 x 16 drawing ("1-bit Pixel Icons" by Nikoichu, CC0). No row, tab, rail or button grows for it: the art fits into the room the layout gives (9 px before a row's text, the row less 2 where an icon stands alone) on whole screen pixels, so 8 px at GUI scale 2. `iconSize(n)` is the room a mod chooses, and a Minecraft item in a row fits that row too instead of making it 18 tall.

```java
Themes.register(Icon.withGlyphs9(Themes.defaultTheme()).as("mymod"), "My Mod");    // the 9 x 9 set of 2.x, opt-out
sidebar.iconSize(16);                                                              // rows of 18 that show the 16 px art whole
```

- `Icon.glyph16()` draws the icon at 16 x 16: the pack's white fill in the ink, without its black outline. `CARET`, `DOT` and `LIST` have no 16 x 16 drawing and return their 9 x 9 `glyph()`; `hasGlyph16()` tells which.
- `Icon.withGlyphs9(Theme)` puts back the 9 x 9 drawing in every slot the theme did not replace; `Icon.withGlyphs16(Theme)` undoes it. `Theme.mark(Icon)` is the icon fitted to 9 px, for a mod's own chrome.
- `Icon.USERS`: people, for a team or party tab. It exists at 16 x 16 only, so `USERS.glyph()` is 16 x 16.
- `Icon.COINS`: several coins, for a price list or a wallet; one coin is `Icon.COIN`. 16 x 16 only, like `USERS`.
- Next version: `Icon.PENCIL` (rename), `Icon.SAVE` (floppy), `Icon.FILM` (a recording), each with a smooth drawing in `SmoothIcons`. `RowCard.icon(Icon)` puts a built-in icon at the row's start in the theme's art. `TitleCountComponent`: a title line with an optional accent icon and a soft count after it; `onScreen(true)` picks inks that read on the dimmed full-screen backdrop (`new TitleCountComponent(box, "Replays").icon(Icon.FILM).count("4 replays")`). `EmptyStateComponent.card(true)` draws the content on a panel card sized to it, the icon on a round accent-tinted badge. `ButtonComponent.fitRow(row, gap, buttons...)` gives each button its label's width, then shares the rest evenly, so no label is cut while the row has room.
- `Glyph.FLIGHT_PATH` and `Glyph.FLIGHT_PATH_RETRO` (16 x 16, no `Icon`): the flight path marker (ring with a stub left, right and up) and its retrograde twin (an X inside the ring), for a `HudWaypoint` velocity direction and its opposite: `flight.icon("vel", Glyph.FLIGHT_PATH)`.
- Next version, stat icons for tooltips and stat rows, 16 x 16 only like `USERS`: `Icon.HEART` (health), `SWORD_BIG` (heavy melee), `SWORD_ONE_HAND` (light melee), `SHIELD` (defense, armor), `BOW` (ranged), `STAR` (mana, rating), `DROP` (water, thirst), `BOLT` (energy, speed), `ARROW_SHOT` (pierce, ammunition), `BOOTS` (movement speed). `TipStat.of("Health", "+4").icon(Icon.HEART.glyph16())`.
- `IconArt.texture("mymod:textures/gui/face.png", 32).size(16)`: a square PNG shown at 16 GUI pixels, untinted (`TextureIcon`). `.base("mymod:textures/gui/face_16.png")` names a 16 px PNG drawn instead where the screen has fewer pixels per GUI pixel than the source has texels (GUI scale 1).
- `IconArt.mask("mymod:textures/gui/face.png", 32).size(16)` (`MaskIcon`): a greyscale PNG drawn in the slot's ink as levels, white = the ink, grey = a darker step of it, so hover, disabled and accent reach it. A renderer that cannot tint draws the PNG as it is.
- `IconArt.texels()` (default 1): source pixels per GUI pixel. Where a slot fits art (`ItemArt.scale`, and `ButtonComponent` for art with `texels() > 1`) each source pixel lands on whole screen pixels, k = floor(min(room, height) * GUI scale / texels), at least 1. Art with `texels()` 1 draws as before.
- `IconArt.tile(rgb, glyph)`: the glyph in white on a rounded tile (flat fill, lighter top-left bevel, darker bottom band, dark border), 3 px bigger than the glyph on each side.
- Glyph shade marks `'1'`, `'2'`, `'3'` draw the ink a quarter, a half and three quarters of the way to black.
- `iconSize(int)` on `SidebarComponent`, `ContextMenuComponent` and `CommandPaletteComponent` caps the icon column (16 by default, the old fixed cap); rows grow to the art plus 2 up to it, and `iconSize(9)` keeps compact rows whatever the art.
- More slots take 16 px art on request; each default draws as in 2.1:
  - `TabsComponent.iconSize(n)` caps the tab icon (default 0: the face's height less 4); the tabs keep the box's height, so give them a box `n + 4` tall.
  - `TextFieldComponent.leadingIcon(IconArt)` and `iconSize(n)` (default 9): above 9 the slot takes up to the field's height less 2, an 18 px field holds a 16 px icon.
  - `SideRailComponent.iconSize(n)` (default 0, 16 px tabs): every tab becomes `n + 4` square and kit icons and a mod's art are fitted to `n`.
  - `BreadcrumbComponent.iconSize(n)` (default 0: the bar's height less 2) and `Crumb.icon(IconArt)`.
  - `DropdownComponent.icon(index, art)` puts an icon before line `index`'s name; once a line has one, entry rows grow to the tallest icon plus 2, capped by `iconSize(n)` (16). A list with no icon keeps its 12 px rows.
  - `MenuComponent.icon(IconArt)`: any art on the menu button.
  - `FramedIcon.of(Icon, iconSize)`: a frame `iconSize + 6` square, `of(Icon.SETTINGS, 16)` is `ITEM_SIZE` (22).
  - `Span.icon(art, iconSize)` (8 at most): a Tip line icon placed so each texel lands on whole screen pixels, where `Span.icon(art)` halves it (a resample at GUI scale 3).
  - The theme tab fits a theme's own palette art taller than its face by the same rule, instead of drawing it past the face.
  - `WindowComponent.closeIcon(IconArt)` and `resetIcon(IconArt)`: a mod's art on the title bar's close and reset buttons, in place of the theme's `CLOSE` and `REFRESH`, fitted to the 11 px button. `ToggleGroupComponent`, `AlertComponent`, `CardComponent`, `EmptyStateComponent`, `WheelComponent`, `RadialComponent`, `DonutChartComponent` and `TierLadderComponent` already take any `IconArt`.

### Smooth shapes and icons (3.0, `@Incubating`)

The smooth family (`FrameStyles.SMOOTH`, id `smooth`) draws in screen pixels instead of GUI pixels, after Just Replay. Its two drawing helpers are open to any mod's own parts.

```java
RoundShapes.fill(d, x, y, 80, 20, 4F, 0xFF2B2F3A);                       // a card with 4-unit corners
RoundShapes.ringFor(theme.frame(), d, x, y, 80, 20, 4, theme.palette().primary());
```

- `RoundShapes.fill(d, x, y, w, h, radius, color)`, and `fill(..., top, bottom)` shaded top to bottom: a rounded rectangle, its corner alpha from a signed distance, baked once per size and drawn as a nine-slice.
- `RoundShapes.ring(d, x, y, w, h, radius, color)` (also `top, bottom`): a hairline border inside the box, half a GUI pixel thick, at least one screen pixel.
- `RoundShapes.ringFor(frame, d, x, y, w, h, r, color)`: `ring` when the family is smooth, `Shapes.ring` otherwise, for a focus or selection ring that follows the theme.
- `RoundShapes.shadow(d, x, y, w, h, radius, blur, color)`: a soft shadow spreading `blur` units around the box. `RoundShapes.circle(d, x, y, side, color)`: a disc.
- With no image source, no tint or no known GUI scale, each call falls back to the pixel shapes of `Shapes`. Render thread only.
- `GaugeComponent.smooth(true)` (and any gauge under the smooth family): the arc, the ticks and the line marks are drawn in screen pixels with soft edges. Without it, ticks and line marks are pixel lines with the same pixel count at every angle.
- `SmoothIcons.of(Icon)`: the icon drawn with rounded strokes, rasterised per screen pixel size so it stays sharp at any GUI scale, in the glyph's box; an icon with no smooth drawing returns its glyph. `Theme.mark(Icon)` returns it under a smooth family.

### RPG kit, first parts (`@Incubating`)

These parts are built and unproven in game. Whether they ship in 2.2 or wait for 3.0 is undecided. Nothing existing changes signature, default or pixels, and the Tree and Divider options draw nothing until set.

```java
ChecklistComponent goals = add(new ChecklistComponent(at(new Box("goals", 8, 60, 200, 0)),
        List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots")));
goals.state(0, ChecklistComponent.State.DONE);
goals.progress(1, 5, 12).hint(1, words.get("mymod.hint.iron"));
```

- `ChecklistComponent`: rows with a tick, a state (`OPEN`, `DONE`, `FAILED`) and an optional counter. `progress(i, have, need)` shows "have/need" and ticks the row at the goal unless `state` set it (`need < 0` removes the counter). `hint(i, text)` is a second line under the current row, `current(i)` (`AUTO` = first open) picks it. `onClick(IntConsumer)` adds Up, Down, Home, End, Enter and Space. The box's height is ignored; `h` follows the rows (`ROW_H` 12, `HINT_H` 9). Also `setLabels`, `add`, `size`, `label`, `state(i)`, `counter`, `tooltip(i, lines...)`, `rowHeight`, `disabled(i, on, reason...)`.
- `RewardStripComponent` (`HEIGHT` 24, an `ItemSource`): one reward line with `label(text)` (null: lang `minuit.reward.label`; empty: none), `text(text, role)`, `text(icon, text, role)`, `amount(Currency, amount)`, `item(ItemView)`, `clear()`. `claimed(true)` veils the contents and ticks the label. Slots that do not fit leave "+N", whose tip names the hidden items.
- `QuestBookComponent(box, quests)`: a split pane with status tabs (Active, Done, Failed), a search over titles and categories, the quests folded by `Quest.category` with `tag` on the right and `tracked(quest)` marked; the chosen quest's page holds its title over an ornament rule, a step pager (`stepLabel(i -> text)`), the giver, the lore, the step's goals (counters, the current goal's hint), a track button when `onTrack(q -> ...)` is set, and its reward strip. `Quest(title)` carries `category`, `tag`, `giver`, `lore`, `status`, `step(name).goal(label, have, need).hint(text)` and `reward(currency, n)` / `reward(item)`; the mod changes its quests and calls `refresh()`. Words under `minuit.quest.*`.
- `DialogueComponent`: `speaker(name)`, `picture(IconArt)` or `skin(AsyncImage)` for the portrait (the names `AvatarComponent` and `UnitFrameComponent` use), `text(words)` ("\n" breaks a line, `PAGE_BREAK` "\f" ends a page where the author puts it, in Java or a JSON lang file; markers at either end or in a row make no empty page, and `keepLines` never moves text across one), `fixedPages(true)` (the author's markers are the only breaks: a written page taller than the box, a translation say, scrolls inside it by wheel, Up, Down, Home and End, with the theme's scroll bar as the mark; a click, Enter or Space scrolls down a view before turning the page, the letters coming in keep the written line in view, and the answers wait for the end), `reveal(charsPerSecond)` (0 or reduced motion: at once), `choice(label, action)`, `choice(icon, label, action)`, `clearChoices()`, `choiceCount()`, `seen(i, on)`, `disabled(i, on, reason...)`, `onContinue(Runnable)`, `keepLines(n)` (lines of a paragraph kept on each side of a page break, default 2, which moves a paragraph that would leave 1 line alone; 1 cuts plain chunks). A click, Enter or Space advances or picks the cursor's answer; Up and Down move over enabled answers; digits 1 to 9 pick. `advance()`, `choose(i)`, `page()`, `pageCount()`, `revealing()`, `choosing()`. Answer rows are `CHOICE_H` (12) high, text lines `LINE` (10).
- `UnitFrameComponent(box, name)`: a party or ally frame. `skin(AsyncImage)` or `picture(IconArt)`, `tag("12")`, `bar(i, value)` and `bar(i, value, argb)`, read with `bar(i)` and `barCount()` (0 to 1; argb 0 takes the palette: bar 0 bad, 1 accent, others good), `leader`, `selected`, `offline`, `down`, `onClick(Runnable)`. 22 px high holds the name and two bars. On the HUD: `new HudWidget<>(modId, id, anchor, frame)`.
- `TipCardComponent(box, tip)`: any `Tip` drawn in place with the floating tip's frame, for an item detail or a perk card. `PAD`, `tip(Tip)`, `tip()`; `w` and `h` follow the tip.
- `Tip.Builder.component(widget)`: any component inside a tip, at its own box's size, in the box's theme (Vanilla in the game's own box); it only shows. With `ItemTipRules.item(id, item -> tip, Mode.APPEND)` it sits under an item's tooltip lines; build the component and tip once so the tip compares equal each frame. `TipInk.theme()` gives a `TipPart` the box's theme (null in the game's box).
- `RecipeComponent(box)` (`WIDTH` 110, `HEIGHT` 54, an `ItemSource`): a crafting recipe as the crafting table lays it out, `ingredients(items...)` in reading order (null: empty cell) and `result(item)`.
- `TreeComponent`: `tag(row -> "Lv 8")` right-aligned quiet text per row (the label is cut first), `marked(row -> tracked)` a 2 px bar in the mark colour, `iconRole(row -> role)` the glyph colour by role. The built-in row draws them, a `renderer` does not.
- `DividerComponent.ornament(true)`: a 5 px diamond mid-rule, for a rule with no label.
- `PagerComponent.label(i -> "Step " + (i + 1))`: text in place of "n/m", cut with dots.
- `BadgeComponent.icon(IconArt)`: an icon fitted to the height less 3 px.
- `Rarity` (`COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY`): `SlotComponent.rarity(level)` or `rarity(level, argb)`, `SlotGridComponent.rarity(index, level)` frame a slot in the theme's colour for the level (good, link, accent, warn; common draws the plain slot) with 0 to 4 corner pips, so the level reads without colour. Drawn by `FrameStyle.rarity(d, p, x, y, w, h, pips, color)`, which a family can override; an inactive slot shows it at half strength.
- `UnitFrameComponent.lossTrail(true)` and `ProgressComponent.lossTrail(true)`: the part a bar just lost stays in a paler shade 400 ms, then drains over 500 ms; the motion setting "none" shows the new value at once. Drawn by `FrameStyle.bar(d, p, x, y, w, h, value, color, trail, trailColor)`.
- `ProgressComponent.segments(5)` (`@Incubating`): a measured bar cut into equal segments, 2 px apart (`segments(count, gap)`), filled left to right, the last reached one in part.
- Bare components (`BarListComponent` by default; `TapeComponent`, `AttitudeComponent`, `RadarComponent`, `GaugeComponent`, `CentredBarComponent` with `bare(true)`) read what they sit on
  from their host: on the HUD (`HudLayer`) white ink with a black veil shadow (80 % black), inside a panel or window the theme's
  `text` and `textSoft`, no shadow. A `PanelComponent` that draws no face, its widgets straight over the world,
  overrides `protected boolean hasFace()` to return false.
- `PanelComponent.remove(widget)` (`@Incubating`): takes a widget out of a panel; the keyboard and the keyboard cursor leave it and it hears `panelClosed()`.
- `StatusBarComponent(box)` (`@Incubating`): one thin row, `left(items...)`, `right(items...)` and `center(text or supplier)`; an item is `icon(...)`, `text(...)` or `meter(supplier)` (a small battery-like bar from 0 to 1). No interaction. New icons `Icon.SIGNAL`, `BATTERY`, `TERMINAL`, `PIN`, `EYE`, `TARGET` (the last three at 16 x 16 only).
- `SliderComponent.decimal(box, min, max, step, value, onChange, format)` (`@Incubating`): a slider over decimal steps, values rounded to the step's decimals; `SettingsPanel.slider(Setting<Double>, title, description, min, max, step, format)` is its row.
- `SettingsFile.of("mymod", model)` (`@Incubating`): `load()` and `save()` keep a `SettingsModel` in `config/mymod.json` (booleans, numbers, strings, enums by name; unknown keys kept; a broken file falls back to the defaults). Key bindings are not stored.
- `ButtonComponent.cooldown(fraction)` (`@Incubating`): covers that part of the face in the track colour; it draws only, the mod decides whether a click counts.
- `PageStackComponent(Box)`: named pages shown one at a time, with a history. `add(String page, W widget)`, `page(String page, BaseComponent... widgets)`, `pages()`, `widgets(String page)`, `current()`, `homePage()`, `show(String page)`, `back()`, `forward()`, `home()`, `canBack()`, `canForward()`, `onChange(Consumer<String>)`. Only the shown page draws, takes input, lists stops and gives tips; a switch closes the popups the page left open; `panelClosed` and `tick` reach every page.
- `TextComponent.plate(Palette.Role)`, `TextComponent.plate(int argb)`, `TextComponent.PLATE_PAD`: a label on a filled plate, centred, ink white or near-black by the fill (same test as buttons), no hover.
- `TextFieldComponent.completion(Function<String, String>)`, `TextFieldComponent.completions(Supplier<? extends Collection<String>>)`, `TextFieldComponent.completionRest()`: inline grey completion after the caret; Tab, or Right at the end, takes it. Off by default.
- `SliderComponent.labelAbove(boolean)`, `SliderComponent.ABOVE`: the label on a line above a full-width track. Off by default.
- `DialogueComponent.tail(SurfaceSide.TOP or BOTTOM, screenX)`: a tail toward a speaker above or below, taking `TAIL` (4) rows of the box, drawn by `FrameStyle.tail`; `speakerSide(SurfaceSide.RIGHT)` puts the name and the picture on the right.
- `TabsComponent.keyCaps("1", "2", "Q")`: a key cap on each tab's bottom right corner; `cycleKey("F")` shows the next enabled tab. The host panel passes typed characters to `tabs.pressKey(codepoint)` from its `charTyped` after its widgets, so a typing text field keeps the letter (`if (!super.charTyped(cp)) tabs.pressKey(cp);`); letters match either case, disabled and hidden tabs are skipped.
- `PartyListComponent(box)`: unit frames of one size in a column or `columns(n)` grid under `header(text)` and `tag("3/4")`, `frameHeight(px)` (22), `gap(px)`; `add(frame)` returns the frame, the list sets its box and its selected ring. `select(i)`, `selected()`, `onSelect(i -> ...)` on a click, the arrows, Home, End, Enter and Space. `h` follows the rows.

A reward card needs no new API: `CardComponent` already holds the three states (`footerButton`, `claimable`, `footerButtonActive`, `active(false)`). Key hints: `HintBarComponent.hint(keys, verb, run)`.

### Panel and widget additions from an adopter audit (2.2, `@Incubating`)

- `WindowComponent.banner(AlertComponent.Variant.INFO, "You are in room Alpha", openButton, leaveButton)`: a strip under the tab row (under the title bar without tabs) above every page, kept across tab changes: a mark in the variant's colour, the text cut with "..." (whole in its tip) and up to two buttons (more throws `IllegalArgumentException`), 18 px high. Pages move down while it shows; `banner(null, null)` removes it; `hasBanner()`.
- `WindowComponent.tabTrailingRow(helpButton, starButton)`: several widgets at the right end of the tab row, 2 px apart, each with its own size, click and tip; a hidden one takes no room. `tabTrailing(widget)` still works.
- `disabled(true, "Needs 2 players")` already shows the reason as the tip. `.reasonCaption(true)` also draws its first line under the widget in the faint colour; leave `BaseComponent.REASON_CAPTION_HEIGHT` (11) px under the box.
- `new ButtonComponent(box, "Delete", this::delete).clickToConfirm("Sure?", 3000)`: the first click arms the button (it reads "Sure?" in the destructive colours), a second click or Enter within 3 s runs the action, past it the button goes back. `armed()`, `disarm()`. `holdToConfirm(ms)` wins when both are set.
- `new DialogComponent(bounds()).title("Room password").input("Password", pw -> check(pw) ? null : "Wrong password")`: a field under the message that takes the keyboard on open; Enter presses the default action; the function returns null to accept (the dialog closes and the action runs) or an error shown under the field while the dialog stays. `inputField().masked(true)`, `inputError(text)`.
- `new EditableLabelComponent(box, room.name(), name -> name.isBlank() ? "A room needs a name" : rename(name))`: text with a faint underline under the mouse; a click, Tab or Enter turns it into a field; Enter commits through the function (null accepts, a message shows under the box: leave `EditableLabelComponent.ERROR_LINE` (11) px); Escape or a click elsewhere puts the old text back. `value()`, `value(text)`, `editing()`.
- `words.count("mymod.rooms", n)`: the CLDR plural form of the game's language (`words.language()`, read from `language.code`): `key.none` for 0 when it exists, else `key.zero|one|two|few|many|other`, else `key`. With no arguments the count is the one argument (`"mymod.rooms.other": "%s rooms"`).
- `ToastSpec.of("Invitation", "Steve invites you").keyHint("{J} Accept  {K} Decline")`: a line of key caps along the bottom of the card, read as `InputLine` reads it; call it last. The mod handles the keys: toasts take no click in game. The card grows to hold its rows: `cardHeight()` is 3 px above and below the title and body lines (9 px each, three at most) or the count, a 3 px gap and the 13 px cap row, never under 32; a toast with no hint stays 32. On 1.20.1 and later the game's stack gives it as many 32 px slots as that height takes; older versions keep one slot.
- `OnceHints.showOnce("mymod:paint_intro")` is true the first time only and marks the key, kept for every world in `config/minuit-client.json` (`hintsSeen`); `unseen(key)`, `markSeen(key)`. The client host sets the file store with `OnceHints.store(store)`; a bench or a test passes `OnceHints.memory()`. On a panel, `noticeOnce("mymod:paint_intro", AlertComponent.Variant.INFO, words.get("mymod.paint_intro"))` returns true when it showed.
- `notice(AlertComponent.Variant.SUCCESS, "Map saved")` on any `PanelComponent`: one line along the panel's bottom (8 px from the sides, 6 from the edge), or in the first `NoticeComponent` the panel added; 4 s, 7 s for an error, fading over 300 ms (`NoticeComponent.DEFAULT_MS`, `ERROR_MS`, `FADE_MS`), a click dismisses it; `noticeLine()` returns that line. `NoticeComponent` alone: `show(variant, text[, ms])`, `clear()`, `text()`, `variant()`.
- `new ToggleComponent(box, "Allow spectators", true, onChange).caption("Players outside the round can watch")`: a faint second line under the label; give the box `ToggleComponent.CAPTION_HEIGHT` (21).
- `new ButtonComponent(box, "Open", this::openStudio).shortcut("F6")`: a key cap at the right end of the face naming the key that also presses the button; the label and icon centre in what is left, the cap takes the label's ink (greyed when disabled). Only drawn: the mod handles the key. `shortcut(null)` removes it, `shortcut()` reads it.
- `HudCountdown.text("Waiting for players")`: a steady text-only mode, no time and no blink, shown even with a negative `remaining`, until `text(null)`.

### A map view of any size (2.2, `@Incubating`)

`MapViewComponent` shows a map of any size in a box: a `Picture` (a texture of any aspect, a loaded image, any `IconArt`) or a `MapSource` map as the base layer. The player zooms with the wheel around the pointer, pans by dragging, and clicks a point; the mod draws tracks, markers and readouts over it each frame in map coordinates. `MapComponent` stays the held-map look for 128 x 128 vanilla maps.

```java
MapViewComponent map = add(new MapViewComponent(new Box("map", 8, 24, 240, 120),
        Picture.texture("mymod:textures/gui/planet.png", 1024, 512))
        .wrap(true)
        .onClick((x, y) -> setTarget(x, y))
        .layer(o -> {
            o.track(trackX, trackY, trackCount).fade(0.15F);
            o.marker("ship", ship.x, ship.y).shape(MapViewComponent.Shape.ARROW).heading(ship.heading).label("Ship");
            o.pin("target", target.x, target.y);
            o.readout(MapViewComponent.Corner.BOTTOM_LEFT, "ALT 4.2 km");
        }));
map.follow("ship");
```

- Map coordinates are the base layer's pixels, 0 to `mapWidth()` across and 0 to `mapHeight()` down (128 by 128 for `new MapViewComponent(box, source, mapId)`).
- `wrap(true)`: the map repeats left and right. A point, a track or a marker past an edge shows on every copy in view, a track step across the edge goes the short way, and the click reports x brought into 0 to `mapWidth()`. `MapViewComponent.wrapX(x, width)` does the same fold.
- Zoom over the fit, `zoomLimits(min, max)` (1 to 8). `zoomTo(zoom, x, y)` eases, `jumpTo` does it at once, `resetView()` goes back to the whole map; `zoom()`, `centerX()`, `centerY()` read where it is going. Without wrap the view stays inside the map. The zoom and pan ease unless the player's motion setting is off or reduced. A zoom above 1 shows "2.0x" top right unless a readout sits there.
- `toScreenX(x)`, `toScreenY(y)`, `toMapX(sx)`, `toMapY(sy)` convert both ways, as drawn this frame.
- `onClick((x, y) -> ...)` for a click that is not a drag, and Enter with the focus (the middle of the view); `onHover((x, y) -> ...)` whenever the map point under the pointer changes, NaN, NaN once when it leaves; `onMarkerClick(id -> ...)` for a click within 5 px of a marker, in place of `onClick`; `markerAt(mx, my)`.
- `layer(o -> ...)` runs every frame, in the order added (`clearLayers()`):
  - `o.track(xs, ys, count)`: a polyline; `color(argb)` (0: the theme's series colour for its place), `fade(start)` (the opacity at the first point, rising to full at the last), `width(px)`, `closed(true)`.
  - `o.marker(id, x, y)`, `o.pin(id, x, y)`, `o.cross(id, x, y)`: `shape(DOT | ARROW | PIN | CROSS | RING)`, `icon(IconArt)` in place of the shape, `heading(degrees)` clockwise from up (an arrow turns, an icon gets a tick), `label(text)` on a plate beside it, `tooltip(lines...)` on hover, `color(argb)` (0: the accent, the bad colour for a pin, the warn colour for a cross), `selected(true)` (an accent ring and an accent label).
  - `o.readout(corner, text)`: a line on a dark plate in a corner; several lines stack inward.
- `follow(id)` keeps that marker in the middle each frame; a drag or a keyboard pan stops it, `following()` tells.
- With the focus: arrows pan by a tenth of the box, + and - zoom, 0 or Home show the whole map, Enter or Space click the middle. `disabled(true, reason...)` veils the map and takes no input; `tooltip(...)` shows where no marker tip does; `framed(false)`, `outsideColor(argb)` (the colour around the map; 0, the default, takes the surface).

### Settings kit (2.2)

What the settings ideas need, mostly there already:

- Change tracking: `SettingsModel` (`begin()`, `changesSinceBegin()`, `undoChanges()`, `changedFromDefault()`, `reset(setting)`, `resetAll()`); `SettingsPanel` draws the "Undo changes (n)" button under the rows (in the bottom bar when it has one), the "Modified only" filter under the rail's search and the reset glyph on each changed row.
- Search across every tab, jumping to the row: `SettingsPanel` (search field over the rail, `search(false)` hides it, `keywords(...)` on a row, Enter jumps to the first result).
- Long text on a row, hover only: `SettingsPanel.details(text)` on the last row (`SettingRowComponent.details`), shown whole in the tooltip of the text column and matched by the search below the description.
- Sections in one list (`@Incubating`): `section(id, title)` starts a group that `scrollTo(id)` reaches; `railSections(true)` makes the rail list the sections, shows every row in one list, scrolls it to the section clicked and lights the section at the top of the list (`shownSection()`). Tabs stay the default.
- A read-only row (`@Incubating`): `status(title, description, () -> text)`, the value read on every frame.
- A mark on one option (`@Incubating`): `marked(() -> index)` on the last choice or dropdown row (`ToggleGroupComponent.marked`, `DropdownComponent.marked`), a 1 px accent line under the label, for the value an automatic choice resolves to; -1 for none. `marked(index, ToggleGroupComponent.MarkStyle.FILL)` tints the marked cell instead.
- The rail is 86 px and grows, up to 128 px, when a tab, section or heading name would be cut.
- A row's details tooltip sits under the row, right of the pointer, as the game places an item's tooltip; above the row when there is no room under it. Any widget does the same by overriding `BaseComponent.tooltipAvoids(mx, my)` (`@Incubating`); a widget that hosts a panel passes on `PanelComponent.tooltipAvoids`. Containers pass the box on in their own coordinates; a custom container does it with `Box.drawnAt(x, y, scale)` (`@Incubating`). A widget may also name free room beside it with `tooltipRoom(mx, my)`: the tip goes there when it can sit neither under nor above (a settings row in a multi-column layout offers the empty cells of its line).
- A control above the rows (`@Incubating`): `aboveRows(height, box -> widget)`, shown on every tab and over the search results; the rows scroll under it. `aboveRowsChoice(setting, title, label)` and `aboveRowsToggle(setting, title)` put a kit row there.
- Live row texts (`@Incubating`): `titleFrom(supplier)` and `descriptionFrom(supplier)` on the last row, read on every frame; `detailsFrom(supplier)` for the hover details; `enabledWhen` is checked on every tick.
- `picture(image, letter)` (`@Incubating`) puts a 16 px square before the last row's title: the `AsyncImage` once ready, else a tile with `letter`.
- Wide windows (`@Incubating`): `columns(most, rowMax)` before the rows, edge-to-edge full screen only; the defaults stay 2 columns of at most 340 px.
- `asDropdown()` and `asSegments()` (`@Incubating`) on the last choice row force its form. A segment label cut with "..." shows whole in its tooltip.
- Per-row calls reach the row just declared, and `aboveRowsChoice` or `aboveRowsToggle` declares one (`@Incubating`): `details`, `detailsFrom`, `descriptionFrom`, `titleFrom`, `marked`, `asSegments`, `asDropdown` and `keywords` act on the slot's row and rebuild it. `aboveRowsChoice` measures its segments against the full line, not one column, and the slot grows when its row does (a description, `stacked()`). `enabledWhen` greys that row and blocks its input, read on every tick like a list row. `spanColumns` does not apply to it.
- Row shape (`@Incubating`), on the last row: `oneLine()` keeps the control beside the title whatever its width, the text keeping at least 80 px and wider segments cut (the tooltip shows the whole label); `stacked()` puts the control under the title; `spanColumns()` gives a list row a line of its own across every column, with its title, search match, live texts, details, reset glyph and changed mark kept. An enum choice not fixed by `asSegments()` or `asDropdown()` is measured again against that full line. With one column it changes nothing.
- A row whose `descriptionFrom` text changes its line count is measured again. A description wraps to at most two lines.
- `choiceStops(Setting<?> s)` (`@Incubating`) returns the cells of the segments that edit `s`, as `ToggleGroupComponent.stops()` gives them: the slot row first, then the rows shown now. It is empty for a dropdown, a greyed row or a row not built. A scripted test uses it to click a cell.

```java
p.aboveRowsChoice(preset, "Preset", v -> v.name().charAt(0) + v.name().substring(1).toLowerCase())
        .asSegments().oneLine().details("Sets every quality piece below at once");
p.tab("world", Icon.CHIP, "World")
        .choice(stars, "Stars", null, "Auto", "0", "1", "2", "3", "4", "5").oneLine()
        .choice(relief, "Far relief", "Shape of far terrain", "Auto", "Off", "1", "2", "3", "4", "5")
        .spanColumns().descriptionFrom(() -> "Relief level " + relief.get() + ", read live");
```

- Stepped slider with labelled notches: `SliderComponent.notches(i -> label)`, in a page `steps(setting, title, desc, min, max, step, i -> label)`.
- Launcher rows under section headers: `group("Workspaces")` then `action(title, desc, "Open", run)`.
- Optional colour: `color(setting, title, desc, swatches)` then `autoColor("Auto", desc)`.
- Cycler row, master switch, icon rail: `cycler(...)`, `master(setting, label)`, `tab(id, icon, title)` with `railHeading(text)`.
- Help and support tab (`@Incubating`): `new HelpPage(name, version).link(HelpPage.Link.DISCORD, url)` (also `DONATE`, `WIKI`, `BUG_REPORT`; a missing link shows no row), `.changed(map)` for the settings that differ from their defaults, then `.addTo(page, words)`. "Copy debug info" puts the mod, Minecraft, loader and minuit versions and those settings on the clipboard; `debugInfo()` returns the same text. minuit's own page carries one.

### 3D scenes: textures, camera, picking, light, lines (2.2, `@Incubating`)

A textured globe lit by a sun, with an orbit, a marker and a click that answers a latitude and longitude:

```java
Mesh3D earth = new Mesh3D()
        .texture(mapPixels, 512, 256)            // ARGB, row by row; kept, call textureChanged() after editing it
        .texturedSphere(0, 0, 0, 1)              // equirectangular: left edge -180, top the north pole (+y), lon 0 faces +z
        .circle(0, 0, 0, 1.6F, 0.2F, 1, 0, 96, Mesh3D.series(0))   // an orbit, square to the normal (0.2, 1, 0)
        .marker(0, 0, 0, 1, 48.8F, 2.3F, 3, Mesh3D.tone(Mesh3D.Tone.ACCENT));
add(new Scene3DComponent(at(new Box("globe", 10, 10, 200, 160)))
        .mesh(earth)
        .sun(sunX, sunY, sunZ, 0.12F)            // Lambert from the sun, night side at 12% of full light
        .distance(4)
        .texturePicture(true)                    // one baked texture at screen-pixel size, rectangles as the fallback
        .onClick(hit -> goTo(hit.latitude(), hit.longitude())));
```

Mesh3D, new:
- `texture(int[] argb, int w, int h)`, `textureChanged()`, `hasTexture()`: one picture per mesh; a pixel with alpha under 128 is a hole.
- `texturedTriangle(...)`, `texturedQuad(...)`: corners with `u, v` (0 to 1, v down).
- `texturedSphere(cx, cy, cz, r)` (36 x 18) and `texturedSphere(cx, cy, cz, r, slices, stacks)`; `sphere(cx, cy, cz, r, color)` and `sphere(..., slices, stacks, color)` in one colour.
- `polyline(float[] xyz, boolean closed, color)`, `circle(cx, cy, cz, r, nx, ny, nz, segments, color)`, `graticule(cx, cy, cz, r, stepDegrees, color)`.
- `marker(x, y, z, size, color)` and `marker(cx, cy, cz, r, latitude, longitude, size, color)`: a square dot `size` cells wide at any distance, hidden by faces in front. `markerCount()`.
- `Mesh3D.series(order)`: the theme's chart series colour (as charts use), beside `Mesh3D.tone(Tone)`; a raw `0xRRGGBB` still overrides.

Scene3DComponent, new:
- Camera: `orbit(yaw, pitch)` turns now (`view` still sets the reset view), `distance()` and `distance(d)`, `zoomLimits(min, max)`, `minDistance()`, `maxDistance()`, `target(x, y, z)`, `fov(degrees)`, `homeHere()` makes the current view the reset view. A fit (adding a mesh) sets target, distance and limits again, so set the camera after the meshes. Drag turns and the wheel zooms as before.
- Light: `sun(x, y, z, night)`, `softLight()` (the default half-Lambert), `addLight(x, y, z, strength)` up to four more, `clearLights()`. `light(x, y, z)` still sets the direction.
- Picking: `pick(mx, my)` returns the nearest face under a screen point as a `Hit3D`, or null; `onClick(Consumer<Hit3D>)` fires when a press is let go within 3 GUI units of where it started (a drag then turns only past those 3 units). Lines, markers and the floor are not picked.
- Picture: `texturePicture(true)` draws the scene into a pixel buffer at screen-pixel size (the GUI scale's pixels, up to 1024 a side), bakes it through the renderer's image source (the same path the frame raster cache and world tags use) and draws it with one blit, so there is no rectangle budget and a small globe keeps its map. It is made again only when the camera, a light, a mesh, the theme or the size changed. Without an image source it draws as rectangles. Off by default.
- Picking meets a sphere from `sphere` or `texturedSphere` on its true surface, not its facets, so latitude and longitude carry no facet error, even when the mesh was moved, turned or scaled.

Hit3D: `mesh()`, `meshIndex()`, `polygon()`, `x() y() z()`, `distance()`, `textured()`, `u() v()`, and on a textured sphere `latitude()`, `longitude()` in degrees.

Cost: without `texturePicture`, the picture is sent as rectangles. A textured face has as many colours as its texture, so a globe takes more rectangles than flat faces, and over the budget of about 1000 the picture goes coarser on its own. Textured faces take 16 shade steps so that neighbours share colours. Maps with few colours (flat seas and lands) stay finest.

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

### Hover effects (2.2, `@Incubating`)

`BaseComponent.effect(On, Effect...)` makes any widget lift or wash when a state holds, with no draw code. `On` is
`HOVER`, `PRESS`, `FOCUS`, `SELECTED` or `DISABLED`. An effect eases in while its state holds and back out from
wherever it is. The layout box never moves: the face is drawn off it.

```java
add(new ButtonComponent(new Box("b", 8, 10, 100, 20), "Held", () -> { }))
        .effect(On.HOVER, Effects.lift(1)).effect(On.PRESS, Effects.tint(0.8F).ms(0));
```

- `Effects.lift(int px)`: the face rises `px` whole pixels over the family's drop shadow. On `HOVER` it drops back while a press is held.
- `Effects.tint(float strength)`: a wash of the text colour in the family's plate shape, 1 px inside the box (1 is a hovered row's wash). It comes in over its time on each start and goes at once. Of two tints shown together, the stronger draws.
- `Effect.ms(int)` and `Effect.easing(Glide.Easing)` return a copy with another time (0 shows the end state at once) or curve. The defaults are 90 ms and `OUT_CUBIC`.
- `effect(On, Effect...)` replaces what ran on that state; no effect, or null, removes them. `Effect.bleed()` is how far one draws outside the box (a lift: its px at the top and at the bottom); `BaseComponent.bleed()` is the sum for the widget.
- `ButtonComponent` reports `PRESS` while a press is held under the pointer and `SELECTED` while `selected`. `SlotComponent` reports `SELECTED` while `marked`; a slot keeps no held press, so `PRESS` never holds on it. `CardComponent` has its own defaults (a lift of 2 on `HOVER`, with `onClick` a tint of 0.5 on `HOVER` and 0.8 at once on `PRESS`); they stop being set once a mod calls `card.effect(...)`, and `lift(false)` still removes the lift.
- A widget of your own opts in with `effect(...)`. It can also override `effectPressed()` and `effectSelected()` (protected, false by default) to feed `PRESS` and `SELECTED`.
- A widget that answers input for children drawn inside it shifts the pointer by `faceDx()` and `faceDy()` (protected, final: how far the face is drawn off the box now). A widget that wants the tint under its content returns true from `drawsTintItself()` and calls `drawTint(d, theme, x, y, w, h)`; otherwise the tint draws over it.
- A frame family may turn an effect into its own with `FrameStyle.effectFor(Effect)`; the default returns the effect asked, null draws nothing. The default focus ring follows a lifted face.

Appear and disappear (`@Incubating`):

```java
TextComponent note = add(new TextComponent(new Box("note", 8, 8, 64, 16), "Hello"));
note.effect(On.APPEAR, Effects.fade(), Effects.slide(Slide.DOWN, 6)).effect(On.DISAPPEAR, Effects.fade());
note.disappear();
note.appear();
```

- `On.APPEAR` runs once when the widget is added to a panel, made visible by `visible(true)`, given an `APPEAR` effect, or asked by `appear()`. It takes no pointer and no keyboard stop until it ends.
- `On.DISAPPEAR` runs once on `visible(false)`, `disappear()` or `PanelComponent.remove(widget)`. The widget stays drawn, takes no input, and a removed one leaves the panel, hearing `panelClosed`, when the effect ends. Writing the `visible` field skips it.
- `Effects.fade()` draws the whole widget through `Draw.pushAlpha`: 0 to 1 on `APPEAR`, 1 to 0 on `DISAPPEAR`. Items and entities inside stay opaque.
- `Effects.slide(Slide from, int px)` starts `px` whole pixels toward `from` and glides to the place; on `DISAPPEAR` it goes back there. Its bleed is `px` on that side. A `fade()` and a `slide(...)` in one call share one clock: the longer time and the first one's curve.
- `BaseComponent.appear()` shows the widget and runs its `APPEAR` effects; `disappear()` is `visible(false)`. Each turns a running effect back from where it is.

Cells of a grid or a list (`@Incubating`):

```java
grid.cellEffect(On.HOVER, Effects.lift(1));
list.cellEffect(On.HOVER, Effects.tint(0.5F));
```

- `GridComponent.cellEffect(On, Effect...)`: each cell runs the effects on `HOVER` (under the pointer), `SELECTED` (the selected item) and `FOCUS` (the keyboard cursor). Lifted cells draw after the others, over their neighbours; no cell box moves. None, or null, removes them.
- `ListComponent.cellEffect(On, Effect...)`: the same per row, for `HOVER` and `SELECTED` only.

More effects (`@Incubating`):

```java
tile.effect(On.HOVER, Effects.outline(2).color(Palette.Role.ACCENT)).effect(On.FOCUS, Effects.glow(3));
card.effect(On.HOVER, Effects.grow(2));
field.fire(Effects.shake(2));
```

- `Effects.outline(int px)`: a line `px` whole pixels wide around the box, in the primary colour, fading in and out. Bleed: `px` on each side.
- `Effects.glow(int px)`: a light `px` pixels deep around the box, strongest at the box and fainter outward. Fired, it shows at full and fades out.
- `Effects.grow(int px)`: the frame drawn `px` pixels larger on each side while the words and pictures keep their size. `CardComponent` only; under `MotionStyle.BOUNCY` it swings 1 px past and back.
- `Effect.color(Palette.Role role)`: a copy of an outline, glow or pulse in that palette colour instead of the primary one.
- `BaseComponent.fire(Effect...)`: runs the effects once now, with no state. `Effects.shake(int px)` shakes the widget sideways over 240 ms (a 1 px bad-colour outline under `MotionStyle.NONE`); `Effects.pulse(int px)` sends a ring out to `px` pixels over 450 ms (nothing under `NONE`).
- Under `MotionStyle.BOUNCY` a `lift` swings 1 px past its end and back, like `grow`.
- `Draw.clipChildren(x0, y0, x1, y1)` and `endClipChildren()`: a scissor round the children a container draws next. A child whose box lies inside it on a side may draw its effects' bleed (a lift, an outline, a glow) past that side. `ScrollComponent`, `AccordionComponent`, `DrawerComponent`, `DialogComponent` and `WindowComponent` clip their children this way, so a hovered child there is no longer cut; a container of your own calls it in place of `scissor` and `endScissor`.

Limits. The hit box stays the resting box, except on `CardComponent`, which grows its own. Bleed is honoured by `ScrollComponent`, `AccordionComponent` content, `DrawerComponent`, `DialogComponent` while it slides and `WindowComponent` while its page glides; not by `ListComponent` rows or Kanban and Carousel renderers. `ScrollComponent` lets a child whose box lies inside its top or bottom edge draw its bleed past that edge, and its content height never counts the bleed. A grid in a `ScrollComponent` shows the lift of a top-row cell past the edge; a `ListComponent` clips with its own scissor, so a lift on its top row is cut. Under `MotionStyle.NONE`, set by reduced motion or the player, every effect shows its end state at once: an appear is already in place and a removed widget leaves at once. `BOUNCY` eases like `SUBTLE` here.

### Text style (2.2, `@Incubating`)

`TextStyle` is an immutable value that says how a block of text is laid out: alignment, spacing, indents, the last-line rule and a line limit. Every length is in whole GUI pixels and a negative value counts as 0. Start from `TextStyle.DEFAULT` (left, no spacing, no indent, `minLastWords` 2, no line limit) and call a `with` method.

```java
TextStyle justify = TextStyle.DEFAULT.withAlign(TextStyle.Align.JUSTIFY);
add(new RichTextComponent(new Box("t", 8, 8, 160, 48), text).style(justify));
add(new RichTextComponent(new Box("u", 8, 64, 160, 48), text).style(TextStyle.DEFAULT.withMinLastWords(1)));
```

- `withAlign(Align)`: `LEFT`, `CENTER`, `RIGHT` or `JUSTIFY`. Justify leaves a paragraph's last line left, and a line it would stretch by more than a space per gap.
- `withLineSpacing(px)` adds px between lines; `withParagraphSpacing(px)` adds px after a paragraph (a `\n` starts one).
- `withFirstIndent(px)` indents a paragraph's first line; `withHangingIndent(px)` indents the others.
- `withMinLastWords(n)`: a paragraph's last line keeps at least `n` words. Words move down from the line above until it has them, as long as that line keeps as many and the last line still fits. The rule is on by default (2); `withMinLastWords(1)` or 0 turns it off.
- `withMaxLines(n)`: at most `n` lines; when text is left out the last shown line ends in "...". 0 is no limit.
- Getters `align()`, `lineSpacing()`, `paragraphSpacing()`, `firstIndent()`, `hangingIndent()`, `minLastWords()`, `maxLines()`.
- Where it applies: `RichTextComponent.style(TextStyle)` and `style()`; `TextComponent.textStyle(TextStyle)` and `textStyle()` in wrap mode, where `align(Align)` sets the style's alignment; `CardComponent.textStyle(TextStyle)`; `Tip.Builder.textStyle(TextStyle)` for the text lines added after it (the `Tip.Text` record gains a third component, `TextStyle style`; the two-argument constructor stays). On `RichTextComponent`, `lines(n)` means `withMaxLines(n)` and `centered()` means `withAlign(CENTER)`.
- `RichText.wrap` and every component above lay through `TextLayout` with the last-line rule on, so a wrapped paragraph may now end on two words where it ended on one. `Draw.wrapAll` applies the rule too. A `SettingsPanel` row description wraps to at most two lines, cut with "..." and shown whole in a tooltip.

Next version (`@Incubating`):

```java
alert.textStyle(TextStyle.DEFAULT.withAlign(TextStyle.Align.JUSTIFY));
List<String> rows = d.wrap(text, 120);   // a word wider than 120 px ends in "..."
```

- `Draw.wrapAll(text, width)` now lays through `TextLayout` with `TextStyle.DEFAULT`: a `\n` starts a paragraph, a word wider than the line is broken across lines, and the last-line rule applies. Every widget that wraps with it or with `Draw.wrap` takes the rule: accordions, bubbles, carousels, dialogs, dialogue pages, drawers, empty states, form fields, hover cards, HUD bubbles, lightboxes, popovers, the empty text of lists and tables, settings rows, split panes, text areas, text components in wrap mode, timelines and toasts.
- `Draw.wrap(text, width)` lays the same way with `withBreakLongWords(false)`: a word wider than the line is cut with "...".
- `TextStyle.withBreakLongWords(boolean)` (default true) and `breakLongWords()`: false cuts a word wider than the line with "..." instead of breaking it.
- `AlertComponent.textStyle(TextStyle)` and `DialogComponent.textStyle(TextStyle)`: how the message is laid out; it is measured and drawn from one layout. Null is `TextStyle.DEFAULT`.
- A `DialogueComponent` page that would hold a single word takes one word from the page before.
- A custom component lays once and keeps the result: `TextLayout.lay(measure, richText, width, pitch, style)`, or `lay(measure, plain, runStyle, width, pitch, style)` for a string. `lines()` gives `TextLayout.Line(runs, y, width, paragraphEnd)` with `left()`, `right()` and `plain()`; each run is a `TextLayout.Placed(run, x)`. `height()` is the last line's top plus 8, `widest()` the longest line, `cut()` whether text was left out. `Draw.laid(layout, x, y, defaultColor, linkColor)` draws it; a sixth argument, `under`, is the opaque colour the text sits on (0 for unknown), as `Draw.rich` takes it.

### Floating particles (2.2, `@Incubating` where marked)

`FloatingParticlesComponent(box, sprite)` lets small sprites rise from the bottom of its box and fade, such as hearts over a panel when a pet is pleased. It never takes the mouse. Nothing shows until `burst()` or the ambient `every(ms)`. A burst lets `count` sprites go (6 by default), each living `lifeMs` (1200) and climbing `rise` px (the box's height). Under reduced motion or `MotionStyle.NONE` a burst and the ambient emission show nothing, so tell the event some other way too.

```java
FloatingParticlesComponent hearts = add(new FloatingParticlesComponent(new Box("hearts", 20, 10, 120, 80),
        AtlasIcon.whole("minecraft:textures/particle/heart.png", 8)).count(6).lifeMs(1400));
hearts.burst();

add(FloatingParticlesComponent.over(slot).every(350));
```

- `every(long ms)` and `every(long ms, long jitterMs)`: while drawn, one sprite per `ms`, each up to `jitterMs` early (a quarter of `ms` by default, half at most). 0 is off, the default. A hidden component emits nothing and does not catch up when it shows again.
- `spawn(Spawn)`: `BOTTOM` (default), `ANYWHERE` or `POINT`; `at(int x, int y)` sets `POINT` and the point, in screen coordinates.
- `flight(Flight)`: `RISE` (default) climbs with a sway and fades; `TWINKLE` stays, grows through its frames, holds and shrinks, and a single frame fades in and out.
- `frames(IconArt...)`: frames played over a sprite's life, each centred on whole pixels. `sparkle()` returns the kit's 1-bit sparkle as four frames (5x5, 5x5, 7x7, 7x7), tinted like a glyph.
- `over(BaseComponent target)`: a sparkle with `ANYWHERE`, `TWINKLE` and `lifeMs` 700 over a copy of the target's box, in the theme's accent unless `color(argb)` says otherwise.
- `steadyWhenStill(boolean)`: under reduced motion or `NONE`, an ambient component draws one still sprite, centred, so a glint that marks a state (a rare item, a ready reward) stays visible.
- `color(argb)` tints a kit glyph (0 takes the accent; a texture keeps its colours), `seed(long)` fixes the places for a replay, `burst(int n)` lets `n` go, `alive()` counts sprites still rising.

### Full-screen screens

A full-screen screen owns the whole window, in one of two modes (`@Incubating FullScreen`). `FRAMED` keeps a margin
and a border round the face, for a page that reads as a window over the game; `EDGE_TO_EDGE` lets the face run past
the window edges, for a map or a long settings list. Both have a header with a title and a hint bar at the bottom.
Extend `FullScreenPanel` and fill `body()`, or lay rows in `columns(min, max, most)`:

```java
class AtlasPanel extends FullScreenPanel {
    AtlasPanel(Theme theme, Words words, int w, int h) {
        super(FullScreen.Mode.EDGE_TO_EDGE, theme, words, w, h);
        title("Atlas").hint("{M}", "Close", () -> MinuitScreen.show(null));
        add(new MapComponent(body()).source(VanillaMaps.INSTANCE).mapId(mapId)); // the map takes the whole body
    }
}
```

A settings page goes full screen with `SettingsPanel.fullScreen`; framed it keeps one centred column, edge to edge it
fills up to two columns beside the rail:

```java
return SettingsPanel.fullScreen(FullScreen.Mode.EDGE_TO_EDGE, theme, words(), w, h, model, "My mod",
        () -> MinuitScreen.show(null), null)
    .hint("{Esc}", "Close").hint("{Ctrl+Z}", "Undo")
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

### Added in 3.0

A health bar whose last fifth is out of reach, hatched, on a darker track:

```java
new ProgressComponent(box, 0.6F).locked(0.8F, 1F).lockedPattern(FillPattern.CROSS_HATCH).trackShade(0.3F);
```

- Bars: `locked(from, to)`, `lockedPattern(pattern)`, `lockedInk(argb)`, `trackColor(argb)` and `trackShade(amount)`
  on `ProgressComponent`, `HudBar`, `CountdownComponent` and `ZoneGaugeComponent`. Patterns: `FillPattern.HATCH`,
  `CROSS_HATCH`, `DOTS`, `CHECKER`, or `FillPattern.hatch(spacing, width, rising)`, `crossHatch(spacing, width)`,
  `checker(cell)`.
- Sliders: `defaultValue(v)` puts a tick on the track and `resetToDefault()` returns to it; `origin(v)` fills from
  that value (0 on a -1 to 1 offset fills from the centre); `markChanged(true)` writes a changed value in the accent.
- Peek: `panel.peekOnDrag(true)`, or `peekOnDrag(true)` on one `SliderComponent`, `RangeSliderComponent` or
  `ColorPickerComponent`, fades the rest of the panel while the player drags, so the world behind shows.
- Settings: `SettingsPanel.bottomButton(label, tooltip, run)` and `resetAllButton()` fill a bar under the rows;
  `density(SettingsPanel.Density.COMFORTABLE | COMPACT)`; `centredIn(screenW, screenH)` keeps the panel centred as
  its rows change.
- Titles: `Theme.withTitleFont()` (the built-in pixel font) or `withTitleFont(font)`, `ButtonComponent.titleLabel(true)` for a primary
  action's label, `Heading.lineHeight(theme)`.
- Colours on cards: `RowCard.titleColour(argb)`, `HudPanel.titleColour(argb)`, `WindowComponent.bannerTitleColour(argb)`
  and `bannerIcon(art)`, each kept readable on its plate; `MultiStopToggleComponent.stopAccents(argb...)`;
  `RowItemStrip.maxIcons(n)`.
- HUD: `HudWaypoint.waypoint(id, x, y, z, label, argb)` and `hideWithin(blocks)`; `HudCompass.bearing(fromX, fromZ, toX, toZ)`;
  `HudEventLog.post(key, HudEventLog.Tone.GOOD, icon, amount, text)` merges posts of one key within
  `mergeWindow(ms)`, `newestOnTop(true)`; `HudCamera.project(x, y, z, width, height, out)`.
- Node graphs: `NodeGraphComponent.node(id, x, y)`, `unlink(from, to)`, `onActivate(id -> ...)`,
  `onLinkClick((from, to) -> ...)`, `linkStyle(NodeGraphComponent.LinkStyle.STRAIGHT)`, `miniMap(corner)`,
  `nodeAt(mx, my)`; `GraphLayout.layered(direction, gapAcross, gapAlong)` places nodes in layers by prerequisite.
- Footprint grids in a menu: on the server, `FootprintMenus` keeps one slot per cell (`clicked`, `quickMoveInto`,
  `turnedBits` and `settle` for saving); on the client, `FootprintGridComponent.menu(firstSlot, turned,
  carriedTurned)`, `onMove(move -> ...)` (false vetoes a drop), `exchanges(true)` (a drop on one piece trades places),
  `putBack()`.
- Held item card: `HeldItemCard.showIcon(false)`, `showDurability(false)`, `showAppends(false)` (the lines other
  mods add).
- Server: `MinuitServer.playerLists()` sends a player-list card that clients with minuit draw in place of the game's
  list.
- Also `Tip.withBody(icon, parts)`, `WorldBubbles.stackOf(entityId)`, `FloatingParticlesComponent.crit()`.

### Instruments: tape, marks, attitude, waypoints, rings (3.0, `@Incubating`)

A speed tape with a cruise bug and a never-exceed line, over the world:

```java
TapeComponent speed = new TapeComponent(new Box("spd", 0, 0, 34, 90), 80, 10)
        .minorEvery(2).scaleSide(SurfaceSide.LEFT).readout(TapeComponent.Readout.BOX)
        .unit("m/s").unitBelow(true).bare(true);
speed.mark(0, cruise, Mark.BUG);
speed.mark(1, neverExceed, Mark.LINE);
speed.setValue(currentSpeed);   // each tick
```

- `TapeComponent(box, span, step)`: a scale of ticks and numbers scrolls past a fixed readout. `span` is the value
  across the scale, `step` the value between two ticks. A box taller than wide is vertical, higher values up; a box
  wider than tall lies on its side, higher values to the right. It only shows: no focus, no keys. NaN or an infinity
  shows a dash.
- Scale: `scale(span, step)` (a gauge sets its ticks with `ticks(step)` alone: its span is its range), `labelEvery(n)` (2, 0 for no numbers), `minorEvery(n)` (shorter ticks between steps, 1
  draws none), `labelFormat(DoubleFunction<String>)`, `wrap(360)` (the scale starts over, for a heading),
  `inverted(true)` (higher values down, as a depth gauge), `scaleSide(SurfaceSide)` (the edge the ticks stand on,
  `RIGHT` by default; on a tape lying on its side `LEFT` and `RIGHT` mean top and bottom).
- Readout: `readout(TapeComponent.Readout.BAND | BOX)` (a strip across the tape, or a box sized to its text with a
  notch), `readoutScale(1 | 2)` (a whole multiple of the font), `unit(text)`, `unitBelow(true)`,
  `valueFormat(DoubleFunction<String>)`. `bare(true)` drops the well, the readout fill and the frame: white ticks
  and text with the black veil shadow over the world, the panel's text colours on a panel.
- `Mark`: `LINE` is a limit across the scale in the theme's warn colour; `BUG` is a caret on the edge in the accent.
  `mark(slot, value, Mark)` and `mark(slot, value, Mark, argb)` (argb 0 takes the theme's colour) set one of
  `TapeComponent.MARK_SLOTS` (8) slots; a value of NaN takes the mark away. A moving mark allocates nothing. The
  2.x `marker(value)` became `mark(0, value, Mark.LINE)`.
- `RadarComponent(box)`: a round radar or compass rose, drawn in the largest circle that fits the box (32 by 32 at
  least). `heading(degrees)` is the bearing of the top of the face, so the ticks and letters turn with it;
  bearings run clockwise from north, so a blip at bearing 90 sits right of the middle at heading 0 and left of it at
  heading 180. `blip(slot, bearing, range, Mark, argb)` and `blip(slot, bearing, range, IconArt, argb)` put one of
  `RadarComponent.BLIP_SLOTS` (32) blips at a range from 0 (the middle) to 1 (the rim); a bigger range is pinned to
  the rim, a NaN bearing or range (or `clearBlip(slot)`) takes it away, and a moving blip allocates nothing. `Mark.LINE`
  is a hollow square in the warn colour, `Mark.BUG` a filled cross in the accent. `rings(n)` (2) dashed range rings,
  `ticks(stepDegrees)` (30), `labelEvery(n)` (3), `labelFormat(DoubleFunction<String>)` (N, E, S, W, then degrees),
  `cardinals(boolean)`, `needle(bearing)` (a line from the middle to the rim in the accent; NaN removes it),
  `bare(true)` (no disc or frame: white rings, ticks and text with the black veil shadow). Mob radar, boat sonar,
  treasure compass. It only shows: no focus, no keys.
- `AttitudeComponent` options: `bare(true)` (no sky, ground or frame: horizon, ladder and labels in the HUD ink
  with a shadow over the world, the panel's text colours on a panel), `clip(width, height)` (a ladder window centred in the box; the box stays the handle in the HUD
  editor), `rungLabels(boolean)` (degrees at both rung ends, on by default), `craftMark(boolean)` (the fixed mark
  in the middle, on by default), `conformal(fovDegrees, layerHeight)` (rungs placed by the tangent of their angle,
  so a rung lies on its true world angle when the box is centred on a layer that tall; replaces `pitchRange`).
- Waypoints that are directions: `HudWaypoint.direction(id, dx, dy, dz, label, argb)` marks a point at infinity
  along a vector of any length (a velocity, a heading), with no distance text. It updates in place, so it runs every
  frame without allocating. `distance(id, boolean)` shows or hides the distance of one marker. `within(width,
  height)` makes the part a movable box (at least 32 by 32, centred), and a marker outside it sticks to its edge with
  an arrow:

```java
HudWaypoint flight = HudLayer.main().add(new HudWaypoint("mymod", "fpm").within(120, 90));
flight.direction("vel", vx, vy, vz, "", 0).icon("vel", myPathSymbol);   // once
flight.direction("vel", vx, vy, vz, "", 0);                              // each frame
```

- `HudCamera.projectDirection(dx, dy, dz, width, height, out)` projects a direction the same way and returns
  false when the camera is not ready or the vector is zero; `Point.distance` is 0. `HudCamera.roll()` is the camera's
  roll in degrees, positive turning what sits right of the view axis up the screen. A mod that rolls the view gives
  the HUD its roll once, the same on every loader:

```java
HudCamera.rollSource(() -> myCraft.rollDegrees());   // once, at client setup
```

  The source replaces the roll Forge and NeoForge read from the camera-angles event, so a mod that also rolls the
  world through that event shows one roll, not two; without a source the roll is 0 on Fabric. The last mod to
  register wins; `rollSource(null)` clears it. It is called on the render thread, possibly several times a frame; it must return the same value within a frame. NaN falls back to
  the event's roll.
- `Draw.ring(cx, cy, radius, thickness, startDeg, sweepDeg, argb)` draws an arc or a whole ring of whole GUI pixels,
  centred on the corner between four pixels at `(cx, cy)`, its outer edge `radius` pixels out. Angles are degrees
  clockwise from 12 o'clock; a sweep of 360 or more is the whole ring, a negative one runs anticlockwise.
  `ringDashed(cx, cy, radius, thickness, startDeg, sweepDeg, on, off, argb)` cuts it in dashes `on` pixels long with
  `off` pixels between, counted along the middle from the arc's anticlockwise end: `startDeg` for a positive
  sweep, `startDeg + sweepDeg` for a negative one. Both are cached per radius and thickness,
  so a moving sweep allocates nothing, and every renderer shows the same pixels.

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
  A toast minuit draws leaves as the player chose on the theme page (`toastLeave` in `minuit-client.json`, read and
  set with `@Incubating MinuitClient.toastLeave()`): `fade` by default, the card fading out over its last 300 ms
  (an item icon goes at half opacity), or `slide`, the game's way, the card opaque while the game slides it out.
  It covers every toast from `Toasts.show` and the themed advancement toast (1.20.1 and later); toasts in the game's
  own look leave the game's way.
- `@Incubating DropdownComponent.of(box, List.of("Easy", "Normal", "Hard"), 1, i -> mode = i)`: a plain select that
  opens its own list, no `Entry` or overlay setter to write; `of(box, values, v -> v.name(), current, v -> ...)` takes
  values with a label function. `selected()` reads the index, `selected(i)` sets it without calling back.
- `EntityPreviewComponent`: an entity or a block in 3D; drag to turn it, or let it follow the mouse.
- `@Incubating PlayerListPart`: a tip card part that lists players, one row each: head, name, then the columns you
  add with `stat(icon, rgb, p -> count)`, `text(p -> span)` and `ping()`. `ping()` draws the game's own bars
  (the `icon/ping_*` GUI sprites, the icons.png cells before 1.20.2); `ping(unmeasured, l1, l2, l3, l4, l5)` takes
  six `IconArt` of your own, fitted to the row height (taller art shrinks, the game's 10 by 8 icons are untouched). `SpriteIcon.orElse(art)` draws `art` where the game lacks the sprite's file. Rows follow the game's order (list order,
  spectators last, team name, name) and wrap into columns of 20 as the game's list does.
  `PlayerEntry.team()` holds the team's name, empty for a player in no team; show it with
  `text(p -> Span.of(p.team(), Palette.Role.TEXT_SOFT))`.
  `new PlayerListPart(ClientPlayers::listed)` lists the client's players (`client.ClientPlayers.listed()`, `self()`);
  any `Supplier<List<PlayerEntry>>` works. Put it in a card with `Tip.card().part(players)`; on the HUD, show the
  card while the game shows its own list with `visibleWhen(HudLayer.main()::playerListHeld)`.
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
to the game's GUI Scale (0 follows it, whole steps only, clamped to 1 and the largest scale the window holds). `MinuitClient.UI_SCALE_AUTO`
(1000) is Auto: 2 at 1280x720, 3 at 1920x1080, 4 at 2560x1440, within 3 steps of the game's GUI Scale.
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

### Tooltip kit: stats, values, header, frames, short and long form (2.2, `@Incubating`)

More lines and a richer header for `Tip.card()`, after the stat and badge tooltips of RPG mods. Each part draws in a family frame and in the game's own box.

Lines:

```java
Tip.card().title("Ember Blade")
        .stat(TipStat.of("Attack", "+7"))
        .stat(TipStat.of("Fire damage", "+3").icon(Icon.FLAME.glyph16()))
        .stat(TipStat.of("Level", "20").plain().mark(false))
        .money("Value:", Span.amount(GOLD, 3).tint(Role.WARN), Span.amount(SILVER, 12))
        .tags(Span.chip("Legendary", 0xFFD700), Span.chip("Sword", Role.LINK), Span.chip("Fire", Role.BAD))
        .build();
```

- `TipStat.of(label, value)`: the label in the soft ink, the value in an ink from its sign (`TipStat.signInk(value)`: "+" is good, "-" or a minus sign before a digit is bad, anything else the text ink). `icon(art)` and `icon(art, Role tint)` put an 8 px icon before the line, `iconAfter(art)` at its end; `valueFirst()` gives "+3 Health"; `good()`, `bad()` and `plain()` force the value's ink; `mark(boolean pass)` ends the line with a pass or fail mark; `spans()` gives the line's spans. In the game's own box the inks are the game's.
- `Tip.Builder.stat(TipStat)` and `stat(IconArt icon, String label, String value)` (a null icon adds none).
- `Tip.Builder.money(String label, Currency c, long amount)` and `money(String label, Span... amounts)`: the label in the soft ink, then amounts a space apart.
- `Tip.Builder.tags(Span... tags)`: tags a space apart on one line. A tag that would pass the tip's width starts the next row and is never cut.
- `Span.mark(boolean pass)`: the theme's `CHECK` in the good colour or `CLOSE` in the bad one, at 8 px.
- `Span.amount(Currency c, long amount)`: the currency's icon (its own, else the theme's `COIN`) at 8 px, then `c.text(amount)` in the line's ink. It never splits.
- `Span.tint(Palette.Role)` and `Span.tint(int rgb)`: an icon span drawn in that ink. A glyph takes it, an item or a sprite keeps its colours; a span that is not an icon throws.
- `Span.chip(String text, int rgb)`: a pill in a fill of its own, the text white or near-black, whichever reads better. A `Span.chip(text, role)` with a null role falls back to the `SECTION` fill.
- `Span.level(String text, int level, int max)`: a pill filled good for the lowest third of `max`, link for the middle, bad for the top. `max` under 1 throws.
- `Span.bracketed(String word, Palette.Role)` and `bracketed(word, int rgb)`: "[word]" in that ink.

Header:

```java
Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Ember Blade").subtitle("Sword")
        .titleInk(Role.BAD).titleChip(Span.chip("RARE", Role.LINK)).badge("NEW").badgeFill(Role.GOOD)
        .line(Span.of("Forged in the Nether", Role.TEXT_SOFT))
        .build();
```

- `iconFramed(IconArt)`: the picture, 16 px, in a 22 px framed square (the family's `iconFrame`; a 1 px ring in the decor colour, else the rule colour, in the game's box), the title 4 px after the square.
- `subtitle(String)`: a soft line under the title, beside the picture. `Tip.subtitle()` reads it.
- `titleInk(Palette.Role)` and `titleInk(int rgb)`: the title's ink, accent by default, moved in lightness until it reads (4.5:1 on a bar). `Tip.titleInk()` and `Tip.titleRgb()` (-1 for none) read it.
- `badgeFill(Palette.Role)` and `badgeFill(int rgb)`: the badge pill's fill. Its words are white or near-black by contrast, unless `badge(text, ink)` names an ink. `Tip.badgeFill()` and `Tip.badgeFillRgb()` read it.
- `titleChip(Span)`: a pill before the title, 4 px apart. It shows with a title only. `Tip.titleChip()`.
- `cornerMark(String letter)` (the first character) and `cornerMark(IconArt)` (8 px): a 12 px plate centred on the frame's bottom right corner, in the decor colour (the accent with no decor), the ink by contrast. A family frame draws it; the game's box has no room outside its edge and draws none. `Tip.cornerLetter()` and `Tip.cornerIcon()`.
- `Tip.Decor.BAR`: a solid bar behind the header in the decor colour. A family draws it from the top inner edge to 2 px under the head; the game's box fills inside its border.
- `header(Tip from)`: copies another tip's header and frame in place of any set before: picture, title, title lines, subtitle, title ink and chip, badge with its ink and fill, corner mark, frame and wrap width. Parts are not copied.

Frames and shine:

```java
Tip.card().title("Star Blade")
        .frame(TipFrame.of(0xFFAA00).named("relic").looks(Tip.Decor.BORDER).shine(true))
        .stat(TipStat.of("Attack", "+9"))
        .build();
```

- `TipFrame` is a value type for a tip's frame. `of(Palette.Role)` and `of(int rgb)` give a border in that colour; `rarity(Rarity)` gives the rarity's role with a border and no corner squares (`COMMON` too, in grey; `looks(Tip.Decor.BORDER, Tip.Decor.CORNERS)` turns the squares on); `plain()` has no colour and no look. `named(String)` names a frame for a resource pack's art, which no pack ships yet, so the colour frame draws. `looks(Tip.Decor...)` and `shine(boolean)` change a copy. Getters `role()`, `rgb()`, `name()`, `looks()`, `shines()`; equal by value.
- Next version: `TipFrame.rarity(Rarity)` takes `Rarity.hue()`, a fixed colour the same in every theme, so two rarities never share one: `COMMON` grey 0xAAAAAA, `UNCOMMON` green 0x55FF55, `RARE` blue 0x6B8CFF, `EPIC` violet 0xC050FF, `LEGENDARY` gold 0xFFAA00. `COMMON` now gets a border too. The corner squares are off by default. A slot's rarity frame still takes `Rarity.role()` from the palette. In the Bedrock family the ring also colours the frame's bottom ledge.
- `Tip.Builder.frame(TipFrame)` replaces any `decor` or frame set before. `decor(role, looks...)` and `decor(rgb, looks...)` now map onto it, so both spellings give equal tips. `Tip.frameName()` and `Tip.shine()` read it.
- The shine is one sweep each time the tip shows: a white band 8 px wide over the outer 2 px of the frame, 500 ms left to right along the top and bottom, then 500 ms down the sides, the corners kept clear. Under reduced motion or the player's motion `NONE` it does not run.

Short and long form:

```java
Tip.card().title("Ember Blade")
        .stat(TipStat.of("Attack", "+7"))
        .held()
        .line(Span.of("Sets the target on fire for 4 seconds.", Role.TEXT_SOFT))
        .always()
        .stat(TipStat.of("Fire damage", "+3").icon(Icon.FLAME.glyph16()))
        .build();
```

- `held()`: parts added after it show only while Shift is held. `always()` goes back to parts shown in both forms.
- The short form shows the hint where the first held run starts. `expandHint(String template)` sets it as an `InputLine` template (null or empty for none); the default is the lang entry `minuit.tip.more`, "{Shift} More", read at `build()`.
- `Tip.parts()` is the short form's parts; `parts(boolean held)`, `hasHeld()` and `form(boolean held)` give either form as a tip with no held parts, built once with the tip, for a renderer that does not read keys. `TipDelay` and `TipCardComponent` read Shift from `BaseComponent.heldKeys()`.

Limits. A tip that carries an `item(...)` part goes through the game's own item tooltip on the ports from 1.20.1 up. There the tip keeps its header (picture, title, subtitle, badge) and its frame: `TipLayout.drawInGameBox` draws the border, corners, title band, shine and corner mark round the box that `ItemTipLook.box` recorded for the game's tooltip. Shift reaches an item tooltip in an inventory screen, so such a tip shows its long form while Shift is held (`MinuitClientTooltip` on 1.20.1, 1.21.1 and 26.x, the port11x hook on 1.18.2 and 1.19.2). On 26.x `BaseComponent.heldKeys()` reads the live key state (`hasShiftDown`), so the long form under Shift follows the key. The frame name draws nothing yet.

Next version: an item tooltip switches to the tip's long form while Shift is held, on 1.20.1, 1.21.1 and 26.x. On 1.18.2 and 1.19.2 (Forge and Fabric) the kit's item tooltip hook is there too: themed item tooltips, and minuit tips with their Shift long form on the game's tooltip. On 1.16.5 a tip's `item(...)` part lists the item's own tooltip lines.

A `SlotComponent` with a tooltip card (`slot.tooltip(Tip)`) now shows the card; before, the slot ignored it. The card's `item(...)` part brings the item's own lines back, where the card places them:

```java
new SlotComponent(box).item(ItemView.of("minecraft:diamond_sword")).tooltip(relicTip());
```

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
| `horizontalRange(blocks)` | off | also hidden past this distance across the ground (x and z only), whatever the height; no fade |
| `fade(blocks)` | 1 | fades out over the last blocks of the range; 0 is a hard edge |
| `seeThrough(on)` | false | drawn through blocks; off, a block between the camera and the tag hides it |
| `backFace(on)` | false | a face tag stays drawn when the eye is behind its face |
| `size(guiScale)` | 1 | constant size on screen, as a multiple of the GUI scale |
| `worldWidth(blocks)` | off | as wide as this in the world, so it shrinks with distance (never under half the GUI size) |
| `life(ticks)` | forever | removed after this many client ticks |
| `hint(line)` | none | one line under the tag while it is aimed |
| `onClick(handler)` | none | gets the attack and use keys while the tag is aimed; on 1.20.1 and later a held use key clicks once per press |
| `hideWhileSneaking(on)` | false | neither drawn nor aimed while the player sneaks |
| `mode(Mode)` | `FACING` | `SURFACE` lays the tag flat on its face anchor (below) |
| `backing(on)` | true | a `SURFACE` tag draws the theme's raised face (its button look) under its content, lit while aimed |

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

### Tags flat on a block face

`mode(WorldTag.Mode.SURFACE)` (2.2, `@Incubating`) lays the tag flat on the block face of its anchor, like a painted
plate: sized in blocks, hidden by whatever stands in front of it, never drawn from behind. It needs a
`WorldAnchor.face` anchor; `mode` and `anchor` throw `IllegalArgumentException` otherwise. `mode()` reads the mode.

A lock plate on a wall, its price shown only while the player aims at it:

```java
WorldTags.budget("mymod", 8);                         // at most the nearest 8 tags of this mod
WorldTags.add(new WorldTag("mymod", "plate:" + x + ":" + z,
        WorldAnchor.face(x, y, z, WorldAnchor.Face.NORTH).at(0.5, 0.5).lift(0.01),
        16, 16, (d, theme, box, aimed) -> theme.icon(Icon.LOCK).draw(d, 4, 4, tint, 1F))
    .mode(WorldTag.Mode.SURFACE)
    .worldWidth(0.32)                                 // 0.32 block wide; the height follows the 16 x 16 box
    .hint("Unlock
" + price)                         // one line per 
, under the tile
    .range(5).hideWhileSneaking(true)
    .onClick(click -> click.use() && Net.sendUnlock(x, z)));
```

- Size: `worldWidth(blocks)` is the tile's width on the face; with none set, one tag pixel per block texel (16 per
  block), so a 16 x 16 box covers the face like a block texture. The height follows the content's aspect.
- Content: a component or a painter, drawn into a texture that lies on the face. It can hold fills, `Icon` glyphs,
  textures, sprites, item icons and, from 3.0, text: each string is drawn over the texture in the game's font, so
  any language and resource pack shows. A line half out of a scroll box is left out rather than spill over its
  edge. Entities, the game's own GUI art and images a family baked itself do not reach the tile. `hint` still
  shows on a theme plate under the tile while it is aimed.
- Aim: the crosshair ray against the tile's rectangle, nearer than the block the crosshair hits; the content gets
  the hit point as its mouse point, so hover looks work.
- Panels (3.0): a component tree as content (a `StackComponent` with buttons, a list, text) is a panel on the
  face. The attack and use keys both press the widget at the hit point as a left click; the mouse wheel scrolls
  it. When no widget takes the click, `onClick` gets it. No keyboard and no drag. Density is `width /
  worldWidth` tag pixels per block: the font is 8 pixels high, so a panel with text reads well at 48 to 64 pixels
  per block (`worldWidth(2)` for a 120 pixel wide panel).
- `backing(false)` drops the theme's raised face, for a painter that draws its own tile.
- The tile is drawn at full brightness; the world's light does not reach it yet.

`WorldTags.budget(modId, n)` draws and aims at most the nearest `n` tags of that mod each frame, before the global cap
of 64 tags; 0 clears the budget. It applies to both modes.

Versions: `SURFACE` is drawn flat on every version, 1.12.2 to 26.3 (1.12.2 and 1.16.5 to 1.19.2 from 3.0; before,
they drew the tag as a `FACING` billboard).

## Checking a layout

A one-line text that does not fit is cut with an ellipsis. Since 2.3.0, while the pointer is over it or over the
component that draws it, it scrolls from right to left inside its room so all of it can be read: one second on its
start, 30 GUI pixels a second, 1.5 seconds on its end, then again from the start. It comes back cut as soon as the
pointer leaves. With motion off (the player's reduced motion or the style `NONE`), and for a wrapped paragraph cut on
its last line, the full text shows as a tooltip instead. No code from you either way. `cutTip(false)` on a component
(`@Incubating`) turns both off for it and its children, for a marquee or a teaser cut on purpose.

To find cuts while you build, start the game with `-Dminuit.layoutCheck=true`: each cut text is logged once. With
`-Dminuit.inspect=true` (the Inspector, a dev tool) F8 toggles an outline on every widget, a red one on each cut text,
and a card for the widget under the pointer with its class, box and palette roles; `-Dminuit.inspect.key=<code>`
picks another key. The inspector also turns the layout check on. Both are for development and are not API.

A panel can also be drawn with no game running, to a PNG in Minecraft's own font, from minuit's repository:
`testbench/AdopterBench.java`. Write one class with `public static BaseComponent bench(Theme theme, int width, int
height)` that builds your panel from your core code, compile minuit's bench (`bash testbench/run.sh` builds it in
`build/testbench`), then run `java -cp "build/testbench;core/build/classes/java/main;<your classes>;<minecraft jar>"
AdopterBench my.mod.MyPanelBench out.png 427 240 slate dark`. It prints every string drawn with its position. The bench
is a dev tool, not API.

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
    implementation 'dev.dryaides:minuit-paper-26.1.2:3.0.0'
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

## What lights by use

Installed alone, minuit shows nothing in the game but its theme page (Config button in the mods list, and an
unbound key). Each part below draws only once a mod uses it, with no declaration:

- HUD parts: the ones a mod adds with `HudLayer.main().add`.
- Speech bubbles and world tags: what a mod says or tags.
- Kit screens over game menus: the menus a mod registered a factory for (`MinuitMenuScreens`).
- Server forms: the forms a server sends.
- A mod's own screens wear its theme.

The game-wide looks start off, so a pack that installs minuit only because your mod requires it sees no change:
the theme tab on the game's container screens (`THEME_TAB`), themed game tooltips (`GAME_TOOLTIPS`) and toasts
(`GAME_TOASTS`), the whole-game theme (`WHOLE_GAME`), minuit's player list (`PLAYER_LIST`), the held item's card
(`HELD_ITEM_CARD`), chat bubbles (`CHAT_BUBBLES`) and the Bedrock hotbar (`BEDROCK_HOTBAR`). A mod reads each with
`Minuit.features().on(Feature.THEME_TAB)` (`@Incubating`; `MENUS` is the modpack's menu look).

A mod that wants one of them for its players asks for it. The ask turns the look on only for players who have not
set it, in a modpack that has not set it: the player's file wins, then the modpack's `settings.json`, then any mod's
ask, else off. The player turns it back off on the theme page, and that choice holds.

In the mod's metadata, read by minuit at its own start, before any mod's code runs (no class reference, so it
suits an optional dependency):

```json
"custom": {"minuit_features": ["theme_tab", "game_tooltips"]}
```

```toml
[modproperties.mymod]
minuit_features = ["theme_tab", "game_tooltips"]
```

The first is `fabric.mod.json`, the second Forge's `mods.toml` or NeoForge's `neoforge.mods.toml`. On Forge 1.12.2:
`@Mod(customProperties = @Mod.CustomProperty(k = "minuit_features", v = "theme_tab,game_tooltips"))`. Names are the
`Feature` names in lower case; minuit logs and skips a name it does not know.

Or in code, at client start, once the loader says minuit is there:

```java
Minuit.features().turnOn("mymod", Feature.THEME_TAB);
```

A late call applies from the next frame, `WHOLE_GAME` from the next resource reload, so the metadata is the safer
place for it. `MENUS` cannot be asked: it is the modpack's art. `HeldItemCard.turnOn` and `turnOff` go through the
same asks; `turnOff` still keeps the card off for everyone.

The player sees each asking mod on the "Other mods" tab of minuit's theme page, with the features it asked
for and one switch: off withholds that mod's asks (saved as `withheldMods` in `config/minuit-client.json`, a modpack
may set the same key), so they turn nothing on while another mod's ask still counts. The page names a mod with the
display name and icon from its metadata (fabric.mod.json `icon`, `logoFile` in mods.toml or mcmod.info), or its
initial on a tile when it has no icon. The tab also lists each mod that registered a theme, with a second switch:
off keeps that mod's screens in the theme it registered whatever the player picked (saved as `ownScreenMods`, a
modpack may set it too). Its first row, "Apply this theme everywhere", gives the page's pick to every mod, clears
`ownScreenMods` and turns the whole-game theme on as a flip of its row would, so its reset still lands on the
modpack's value. Mod pages can show the same tab:
`ThemePickerPanel.modsUsingMinuit(mods, (id, on) -> themed, (id, on) -> granted)` (`@Incubating`).

## What is API

The API is stable within 3.x: no 3.x minor release breaks it. That covers public types in
`dev.dryaides.minuit`, `.widget`, `.theme`, `.draw`, `.client`, `.server` and `.form` (forms and `ClientInfo`).
Moving from 2.x: `MIGRATION-3.0.md`. Not API: anything in a package named `internal`,
`dev.dryaides.minuit.wire` (see `FORMS_WIRE.md`), and types marked `@Internal`, which are minuit's host and
loader glue, public only because another minuit package names them. Host state (sound cues, clock, held
keys, motion) is read through `BaseComponent`'s static getters; only minuit's host sets it. Methods added to `Draw` or `PanelComponent`
within 3.x always have a body, so subclasses keep compiling.

Types marked `@Incubating` may change in a minor release; they leave incubation by losing the mark.
`FrameStyle` parts added after 1.0 (`plate`, `dot`, `row`, `popup`, the mixed `checkbox`, `radio`)
have a default drawn from the palette and `corner()`, so a family needs no new code.

Themes: see `THEMES.md`.

Added in 2.2 (`@Incubating`): `Themes.ORBIT`, the space family Orbit in its Sunside
chroma, drawn by `FrameStyles.ORBIT` (`OrbitFrame`) (Nightside is the dim night chroma, both dark only). A mod makes it its default look with
`Themes.register(Themes.ORBIT.as("mymod"), "My Mod")`; THEMES.md, "Orbit", shows how a screen keeps it whatever the
player picked.

Also added in 2.2 (`@Incubating`): `HudRewardReveal`, `LabeledButtonRowComponent`, the opt-in 16 px icon set, window banners and trailing rows, `ButtonComponent.clickToConfirm` and `shortcut`, `DialogComponent.input`, `EditableLabelComponent`, `Words.count`, `OnceHints` and `notice`. See the 2.2 sections under Components.

## Credits

The first widgets were inspired by the mod Laura by Vyrriox (MIT). Its licence ships in the jar at
`META-INF/licenses/mods-mc-laura-MIT.txt`.

The paint bucket icon comes from [Pixel Icons](https://nikoichu.itch.io/pixel-icons) by nikoichu (CC0).
