package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.widget.AttitudeComponent;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.BreadcrumbComponent;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.CardComponent;
import dev.dryaides.minuit.widget.ChecklistComponent;
import dev.dryaides.minuit.widget.ContextMenuComponent;
import dev.dryaides.minuit.widget.ContextMenuComponent.Item;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.widget.DialogueComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.EditableLabelComponent;
import dev.dryaides.minuit.widget.Effects;
import dev.dryaides.minuit.widget.FloatingParticlesComponent;
import dev.dryaides.minuit.widget.GridComponent;
import dev.dryaides.minuit.draw.Hit3D;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCounter;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.widget.HudPanel;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.LabeledButtonRowComponent;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.draw.Mesh3D;
import dev.dryaides.minuit.widget.MenuComponent;
import dev.dryaides.minuit.widget.MenubarComponent;
import dev.dryaides.minuit.widget.NoticeComponent;
import dev.dryaides.minuit.widget.On;
import dev.dryaides.minuit.widget.PageStackComponent;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PlayerListPart;
import dev.dryaides.minuit.widget.Quest;
import dev.dryaides.minuit.widget.QuestBookComponent;
import dev.dryaides.minuit.widget.RangeSliderComponent;
import dev.dryaides.minuit.widget.ProgressComponent;
import dev.dryaides.minuit.widget.Rarity;
import dev.dryaides.minuit.widget.RewardStripComponent;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.widget.Scene3DComponent;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.SliderComponent;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.StepperComponent;
import dev.dryaides.minuit.widget.TextComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.widget.TextStyle;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipCardComponent;
import dev.dryaides.minuit.widget.TipFrame;
import dev.dryaides.minuit.client.ClientPlayers;
import dev.dryaides.minuit.widget.TipStat;
import dev.dryaides.minuit.widget.ToggleComponent;
import dev.dryaides.minuit.widget.UnitFrameComponent;
import dev.dryaides.minuit.widget.VanillaHud;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Card;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class KitScenes {
    public static final List<String> IDS = List.of("attitude/horizon", "checklist/quest", "rewardstrip/daily",
            "dialogue/answers", "unitframe/party", "tipcard/perks", "tipcard/recipe", "editablelabel/name", "notice/variants",
            "labeledbuttonrow/rows", "scene3d/globe", "button/confirm", "toggle/caption", "settings/sections", "settings/rows", "pages/stack",
            "progress/segments", "button/cooldown", "hud/panel", "tooltip/kit", "effects/lift", "effects/cells", "effects/more", "effects/fade", "overlays/menus", "textstyle/paragraphs",
            "particles/ambient", "playerlist/tab", "stepper/clamp", "rangeslider/clamp", "effects/appear", "hud/counter",
            "settings/file", "questbook/tabs");

    private static final int PAD = SiteScenes.PAD;

    private KitScenes() {
    }

    private static Stage card(String id, Theme t, Card c) {
        return new Stage(id, t, c.cw + 2 * PAD, c.ch + 2 * PAD, 0, 0, -100, -100, 6).panel(c);
    }

    public static Stage stage(String id, Theme t) {
        switch (id) {
            case "attitude/horizon": {
                Card c = new Card(t, 156, 84);
                c.put(new AttitudeComponent(c.place(10, 10, 64, 64)).attitude(12, 20));
                c.put(new AttitudeComponent(c.place(82, 10, 64, 64)).attitude(-18, -45));
                return card(id, t, c);
            }
            case "checklist/quest": {
                Card c = new Card(t, 224, 70);
                ChecklistComponent goals = c.put(new ChecklistComponent(c.place(10, 8, 204, 0),
                        List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots", "Forge an iron sword")));
                goals.state(0, ChecklistComponent.State.DONE);
                goals.progress(1, 5, 12).hint(1, "Look below y 64, near caves");
                goals.progress(2, 0, 12);
                goals.onClick(i -> { });
                return card(id, t, c);
            }
            case "rewardstrip/daily": {
                Card c = new Card(t, 224, 2 * RewardStripComponent.HEIGHT + 24);
                Currency emeralds = Currency.of("Emeralds", ItemView.of("minecraft:emerald"));
                c.put(new RewardStripComponent(c.place(10, 8, 204, RewardStripComponent.HEIGHT)).amount(emeralds, 12)
                        .item(ItemView.of("minecraft:golden_apple", 2)).item(ItemView.of("minecraft:experience_bottle", 8)));
                c.put(new RewardStripComponent(c.place(10, 16 + RewardStripComponent.HEIGHT, 204, RewardStripComponent.HEIGHT))
                        .amount(emeralds, 5).item(ItemView.of("minecraft:bread", 6)).claimed(true));
                return card(id, t, c);
            }
            case "dialogue/answers": {
                Card c = new Card(t, 260, 104);
                DialogueComponent talk = c.put(new DialogueComponent(c.place(8, 8, 244, 88)).speaker("Sunny").skin(SiteScenes.skin("Sunny"))
                        .text("The mine collapsed last night.\nIf you bring me 12 iron ingots, I can shore it up before the next storm.")
                        .reveal(0)
                        .choice(ItemView.of("minecraft:iron_ingot"), "I will bring the iron.", () -> { })
                        .choice("What happened down there?", () -> { })
                        .choice("Can I pay in emeralds instead?", () -> { })
                        .seen(1, true)
                        .disabled(2, true, "You have no emeralds"));
                for (int i = 0; i < 8 && !talk.choosing() && talk.advance(); i++) {
                }
                return card(id, t, c);
            }
            case "unitframe/party": {
                Card c = new Card(t, 240, 64);
                c.put(new UnitFrameComponent(c.place(8, 8, 108, 22), "Alex").skin(SiteScenes.skin("Alex")).tag("12")
                        .bar(0, 0.9F).bar(1, 0.6F).leader(true).onClick(() -> { }));
                c.put(new UnitFrameComponent(c.place(124, 8, 108, 22), "Steve").skin(SiteScenes.skin("Steve")).tag("9")
                        .bar(0, 0.35F).bar(1, 0.8F).selected(true).onClick(() -> { }));
                c.put(new UnitFrameComponent(c.place(8, 34, 108, 22), "Noor").skin(SiteScenes.skin("Noor")).tag("11")
                        .bar(0, 0F).bar(1, 0.2F).down(true));
                c.put(new UnitFrameComponent(c.place(124, 34, 108, 22), "Kai").skin(SiteScenes.skin("Kai")).tag("7")
                        .bar(0, 1F).bar(1, 1F).offline(true));
                return card(id, t, c);
            }
            case "tipcard/perks": {
                Card c = new Card(t, 284, 54);
                c.put(new TipCardComponent(c.place(8, 8, 0, 0), perk("Miner", "iron_pickaxe", "Ores drop one more", true)));
                c.put(new TipCardComponent(c.place(138, 8, 0, 0), perk("Angler", "fishing_rod", "Bites come 20% sooner", false)));
                return card(id, t, c);
            }
            case "tipcard/recipe": {
                Card c = new Card(t, 136, 96);
                c.put(new TipCardComponent(c.place(8, 8, 0, 0),
                        Tip.card().title("Furnace").component(DemoTips.furnaceRecipe()).build()));
                return card(id, t, c);
            }
            case "playerlist/tab": {
                Card c = new Card(t, 200, 130);
                c.put(new LivePlayerList(c.place(8, 8, 0, 0)));
                return card(id, t, c);
            }
            case "editablelabel/name": {
                Card c = new Card(t, 184, 16 + 16 + EditableLabelComponent.ERROR_LINE + 4);
                c.put(new EditableLabelComponent(c.place(10, 8, 164, 16), "Survival with friends",
                        name -> name.isBlank() ? "A room needs a name" : null));
                return card(id, t, c);
            }
            case "notice/variants": {
                Card c = new Card(t, 224, 66);
                AlertComponent.Variant[] variants = AlertComponent.Variant.values();
                String[] texts = {"Two players joined", "Backup done", "Disk almost full", "Could not reach the server"};
                for (int i = 0; i < variants.length; i++) {
                    c.put(new NoticeComponent(c.place(10, 8 + i * 13, 204, NoticeComponent.HEIGHT)).show(variants[i], texts[i], 600_000));
                }
                return card(id, t, c);
            }
            case "labeledbuttonrow/rows": {
                Card c = new Card(t, 260, 84);
                String[][] rows = {{"Time", "Day", "Noon", "Night"}, {"Weather", "Clear", "Rain", "Thunder"},
                        {"Difficulty", "Easy", "Normal", "Hard"}};
                for (int i = 0; i < rows.length; i++) {
                    LabeledButtonRowComponent row = c.put(new LabeledButtonRowComponent(c.place(8, 8 + i * 24, 244, 0), rows[i][0])
                            .labelWidth(56));
                    for (int b = 1; b < rows[i].length; b++) {
                        row.add(rows[i][b], () -> { });
                    }
                }
                return card(id, t, c);
            }
            case "scene3d/globe": {
                Card c = new Card(t, 184, 144);
                c.put(globe(c.place(8, 8, 168, 128), null));
                return card(id, t, c);
            }
            case "button/confirm": {
                Card c = new Card(t, 236, 36);
                c.put(new ButtonComponent(c.place(8, 8, 110, 20), "Delete world", () -> { })
                        .role(ButtonComponent.Role.DESTRUCTIVE).clickToConfirm("Sure?", 3000));
                c.put(new ButtonComponent(c.place(124, 8, 104, 20), "Open map", () -> { }).shortcut("M"));
                return card(id, t, c);
            }
            case "toggle/caption": {
                Card c = new Card(t, 220, 8 + 2 * (ToggleComponent.CAPTION_HEIGHT + 4) + 4);
                c.put(new ToggleComponent(c.place(8, 8, 204, ToggleComponent.CAPTION_HEIGHT), "Allow spectators", true, v -> { })
                        .caption("Players outside the round can watch"));
                c.put(new ToggleComponent(c.place(8, 12 + ToggleComponent.CAPTION_HEIGHT, 204, ToggleComponent.CAPTION_HEIGHT),
                        "Late join", false, v -> { }).caption("New players wait for the next round"));
                return card(id, t, c);
            }
            case "settings/sections":
                return new Stage(id, t, SettingsPanel.WIDTH + 2 * PAD, SettingsPanel.HEIGHT + 2 * PAD, 0, 0, -100, -100, 6)
                        .panel(sections(t));
            case "settings/rows":
                return new Stage(id, t, SettingsPanel.WIDTH + 2 * PAD, SettingsPanel.HEIGHT + 2 * PAD, 0, 0, -100, -100, 6)
                        .panel(rows(t));
            case "pages/stack":
                return pages(id, t);
            case "progress/segments": {
                Card c = new Card(t, 184, 68);
                c.put(new ProgressComponent(c.place(10, 10, 164, 8)).segments(5).fraction(0.6F));
                c.put(new ProgressComponent(c.place(10, 26, 164, 6)).segments(12, 1).fraction(0.75F));
                ProgressComponent cells = c.put(new ProgressComponent(c.place(10, 42, 100, 14)).segments(4, 3).fraction(0.25F));
                int[] filled = {1};
                c.put(new ButtonComponent(c.place(118, 40, 56, 18), "Next", () -> {
                    filled[0] = (filled[0] + 1) % 5;
                    cells.fraction(filled[0] / 4F);
                }));
                return card(id, t, c);
            }
            case "button/cooldown": {
                Card c = new Card(t, 236, 36);
                c.put(new Cooling(c.place(8, 8, 110, 20), "Fireball", 60));
                c.put(new Cooling(c.place(124, 8, 104, 20), "Dash", 30));
                return card(id, t, c);
            }
            case "hud/panel": {
                Card c = new Card(t, 300, 120);
                HudLayer layer = new HudLayer().themes(any -> t);
                layer.add(new HudPanel("minuit", "demo/arena", HudAnchor.TOP_LEFT, 3).title("Arena")
                        .head(SiteScenes.skin("Alex")).tint(0xFFC0443C)
                        .line(0, "Wave 3 of 5").line(1, "12 players left").line(2, "A very long status line that must be cut"));
                layer.add(new HudPanel("minuit", "demo/plain", HudAnchor.BOTTOM_RIGHT, 1).title("Plain")
                        .line(0, "No head, no tint"));
                c.put(new HudView(c.place(0, 0, 300, 120), layer));
                return card(id, t, c);
            }
            case "tooltip/kit": {
                Card c = new Card(t, 236, 78);
                c.put(new ButtonComponent(c.place(8, 8, 106, 20), "Stats", () -> { }).tooltip(statsTip()));
                c.put(new ButtonComponent(c.place(122, 8, 106, 20), "Header", () -> { }).tooltip(headerTip()));
                c.put(new ButtonComponent(c.place(8, 30, 106, 20), "Shift for more", () -> { }).tooltip(heldTip()));
                c.put(new ButtonComponent(c.place(122, 30, 106, 20), "Epic ring", () -> { }).tooltip(rareTip()));
                c.put(new SlotComponent(c.place(8, 54, 18, 18)).item(ItemView.of("minecraft:diamond_sword"))
                        .tooltip(relicTip()));
                return card(id, t, c);
            }
            case "effects/lift": {
                Card c = new Card(t, 236, 110);
                c.put(new CardComponent(c.place(8, 8, 140, 40)).title("Hover me").text("It rises two pixels."));
                c.put(new ButtonComponent(c.place(156, 8, 72, 20), "Lifts", () -> { })).effect(On.HOVER, Effects.lift(1));
                c.put(new SlotComponent(c.place(156, 30, 18, 18)).item(ItemView.of("minecraft:sand", 3)))
                        .effect(On.HOVER, Effects.lift(1));
                ScrollComponent scroll = c.put(new ScrollComponent(c.place(8, 56, 220, 46)));
                scroll.add(new ButtonComponent(c.place(12, 60, 196, 18), "Lifted at the top", () -> { }))
                        .effect(On.HOVER, Effects.lift(2));
                scroll.add(new ButtonComponent(c.place(12, 82, 196, 18), "Below", () -> { }));
                scroll.add(new ButtonComponent(c.place(12, 104, 196, 18), "Further down", () -> { }));
                return card(id, t, c);
            }
            case "effects/cells": {
                Card c = new Card(t, 236, 120);
                c.put(new GridComponent<String>(c.place(8, 8, 220, 0), 3, 22, 4, 4,
                        List.of("Lake", "Ridge", "Dune", "Mesa", "Fjord", "Delta"), (d, th, item, cell, hov, sel) -> {
                            th.frame().panel(d, th.palette(), cell.x(), cell.y(), cell.w(), cell.h());
                            d.text(item, cell.x() + 6, cell.y() + (cell.h() - 8) / 2, th.palette().text());
                        }, (String x) -> { })).cellEffect(On.HOVER, Effects.lift(1));
                ListComponent<String> rows = c.put(new ListComponent<String>(c.place(8, 62, 150, 52), 16,
                        (d, th, item, row, hov, sel) -> d.text(item, row.x() + 4, row.y() + 4, th.palette().text()),
                        (String x) -> { }));
                rows.setItems(List.of("Lake", "Ridge", "Dune"));
                rows.cellEffect(On.HOVER, Effects.tint(0.5F));
                TextComponent note = c.put(new TextComponent(c.place(164, 86, 64, 16), "Hello"));
                note.plate(Palette.Role.ACCENT);
                note.effect(On.APPEAR, Effects.fade().ms(300)).effect(On.DISAPPEAR, Effects.fade().ms(300));
                c.put(new ButtonComponent(c.place(164, 62, 64, 20), "Toggle", () -> {
                    if (note.visible()) {
                        note.disappear();
                    } else {
                        note.appear();
                    }
                }));
                return card(id, t, c);
            }
            case "effects/fade": {
                Card c = new Card(t, 252, 124);
                int[] lengths = {90, 150, 300};
                List<BaseComponent> faders = new ArrayList<>();
                for (int i = 0; i < lengths.length; i++) {
                    int x = 8 + i * 80;
                    int ms = lengths[i];
                    c.put(new TextComponent(c.place(x, 8, 72, 14), ms + " ms")).align(TextComponent.Align.CENTER);
                    TextComponent note = c.put(new TextComponent(c.place(x, 28, 72, 16), "Hello"));
                    note.plate(Palette.Role.ACCENT);
                    note.effect(On.APPEAR, Effects.fade().ms(ms)).effect(On.DISAPPEAR, Effects.fade().ms(ms));
                    CardComponent popup = c.put(new CardComponent(c.place(x, 52, 72, 44)).title("Popup").text("Fades"));
                    popup.effect(On.APPEAR, Effects.fade().ms(ms)).effect(On.DISAPPEAR, Effects.fade().ms(ms));
                    faders.add(note);
                    faders.add(popup);
                }
                c.put(new ButtonComponent(c.place(8, 102, 236, 18), "Fade all", () -> {
                    boolean shown = faders.get(0).visible();
                    for (BaseComponent f : faders) {
                        if (shown) {
                            f.disappear();
                        } else {
                            f.appear();
                        }
                    }
                }));
                return card(id, t, c);
            }
            case "overlays/menus": {
                Card c = new Card(t, 236, 150);
                Box area = c.place(0, 0, 236, 150);
                MenubarComponent bar = c.put(new MenubarComponent(c.place(8, 8, 220, 14), c)
                        .menu("File", Item.action("Open", () -> { }).icon(Icon.FOLDER),
                                Item.submenu("Recent", Item.action("Survival", () -> { }), Item.action("Creative", () -> { })),
                                Item.separator(), Item.action("Quit", () -> { }).icon(Icon.EXIT))
                        .menu("View", Item.check("Grid", true, on -> { }), Item.check("Sidebar", false, on -> { })));
                BreadcrumbComponent path = c.put(new BreadcrumbComponent(c.place(8, 30, 110, 14), c, i -> { })
                        .crumbs("Worlds", "Survival", "Backups", "Today", "Morning", "Chunk 12"));
                Box thinAt = c.place(8, 54, 100, 18);
                Box roomyAt = c.place(128, 54, 100, 18);
                ContextMenuComponent[] menus = new ContextMenuComponent[2];
                c.put(new ButtonComponent(thinAt, "Open menu", () -> menus[0].openBelow(thinAt)));
                c.put(new ButtonComponent(roomyAt, "Open roomy menu", () -> menus[1].openBelow(roomyAt)));
                menus[0] = c.put(new ContextMenuComponent(area, c)
                        .items(Item.check("Grid", true, on -> { }), Item.action("Rename", () -> { }),
                                Item.submenu("Sort", Item.action("Name", () -> { }), Item.action("Date", () -> { })))
                        .on(area));
                menus[1] = c.put(new ContextMenuComponent(area, c).iconSize(16)
                        .items(Item.check("Grid", true, on -> { }).icon(Icon.LIST),
                                Item.submenu("Sort", Item.action("Name", () -> { })).icon(Icon.SORT)));
                c.put(path.menu());
                c.put(new MenuComponent(c.place(8, 100, 20, 18), c)
                        .items(Item.action("Open", () -> { }).icon(Icon.FOLDER),
                                Item.separator(),
                                Item.check("Grid", true, on -> { }),
                                Item.action("Quit", () -> { }).icon(Icon.EXIT)));
                c.put(new TextComponent(c.place(34, 104, 190, 12), "Menu button"));
                return card(id, t, c);
            }
            case "effects/more": {
                Card c = new Card(t, 236, 132);
                c.put(new ButtonComponent(c.place(8, 10, 70, 20), "Outline", () -> { })).effect(On.HOVER, Effects.outline(1));
                c.put(new ButtonComponent(c.place(86, 10, 70, 20), "Accent", () -> { }))
                        .effect(On.HOVER, Effects.outline(2).color(Palette.Role.ACCENT));
                c.put(new ButtonComponent(c.place(164, 10, 64, 20), "Glow", () -> { })).effect(On.HOVER, Effects.glow(2));
                c.put(new CardComponent(c.place(8, 42, 100, 40)).title("Grow").text("On hover"))
                        .effect(On.HOVER, Effects.grow(2));
                TextComponent target = c.put(new TextComponent(c.place(8, 100, 220, 20), "Target"));
                target.plate(Palette.Role.ACCENT);
                c.put(new ButtonComponent(c.place(120, 42, 52, 20), "Shake", () -> target.fire(Effects.shake(2))));
                c.put(new ButtonComponent(c.place(176, 42, 52, 20), "Pulse", () -> target.fire(Effects.pulse(4))));
                c.put(new ButtonComponent(c.place(120, 66, 108, 20), "Glow once",
                        () -> target.fire(Effects.glow(3).ms(180))));
                return card(id, t, c);
            }
            case "textstyle/paragraphs": {
                TextStyle d = TextStyle.DEFAULT;
                Card c = new Card(t, 238, 150);
                c.put(new RichTextComponent(c.place(8, 8, 222, 28), RIVER).style(d.withAlign(TextStyle.Align.JUSTIFY)));
                c.put(new RichTextComponent(c.place(8, 40, 222, 32),
                        "The river bends twice before the village.\nThe old mill still turns at night.")
                        .style(d.withAlign(TextStyle.Align.CENTER).withParagraphSpacing(6)));
                c.put(new RichTextComponent(c.place(8, 76, 222, 18), RIVER).style(d.withMaxLines(2)));
                c.put(new CardComponent(c.place(8, 100, 222, 42)).text("5 a day and 30 a month instead of 2 and 5."));
                return card(id, t, c);
            }
            case "particles/ambient": {
                Card c = new Card(t, 184, 84);
                SlotComponent gem = c.put(new SlotComponent(c.place(20, 33, 18, 18)).item(ItemView.of("minecraft:diamond")));
                c.put(FloatingParticlesComponent.over(gem).every(350).seed(11L));
                c.put(new FloatingParticlesComponent(c.place(60, 8, 116, 68),
                        AtlasIcon.whole("minecraft:textures/particle/heart.png", 8)).count(6).lifeMs(1400).seed(7L).every(250));
                return card(id, t, c);
            }
            case "stepper/clamp": {
                Card c = new Card(t, 200, 56);
                StepperComponent stepper = c.put(new StepperComponent(c.place(8, 8, 90, 18), 0, 5, 5,
                        v -> ScreenScenes.log("stepper change " + v)) {
                    @Override
                    public boolean mouseClicked(double mx, double my, int button) {
                        boolean used = super.mouseClicked(mx, my, button);
                        if (used) {
                            ScreenScenes.log("stepper value " + value());
                        }
                        return used;
                    }
                });
                c.put(new ButtonComponent(c.place(106, 8, 86, 18), "Set 99", () -> {
                    stepper.value(99);
                    ScreenScenes.log("stepper set 99 -> " + stepper.value());
                }));
                c.put(new ButtonComponent(c.place(106, 30, 86, 18), "Set -7", () -> {
                    stepper.value(-7);
                    ScreenScenes.log("stepper set -7 -> " + stepper.value());
                }));
                return card(id, t, c);
            }
            case "rangeslider/clamp": {
                Card c = new Card(t, 220, 60);
                RangeSliderComponent range = c.put(new RangeSliderComponent(c.place(8, 8, 204, 20), 0, 100, 20, 80, null)
                        .minGap(10).onCommit((lo, hi) -> ScreenScenes.log("range commit " + lo + " " + hi)));
                c.put(new ButtonComponent(c.place(8, 34, 120, 18), "Set -50 to 500", () -> {
                    range.set(-50, 500);
                    ScreenScenes.log("range set -50 500 -> " + range.low() + " " + range.high());
                }));
                return card(id, t, c);
            }
            case "effects/appear": {
                Card c = new Card(t, 200, 56);
                TextComponent note = c.put(new TextComponent(c.place(8, 8, 184, 16), "Here again") {
                    @Override
                    public BaseComponent visible(boolean shown) {
                        boolean was = visible();
                        super.visible(shown);
                        if (shown && !was) {
                            ScreenScenes.log("appear fade");
                        }
                        return this;
                    }
                });
                note.plate(Palette.Role.ACCENT);
                note.effect(On.APPEAR, Effects.fade().ms(300)).effect(On.DISAPPEAR, Effects.fade().ms(300));
                c.put(new ButtonComponent(c.place(8, 30, 88, 18), "Hide", () -> note.visible(false)));
                c.put(new ButtonComponent(c.place(104, 30, 88, 18), "Show", () -> note.visible(true)));
                return card(id, t, c);
            }
            case "hud/counter": {
                Card c = new Card(t, 200, 84);
                HudLayer layer = new HudLayer().themes(any -> t);
                HudCounter counter = new HudCounter("minuit", "demo/emeralds", HudAnchor.TOP_LEFT, "minecraft:emerald")
                        .count(3).max(10);
                layer.add(counter);
                c.put(new HudView(c.place(0, 0, 200, 56), layer));
                c.put(new ButtonComponent(c.place(8, 60, 88, 18), "Add one", () -> {
                    counter.count(counter.count() + 1);
                    ScreenScenes.log("counter " + counter.count());
                }));
                return card(id, t, c);
            }
            case "settings/file": {
                Card c = new Card(t, 220, 56);
                TextComponent shown = c.put(new TextComponent(c.place(8, 8, 204, 14), "Not saved yet"));
                int[] round = {0};
                c.put(new ButtonComponent(c.place(8, 30, 204, 18), "Save, then reload", () -> {
                    round[0]++;
                    SettingsModel saved = new SettingsModel();
                    setting(saved, "fog", round[0] % 2 == 0);
                    setting(saved, "volume", 10 * round[0]);
                    setting(saved, "name", "Steve " + round[0]);
                    HostState.settings().save("minuit-showcase", saved);
                    ScreenScenes.log("settings saved " + values(saved));
                    SettingsModel loaded = new SettingsModel();
                    setting(loaded, "fog", true);
                    setting(loaded, "volume", 0);
                    setting(loaded, "name", "");
                    HostState.settings().load("minuit-showcase", loaded);
                    ScreenScenes.log("settings loaded " + values(loaded));
                    shown.text(values(loaded));
                }));
                return card(id, t, c);
            }
            case "questbook/tabs": {
                Card c = new Card(t, 320, 150);
                Quest raid = new Quest("Raid the bastion").category("Nether").tag("Lv 32").giver("Piglin brute")
                        .lore("Gold piles high behind the bridges. Wear gold, bring fire resistance, and leave before the brutes wake.")
                        .goal("Brew fire resistance", 3, 3).goal("Cross the lava bridge", 1, 1)
                        .goal("Loot the treasure room", 2, 4).hint("Chests sit under the gold blocks")
                        .goal("Break the gold blocks", 18, 40).goal("Defeat piglin brutes", 1, 5).goal("Return to the portal", 0, 1)
                        .reward(ItemView.of("minecraft:netherite_scrap", 2)).reward(ItemView.of("minecraft:golden_apple", 3));
                List<Quest> quests = List.of(raid,
                        new Quest("Light the beacon").category("Main story").tag("Lv 8").status(Quest.Status.DONE),
                        new Quest("Protect the iron farm").category("Village").tag("Lv 6").status(Quest.Status.FAILED));
                Box at = c.place(6, 6, 308, 138);
                int split = at.x() + at.w() / 2;
                QuestBookComponent book = c.put(new QuestBookComponent(at, quests) {
                    @Override
                    public boolean mouseClicked(double mx, double my, int button) {
                        Quest.Status before = status();
                        boolean used = super.mouseClicked(mx, my, button);
                        if (status() != before) {
                            ScreenScenes.log("quest tab " + status());
                        }
                        return used;
                    }

                    @Override
                    public boolean mouseScrolled(double mx, double my, double amount) {
                        boolean used = super.mouseScrolled(mx, my, amount);
                        if (used && mx > split) {
                            ScreenScenes.log("quest page scrolled");
                        }
                        return used;
                    }
                });
                book.show(raid);
                return card(id, t, c);
            }
            default:
                return null;
        }
    }

    private static String values(SettingsModel m) {
        StringBuilder out = new StringBuilder();
        for (Setting<?> s : m.settings()) {
            out.append(out.length() == 0 ? "" : " ").append(s.id()).append('=').append(s.get());
        }
        return out.toString();
    }

    private static <T> Setting<T> setting(SettingsModel m, String id, T initial) {
        Object[] value = {initial};
        @SuppressWarnings("unchecked")
        Setting<T> s = Setting.of(id, initial, () -> (T) value[0], v -> value[0] = v);
        return m.add(s);
    }

    private static SettingsPanel rows(Theme t) {
        SettingsModel m = new SettingsModel();
        Setting<Integer> stars = setting(m, "stars", 0);
        Setting<Integer> shading = setting(m, "shading", 1);
        Setting<Integer> relief = setting(m, "relief", 3);
        Setting<Integer> mist = setting(m, "mist", 4);
        Setting<Integer> density = setting(m, "density", 40);
        Setting<Boolean> fog = setting(m, "fog", false);
        Setting<Boolean> report = setting(m, "report", true);
        m.begin();
        return new SettingsPanel(t, McScenes.words, PAD, PAD, m, "World options", () -> { }, null)
                .rail(true)
                .density(SettingsPanel.Density.COMFORTABLE)
                .tab("world", Icon.CHIP, "World")
                .columns(2, 0)
                .choice(stars, "One line row", null, "Auto", "0", "1", "2", "3", "4", "5").oneLine()
                .choice(shading, "Stacked row", "The control sits under the text", "Flat", "Smooth", "Fancy").stacked()
                .choice(relief, "Spans columns on a full-screen page", "One column here: looks like its neighbours", "Auto", "Off", "1", "2", "3")
                .spanColumns()
                .choice(mist, "Choice with stops", "Click a cell to pick it", "Clear", "Light", "Haze", "Thick", "Dense")
                .slider(density, "Greyed until Fog is on", "Fog thickness", 0, 100, 10, null)
                .enabledWhen(fog::get)
                .toggle(fog, "Fog", "Turns the row above on")
                .toggle(report, "Live description", "Placeholder")
                .descriptionFrom(() -> fog.get()
                        ? "Fog is on: it hides the edge of the world and thickens with distance, so no seam shows"
                        + " between the loaded chunks and the sky"
                        : "Fog is off");
    }

    private static SettingsPanel sections(Theme t) {
        SettingsModel m = new SettingsModel();
        Setting<Boolean> caves = setting(m, "caves", true);
        Setting<Integer> height = setting(m, "height", 256);
        Setting<Integer> look = setting(m, "look", 0);
        Setting<Integer> stars = setting(m, "stars", 0);
        Setting<Boolean> waves = setting(m, "waves", true);
        Setting<Integer> level = setting(m, "level", 63);
        Setting<Integer> distance = setting(m, "distance", 12);
        Setting<Boolean> shadows = setting(m, "shadows", false);
        m.begin();
        return new SettingsPanel(t, McScenes.words, PAD, PAD, m, "World options", () -> { }, null)
                .footer("minuit 3.0.0")
                .tab("world", Icon.CHIP, "World")
                .section("terrain", "Terrain")
                .toggle(caves, "Caves", "Carves caves under the surface")
                .details("Caves cut through every layer down to bedrock. Without them the world is solid and "
                        + "generates faster.")
                .slider(height, "Height", "The highest block", 128, 384, 16, null)
                .section("sky", "Sky")
                .choice(look, "Sky look", "Auto follows the time of day", "Auto", "Light", "Dark")
                .marked(() -> 2)
                .dropdown(stars, "Stars", "How many stars show", List.of("Auto", "Few", "Many"))
                .section("water", "Water")
                .toggle(waves, "Waves", "Moves the surface of the sea")
                .slider(level, "Sea level", null, 32, 96, 1, null)
                .section("performance", "Performance")
                .status("Chunks loaded", "Counted on the last frame", () -> "1,024 of 1,089")
                .slider(distance, "View distance", "In chunks", 2, 32, 1, null)
                .toggle(shadows, "Soft shadows", "Costs a few frames")
                .railSections(true)
                .aboveRows(14, box -> new ToggleComponent(box, "World generation on", true, on -> { }));
    }

    private static final List<String> ENTITIES = List.of("Piglin", "Pig", "Pillager", "Phantom", "Parrot", "Panda",
            "Creeper", "Zombie");

    private static Stage pages(String id, Theme t) {
        Card c = new Card(t, 160, 152);
        PageStackComponent pages = c.put(new PageStackComponent(c.place(8, 8, 144, 114)));
        pages.add("spawn", new TextComponent(c.place(8, 8, 144, 16), "Entity to spawn:").plate(Palette.Role.ACCENT));
        TextFieldComponent entity = pages.add("spawn", new TextFieldComponent(c.place(8, 28, 144, 18), "Piglin", v -> { })
                .placeholder("Entity").completions(() -> ENTITIES));
        pages.add("spawn", new ButtonComponent(c.place(8, 50, 60, 16), "List", () -> pages.show("list")).icon(Icon.CARET));
        pages.add("spawn", new SliderComponent(c.place(8, 72, 144, 14 + SliderComponent.ABOVE), 1, 64, 1, v -> { })
                .label(v -> "Amount: " + v).labelAbove(true));
        pages.add("list", new TextComponent(c.place(8, 8, 144, 16), "Pick an entity").plate(Palette.Role.ACCENT));
        for (int i = 0; i < 4; i++) {
            String who = ENTITIES.get(i);
            pages.add("list", new ButtonComponent(c.place(8, 28 + i * 19, 144, 17), who, () -> {
                entity.setText(who);
                pages.back();
            }));
        }
        pages.add("settings", new TextComponent(c.place(8, 8, 144, 16), "Settings").plate(Palette.Role.ACCENT));
        pages.add("settings", new SliderComponent(c.place(8, 30, 144, 14 + SliderComponent.ABOVE), 0, 100, 80, v -> { })
                .step(5).label(v -> "Brightness: " + v + "%").labelAbove(true));
        c.put(new ButtonComponent(c.place(49, 128, 18, 18), "", pages::back).role(ButtonComponent.Role.SECONDARY).icon(Icon.PREV));
        c.put(new ButtonComponent(c.place(71, 128, 18, 18), "", pages::home).role(ButtonComponent.Role.SECONDARY).icon(Icon.DOT));
        c.put(new ButtonComponent(c.place(93, 128, 18, 18), "", () -> pages.show("settings"))
                .role(ButtonComponent.Role.SECONDARY).icon(Icon.NEXT));
        return card(id, t, c);
    }

    private static final class Cooling extends ButtonComponent {
        private final long totalMs;
        private long startedAt = -1;

        Cooling(Box box, String label, int ticks) {
            this(box, label, ticks, new Runnable[1]);
        }

        private Cooling(Box box, String label, int ticks, Runnable[] start) {
            super(box, label, () -> start[0].run());
            this.totalMs = ticks * 50L;
            start[0] = () -> {
                this.startedAt = BaseComponent.clock().getAsLong();
                cooldown(1F);
                disabled(true);
            };
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            if (this.startedAt >= 0) {
                long left = this.totalMs - (BaseComponent.clock().getAsLong() - this.startedAt);
                if (left <= 0) {
                    this.startedAt = -1;
                    cooldown(0F);
                    disabled(false);
                } else {
                    cooldown(left / (float) this.totalMs);
                }
            }
            super.render(d, theme, mx, my, hovered);
        }
    }


    private static final class HudView extends BaseComponent {
        private final HudLayer layer;
        private final VanillaHud hud = new VanillaHud();

        HudView(Box box, HudLayer layer) {
            super(box);
            this.layer = layer;
            this.hud.guiWidth(box.w());
            this.hud.guiHeight(box.h());
            this.hud.statusBars(false);
            this.hud.contextualBar(false);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            d.push(this.x, this.y, 1F);
            try {
                this.layer.render(d, this.hud, 0F);
            } finally {
                d.pop();
            }
        }
    }

    private static final String RIVER = "The river bends twice before the village, where the old mill still turns at "
            + "night and the baker.";

    private static Tip statsTip() {
        Currency gold = Currency.of("Gold", ItemView.of("minecraft:gold_nugget"));
        return Tip.card().title("Ember Blade")
                .stat(TipStat.of("Attack", "+7"))
                .stat(TipStat.of("Speed", "-20").icon(Icon.ARROW_UP.glyph16()))
                .stat(TipStat.of("Class", "Warrior").plain().mark(true))
                .stat(TipStat.of("Level", "20").plain().mark(false))
                .money("Sells for", gold, 1250)
                .line(Span.of("Sharpness ", Palette.Role.TEXT), Span.level("III", 3, 5))
                .tags(Span.chip("Sword", Palette.Role.LINK), Span.chip("Fire", Palette.Role.BAD))
                .build();
    }

    private static Tip headerTip() {
        return Tip.card().iconFramed(Icon.FLAME.glyph16()).title("Ember Blade").subtitle("Sword").badge("NEW")
                .badgeFill(Palette.Role.GOOD)
                .line(Span.of("Forged in the Nether", Palette.Role.TEXT_SOFT))
                .build();
    }

    private static Tip heldTip() {
        return Tip.card().title("Ember Blade")
                .stat(TipStat.of("Attack", "+7"))
                .held()
                .line(Span.of("Sets the target on fire for 4 seconds.", Palette.Role.TEXT_SOFT))
                .build();
    }

    private static Tip rareTip() {
        return Tip.card().title("Epic Ring").frame(TipFrame.rarity(Rarity.EPIC).shine(true))
                .line(Span.of("A band of old silver", Palette.Role.TEXT_SOFT))
                .build();
    }

    private static Tip relicTip() {
        return Tip.card().title("Relic Blade")
                .frame(TipFrame.rarity(Rarity.EPIC).looks(Tip.Decor.BORDER, Tip.Decor.CORNERS, Tip.Decor.BAND)
                        .shine(true))
                .cornerMark("R")
                .line(Span.of("Found in a stronghold", Palette.Role.TEXT_SOFT))
                .item(ItemView.of("minecraft:diamond_sword"))
                .held()
                .line(Span.of("Forged by the stronghold smiths.", Palette.Role.TEXT_SOFT))
                .line(Span.of("Deals extra damage to zombies.", Palette.Role.TEXT_SOFT))
                .build();
    }

    private static final class LivePlayerList extends TipCardComponent {
        LivePlayerList(Box box) {
            super(box, null);
        }

        private static Tip build() {
            PlayerListPart players = new PlayerListPart(ClientPlayers::listed)
                    .stat(IconArt.item("minecraft:bone"), 0xFF5555, p -> 0)
                    .ping();
            List<Span> info = new ArrayList<>();
            info.add(Span.of(players.count() + " online", Palette.Role.TEXT_SOFT));
            if (ClientPlayers.self() != null) {
                info.add(Span.of(" · " + ClientPlayers.self().latency() + " ms", Palette.Role.TEXT_SOFT));
            }
            return Tip.card().center()
                    .line(Span.of("Players", Palette.Role.TEXT).bold())
                    .line(info.toArray(new Span[0]))
                    .rule(Tip.RuleStyle.ORNAMENT)
                    .part(players)
                    .rule(Tip.RuleStyle.ORNAMENT)
                    .build();
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Tip next = build();
            if (!next.equals(tip())) {
                tip(next);
            }
            super.render(d, theme, mx, my, hovered);
        }
    }

    private static Tip perk(String name, String item, String effect, boolean owned) {
        Tip.Builder b = Tip.card().title(name).line(ItemView.of("minecraft:" + item), Span.of(effect, Palette.Role.TEXT));
        b.line(owned ? Span.chip("OWNED", Palette.Role.GOOD) : Span.of("Costs 3 skill points", Palette.Role.TEXT_SOFT));
        return b.build();
    }

    public static int[] planet(int w, int h) {
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            double lat = 90 - (y + 0.5) * 180D / h;
            for (int x = 0; x < w; x++) {
                double u = x * 8D / w;
                double v = y * 4D / h;
                double n = 0.6 * noise(u, v, 8) + 0.3 * noise(u * 2, v * 2, 16) + 0.1 * noise(u * 4, v * 4, 32);
                int argb;
                if (Math.abs(lat) > 72 + n * 10) {
                    argb = 0xFFEAF2F6;
                } else if (n < 0.52) {
                    argb = n < 0.42 ? 0xFF1E4D8C : 0xFF2F6BB0;
                } else if (Math.abs(lat) < 28 && n > 0.66) {
                    argb = 0xFFD8C27A;
                } else {
                    argb = n > 0.72 ? 0xFF3E7A2E : 0xFF5E9E3A;
                }
                out[y * w + x] = argb;
            }
        }
        return out;
    }

    private static double noise(double u, double v, int period) {
        int x0 = (int) Math.floor(u);
        int y0 = (int) Math.floor(v);
        double fx = u - x0;
        double fy = v - y0;
        double sx = fx * fx * (3 - 2 * fx);
        double sy = fy * fy * (3 - 2 * fy);
        double a = hash(Math.floorMod(x0, period), y0);
        double b = hash(Math.floorMod(x0 + 1, period), y0);
        double c = hash(Math.floorMod(x0, period), y0 + 1);
        double d = hash(Math.floorMod(x0 + 1, period), y0 + 1);
        return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy;
    }

    private static double hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65535D;
    }

    public static Scene3DComponent globe(Box box, Consumer<Hit3D> onPick) {
        Mesh3D world = new Mesh3D()
                .texture(planet(128, 64), 128, 64)
                .texturedSphere(0, 0, 0, 1)
                .circle(0, 0, 0, 1.6F, 0.2F, 1, 0, 96, Mesh3D.series(0))
                .marker(0, 0, 0, 1, 48.8F, 2.3F, 3, Mesh3D.tone(Mesh3D.Tone.ACCENT));
        Scene3DComponent scene = new Scene3DComponent(box).mesh(world).sun(1, 0.4F, 0.8F, 0.12F).distance(4).texturePicture(true);
        if (onPick != null) {
            scene.onClick(onPick);
        }
        return scene;
    }
}
