import dev.dryaides.minuit.widget.BadgeComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.CardComponent;
import dev.dryaides.minuit.widget.ChecklistComponent;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.widget.DialogueComponent;
import dev.dryaides.minuit.widget.DividerComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PagerComponent;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.PartyListComponent;
import dev.dryaides.minuit.widget.ProgressComponent;
import dev.dryaides.minuit.widget.Rarity;
import dev.dryaides.minuit.widget.RewardStripComponent;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.SlotGridComponent;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.SurfaceSide;
import dev.dryaides.minuit.widget.TabsComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipCardComponent;
import dev.dryaides.minuit.widget.TreeComponent;
import dev.dryaides.minuit.widget.UnitFrameComponent;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.internal.showcase.McScenes;
import dev.dryaides.minuit.internal.showcase.SiteScenes;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Scene;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The first parts of the RPG kit, one scene each, and the quest book mockup rebuilt from
 * real components, in the mockup's three looks (vanilla light, bedrock light, slate teal dark).
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" RpgBench build/testbench-shots/rpg
 * </pre>
 * Run from the repository root, compiled with the other benches (add testbench/RpgBench.java to run.sh's javac).
 *
 * <p>Shots, per look: questbook, questbook-tip (the tip of the sword in the reward strip), checklist,
 * checklist-tip (a cut label), reward, reward-tip (the "+N" of hidden items), dialogue-reveal (letters coming in),
 * dialogue-more (a whole page with the continue mark), dialogue-choices (the answers, the first hovered),
 * dialogue-tip (a disabled answer's reason), cards (pass reward cards: claimed, ready and hovered, locked),
 * detail (an item's tip card held in place), party (the second frame hovered), rarity (slot frames common to
 * legendary, a large slot, an own colour, an inactive slot, a grid, the epic slot hovered), trail (bars 650 ms and
 * 150 ms after a hit), dialogue-tail (a tail down with the speaker right, a tail up), tabs-keys (icon tabs with key
 * caps, one disabled), partylist (a column under a header, the second selected, the third hovered; a grid of two).
 */
public final class RpgBench {

    private static final String[] LOOKS = {"vanilla/vanilla/light", "bedrock/bedrock/light", "slate/teal/dark"};
    private static final int BOOK_W = 376;
    private static final int BOOK_H = 240;
    private static final int CANVAS_W = 480;
    private static final int CANVAS_H = 270;
    /** The canvas SiteScenes centres its 300 by 180 scenes on. */
    private static final int SCENE_W = 427;
    private static final int SCENE_H = 240;

    private static long now = 100_000L;

    private RpgBench() {
    }

    public static void main(String[] args) throws java.io.IOException {
        File dir = new File(args.length > 0 ? args[0] : "build/testbench-shots/rpg");
        dir.mkdirs();
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), problems::add));
        dev.dryaides.minuit.widget.ItemLookup.plugIn(McScenes.LOOKUP);
        HostState.clock(() -> now);
        BenchDraw.McFont font = new BenchDraw.McFont();
        int shots = 0;
        for (String look : LOOKS) {
            String[] parts = look.split("/");
            ThemeFamily family = Themes.family(null, parts[0]);
            ThemeChoice.Variant variant = parts[2].equals("dark") ? ThemeChoice.Variant.DARK : ThemeChoice.Variant.LIGHT;
            Theme theme = new Theme(parts[0], family.chroma(parts[1]).palette(variant), family.frame());
            String name = parts[0] + "-" + parts[2];

            Book book = new Book(theme);
            shots += shot(font, book, CANVAS_W, CANVAS_H, -100, -100, new File(dir, "questbook-" + name + ".png"));
            Box sword = book.reward.box();
            // The first slot from the right of a 214 px strip holding two items: the sword sits 20 px left of the emerald.
            shots += shot(font, new Book(theme), CANVAS_W, CANVAS_H, sword.right() - 4 - 18 - 2 - 9, sword.y() + 12,
                    new File(dir, "questbook-tip-" + name + ".png"));

            shots += shot(font, checklistScene(theme), SCENE_W, SCENE_H, -100, -100, new File(dir, "checklist-" + name + ".png"));
            shots += shot(font, checklistScene(theme), SCENE_W, SCENE_H, sceneX(60), sceneY(124),
                    new File(dir, "checklist-tip-" + name + ".png"));
            shots += shot(font, rewardScene(theme), SCENE_W, SCENE_H, -100, -100, new File(dir, "reward-" + name + ".png"));
            Scene withMore = rewardScene(theme);
            shots += shot(font, withMore, SCENE_W, SCENE_H, sceneX(33), sceneY(96 + 12),
                    new File(dir, "reward-tip-" + name + ".png"));

            Scene reveal = dialogueScene(theme, 0);
            shots += shot(font, reveal, SCENE_W, SCENE_H, -100, -100, new File(dir, "dialogue-reveal-" + name + ".png"));
            shots += shot(font, dialogueScene(theme, 1), SCENE_W, SCENE_H, -100, -100, new File(dir, "dialogue-more-" + name + ".png"));
            shots += shot(font, dialogueScene(theme, 2), SCENE_W, SCENE_H, sceneX(60), sceneY(answerY(2)),
                    new File(dir, "dialogue-choices-" + name + ".png"));
            shots += shot(font, dialogueScene(theme, 2), SCENE_W, SCENE_H, sceneX(60), sceneY(answerY(1)),
                    new File(dir, "dialogue-tip-" + name + ".png"));

            shots += shot(font, cardsScene(theme), SCENE_W, SCENE_H, sceneX(150), sceneY(60), new File(dir, "cards-" + name + ".png"));
            shots += shot(font, detailScene(theme), SCENE_W, SCENE_H, -100, -100, new File(dir, "detail-" + name + ".png"));
            shots += shot(font, partyScene(theme), SCENE_W, SCENE_H, sceneX(60), sceneY(64), new File(dir, "party-" + name + ".png"));

            shots += shot(font, rarityScene(theme), SCENE_W, SCENE_H, sceneX(12 + 3 * 22 + 9), sceneY(28 + 9),
                    new File(dir, "rarity-" + name + ".png"));
            shots += trailShot(font, theme, new File(dir, "trail-" + name + ".png"));
            shots += shot(font, tailScene(theme), SCENE_W, SCENE_H, -100, -100, new File(dir, "dialogue-tail-" + name + ".png"));
            shots += shot(font, tabKeysScene(theme), SCENE_W, SCENE_H, -100, -100, new File(dir, "tabs-keys-" + name + ".png"));
            shots += shot(font, partyListScene(theme), SCENE_W, SCENE_H, sceneX(60), sceneY(28 + 13 + 2 * 24 + 11),
                    new File(dir, "partylist-" + name + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("OK " + shots + " shots in " + dir.getAbsolutePath());
    }

    private static int sceneX(int x) {
        return (SCENE_W - 300) / 2 + x;
    }

    private static int sceneY(int y) {
        return (SCENE_H - 180) / 2 + y;
    }

    /** Five frames 200 ms apart, past the tip delay, then one on an even 800 ms so a blinking mark shows. */
    private static int shot(BenchDraw.McFont font, PanelComponent panel, int w, int h, int mx, int my, File out) {
        BenchDraw.MockDraw d = null;
        for (int frame = 0; frame < 6; frame++) {
            now = frame < 5 ? now + 200 : (now / 800 + 1) * 800;
            d = new BenchDraw.MockDraw(font, w, h);
            d.backdrop();
            panel.draw(d, mx, my, 1F);
            panel.drawTooltip(d, mx, my);
        }
        d.save(out);
        return 1;
    }

    // --- the quest book ---------------------------------------------------------------------------

    /** A quest or a folder of quests in the book's tree. */
    record Quest(String name, String tag, Icon icon, Palette.Role role, boolean tracked, List<Quest> kids) {
        static Quest folder(String name, Quest... kids) {
            return new Quest(name, Integer.toString(kids.length), null, null, false, List.of(kids));
        }

        static Quest of(String name, String tag, Icon icon, Palette.Role role, boolean tracked) {
            return new Quest(name, tag, icon, role, tracked, List.of());
        }
    }

    /** The mockup's book, 376 by 240: state tabs, search and quest tree on the left, the chosen quest on the right. */
    static final class Book extends PanelComponent {
        private static final int LEFT_W = 150;
        private static final int RIGHT_X = 156;
        private static final int RIGHT_W = BOOK_W - RIGHT_X - 6;
        private static final String LORE = "Raids hit Ashford every night. The smith can forge swords for the guard, if someone brings him the iron.";

        private static final int LORE_Y = 73;
        private static final int LORE_PITCH = 9;
        private static final int RHYTHM = 4;

        final TreeComponent<Quest> tree;
        final ChecklistComponent goals;
        final RewardStripComponent reward;
        final BadgeComponent giver;
        final ButtonComponent hide;
        final ButtonComponent untrack;

        Book(Theme theme) {
            super(theme, SiteScenes.WORDS, (CANVAS_W - BOOK_W) / 2, 15);
            add(new ButtonComponent(at(new Box("close", BOOK_W - 18, 5, 13, 13)), "", () -> { }).icon(Icon.CLOSE)
                    .role(ButtonComponent.Role.SECONDARY).tooltip("Close"));
            add(new TabsComponent(at(new Box("states", 6, 21, 200, 14)), List.of("Active (12)", "Done (48)", "Hidden (3)"), 0, i -> { }));
            add(new TextFieldComponent(at(new Box("search", 7, 41, 124, 13)), "", s -> { }).placeholder("Search"));
            add(new ButtonComponent(at(new Box("filter", 134, 41, 13, 13)), "", () -> { }).icon(Icon.SETTINGS).tooltip("Filter"));

            Quest pact = Quest.of("The Iron Pact", "Lv 8", null, null, true);
            Quest main = Quest.folder("Main story", pact, Quest.of("Into the Deep", "Lv 12", Icon.WARN, Palette.Role.ACCENT, false));
            Quest village = Quest.folder("Village",
                    Quest.of("Baker's bread", "Plains", Icon.CHECK, Palette.Role.GOOD, false),
                    Quest.of("Mend the bell", "Plains", null, null, false),
                    Quest.of("Lost librarian", "Taiga", Icon.WARN, Palette.Role.ACCENT, false));
            Quest nether = Quest.folder("Nether", Quest.of("Blaze rods", "Fortress", null, null, true));
            Quest mining = Quest.folder("Mining", Quest.of("Deep iron", "Lv 10", null, null, false),
                    Quest.of("Copper run", "Lv 4", null, null, false), Quest.of("Gold vein", "Lv 14", null, null, false),
                    Quest.of("Diamond dig", "Lv 20", null, null, false));
            Quest daily = Quest.folder("Daily", Quest.of("Fish for the inn", "Daily", null, null, false),
                    Quest.of("Feed the herd", "Daily", null, null, false));
            tree = add(new TreeComponent<>(at(new Box("quests", 6, 57, LEFT_W - 6, BOOK_H - 57 - 4)),
                    List.of(main, village, nether, mining, daily), Quest::kids, Quest::name)
                    .icon(Quest::icon)
                    .iconRole(Quest::role)
                    .tag(Quest::tag)
                    .marked(Quest::tracked)
                    .guides(false));
            tree.expand(main);
            tree.expand(village);
            tree.expand(nether);
            tree.select(pact);

            add(new DividerComponent(at(new Box("ornament", RIGHT_X + RIGHT_W / 2 - 50, 49, 101, 7))).ornament(true));
            String[] steps = {"Find the smith", "Arm the guard", "Hold the gate", "Report to the mayor"};
            add(new PagerComponent(at(new Box("step", RIGHT_X, 58, RIGHT_W, 11)), () -> 1, () -> steps.length, i -> { })
                    .label(i -> "Step " + (i + 1) + "/" + steps.length + ": " + steps[i]));

            giver = add(new BadgeComponent(at(new Box("giver", RIGHT_X, 0, 0, BadgeComponent.HEIGHT)), "Smith villager")
                    .variant(BadgeComponent.Variant.SECONDARY).icon(ItemView.of("minecraft:villager_spawn_egg")));
            untrack = add(new ButtonComponent(at(new Box("untrack", RIGHT_X + RIGHT_W - 56, 0, 56, 13)), "Untrack", () -> { })
                    .role(ButtonComponent.Role.SECONDARY));
            hide = add(new ButtonComponent(at(new Box("hide", RIGHT_X + RIGHT_W - 56 - 3 - 44, 0, 44, 13)), "Hide", () -> { })
                    .role(ButtonComponent.Role.SECONDARY));
            goals = add(new ChecklistComponent(at(new Box("goals", RIGHT_X, 0, RIGHT_W, 0)),
                    List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots", "Bring them to the smith")));
            goals.state(0, ChecklistComponent.State.DONE);
            goals.progress(1, 5, 12).hint(1, "Iron shows in caves below y 60");

            reward = add(new RewardStripComponent(at(new Box("reward", RIGHT_X, BOOK_H - 6 - RewardStripComponent.HEIGHT, RIGHT_W,
                    RewardStripComponent.HEIGHT)))
                    .text("+250 XP", Palette.Role.GOOD)
                    .amount(Currency.of("Coins", null), 40)
                    .item(ItemView.of("minecraft:iron_sword"))
                    .item(ItemView.of("minecraft:emerald", 3)));
        }

        @Override
        public int width() {
            return BOOK_W;
        }

        @Override
        public int height() {
            return BOOK_H;
        }

        /**
         * The right column top to bottom with one 4 px rhythm: the lore wraps whole, then the giver and the buttons
         * on one row, the heading, the objectives. The reward strip keeps the bottom.
         */
        private int layout(Draw d) {
            int loreLines = d.wrapAll(LORE, RIGHT_W).size();
            int row = LORE_Y + loreLines * LORE_PITCH - 1 + RHYTHM;
            giver.y(top + row + 1);
            hide.y(top + row);
            untrack.y(top + row);
            int heading = row + 13 + RHYTHM;
            goals.y(top + heading + 8 + 2);
            return heading;
        }

        @Override
        protected void drawBackground(Draw d, int mx, int my) {
            Palette p = theme.palette();
            FrameStyle frame = theme.frame();
            int heading = layout(d);
            frame.panel(d, p, left, top, BOOK_W, BOOK_H);
            d.text("Quests", left + 7, top + 8, p.text());
            frame.section(d, p, left + 4, top + 38, LEFT_W, BOOK_H - 38 - 3);
            int rx = left + RIGHT_X;
            d.centered("The Iron Pact", rx + RIGHT_W / 2, top + 40, p.text());
            d.wrapped(LORE, rx, top + LORE_Y, RIGHT_W, 8, LORE_PITCH, p.textFaint());
            d.text("Objectives", rx, top + heading, p.textFaint());
        }
    }

    // --- part scenes ------------------------------------------------------------------------------

    static Scene checklistScene(Theme theme) {
        Scene s = new Scene(theme, "Checklist");
        ChecklistComponent quest = s.put(new ChecklistComponent(s.place(12, 28, 160, 0),
                List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots", "Bring them to the smith")));
        quest.state(0, ChecklistComponent.State.DONE);
        quest.progress(1, 5, 12).hint(1, "Iron shows in caves below y 60");
        quest.progress(2, 0, 12);

        ChecklistComponent tutorial = s.put(new ChecklistComponent(s.place(12, 100, 160, 0),
                List.of("Open the map", "Escape the burning village before dawn", "Craft a boat", "Sail to the island")))
                .onClick(i -> { });
        tutorial.state(0, ChecklistComponent.State.DONE);
        tutorial.state(1, ChecklistComponent.State.FAILED);
        tutorial.current(2);
        tutorial.hint(2, "Five planks of any wood");
        tutorial.disabled(3, true, "Craft a boat first");

        ChecklistComponent off = s.put(new ChecklistComponent(s.place(184, 28, 104, 0),
                List.of("Collect wool", "Dye it red")).active(false));
        off.progress(0, 3, 8);
        s.h = 100 + tutorial.h() + 10;
        return s;
    }

    static Scene rewardScene(Theme theme) {
        Scene s = new Scene(theme, "Reward strip");
        Currency coins = Currency.of("Coins", null);
        s.put(new RewardStripComponent(s.place(12, 28, 276, RewardStripComponent.HEIGHT))
                .text("+250 XP", Palette.Role.GOOD).amount(coins, 1250)
                .item(ItemView.of("minecraft:iron_sword")).item(ItemView.of("minecraft:emerald", 3)));
        s.put(new RewardStripComponent(s.place(12, 60, 276, RewardStripComponent.HEIGHT))
                .text("+250 XP", Palette.Role.GOOD).amount(coins, 1250)
                .item(ItemView.of("minecraft:iron_sword")).item(ItemView.of("minecraft:emerald", 3)).claimed(true));
        // 130 px with no label: 123 px of room holds five of the seven slots and a "+2" before them.
        s.put(new RewardStripComponent(s.place(12, 96, 130, RewardStripComponent.HEIGHT)).label("")
                .item(ItemView.of("minecraft:bread", 8)).item(ItemView.of("minecraft:diamond", 2))
                .item(ItemView.of("minecraft:golden_apple")).item(ItemView.of("minecraft:ender_pearl", 4))
                .item(ItemView.of("minecraft:name_tag")).item(ItemView.of("minecraft:saddle"))
                .item(ItemView.of("minecraft:lead", 2)));
        s.put(new RewardStripComponent(s.place(12, 128, 276, RewardStripComponent.HEIGHT)).label("Tier 6")
                .text(ItemView.of("minecraft:experience_bottle"), "+500 XP", Palette.Role.GOOD)
                .item(ItemView.of("minecraft:netherite_ingot")).active(false));
        s.h = 128 + RewardStripComponent.HEIGHT + 10;
        return s;
    }

    /** The dialogue box's height: two lines of words over four 18 px answers. */
    static final int TALK_H = 121;

    /**
     * 0: letters coming in; 1: a whole first page with more to come; 2: the last page with its answers. The same four
     * answers in every stage, so the words get the same room: a plain one, one disabled, one with an item, one seen.
     */
    static Scene dialogueScene(Theme theme, int stage) {
        Scene s = new Scene(theme, "Dialogue");
        DialogueComponent talk = s.put(new DialogueComponent(s.place(12, 28, 276, TALK_H)))
                .speaker("Thorian, Innkeeper").picture(ItemView.of("minecraft:villager_spawn_egg"));
        String words = "You look like you could use a nap. Let me fix you up with a room for 20 gold. Or if you are in a "
                + "hurry, I have got food and supplies for the road, and a map of the hills for a few coins more.";
        talk.text(words);
        talk.choice("Rest for the night (20 gold)", () -> { });
        talk.choice(ItemView.of("minecraft:emerald"), "Let's trade", () -> { });
        talk.choice(ItemView.of("minecraft:map"), "Buy a map of the hills", () -> { });
        talk.choice("I need to get going", () -> { });
        talk.disabled(1, true, "The innkeeper trades after dawn");
        talk.seen(3, true);
        if (stage == 0) {
            // The shot draws five frames 200 ms apart and one on the next even 800 ms: 40 to 72 letters show.
            talk.reveal(40);
        } else if (stage == 1) {
            talk.onContinue(() -> { });
        } else {
            while (talk.page() < talk.pageCount() - 1) {
                talk.advance();
            }
        }
        s.h = 28 + TALK_H + 10;
        return s;
    }

    /** The scene y of the middle of answer {@code index}: answers of 18 px fill the box's bottom, 6 px in. */
    static int answerY(int index) {
        return 28 + TALK_H - 6 - 4 * 18 + index * 18 + 9;
    }

    /** The pass's reward cards of 5-quests.html as plain CardComponents: claimed, ready to claim, locked. */
    static Scene cardsScene(Theme theme) {
        Scene s = new Scene(theme, "Reward cards");
        CardComponent claimed = s.put(new CardComponent(s.place(12, 28, 88, 0)).subtitle("Tier 3").title("8 Emeralds")
                .media(ItemView.of("minecraft:emerald", 8), 34).footerButton("Claimed", null, () -> { }).footerButtonActive(0, false));
        claimed.buttons().get(0).icon(Icon.CHECK);
        CardComponent ready = s.put(new CardComponent(s.place(106, 28, 88, 0)).subtitle("Tier 5").title("Golden Apple")
                .media(ItemView.of("minecraft:golden_apple"), 34).footerButton("Claim", ButtonComponent.Role.PRIMARY, () -> { })
                .claimable(true));
        CardComponent locked = s.put(new CardComponent(s.place(200, 28, 88, 0)).subtitle("Tier 6").title("Trident")
                .media(ItemView.of("minecraft:trident"), 34).footerButton("Tier 6", null, () -> { }).active(false)
                .tooltip("Reach tier 6 to claim"));
        locked.buttons().get(0).icon(Icon.LOCK);
        int tallest = 0;
        for (CardComponent card : List.of(claimed, ready, locked)) {
            card.fit();
            tallest = Math.max(tallest, card.h());
        }
        s.h = 28 + tallest + 10;
        return s;
    }

    /** An item's detail card held in place beside where an inventory would be, as Taival's inventory shows it. */
    static Scene detailScene(Theme theme) {
        Scene s = new Scene(theme, "Item detail");
        int width = 150;
        s.put(new TipCardComponent(s.place(12, 28, width, 0), Tip.card()
                .icon(ItemView.of("minecraft:diamond_sword")).title("Diamond Sword").badge("Rare", Palette.Role.ACCENT)
                .row(Span.of("Attack damage", Palette.Role.TEXT_SOFT), Span.of("7", Palette.Role.TEXT))
                .row(Span.of("Attack speed", Palette.Role.TEXT_SOFT), Span.of("1.6", Palette.Role.TEXT))
                .row(Span.of("Durability", Palette.Role.TEXT_SOFT), Span.of("1561", Palette.Role.TEXT))
                .rule()
                .line(Span.of("Forged by the smith of Ashford for the night guard.", Palette.Role.TEXT_FAINT))
                .hint("{mouse:right} Equip  {Q} Drop")
                .width(width - 2 * TipCardComponent.PAD).build()));
        s.put(new TipCardComponent(s.place(176, 28, 112, 0), Tip.lines(List.of("A plain tip held in place", "two lines"))));
        s.h = 150;
        return s;
    }

    static Scene partyScene(Theme theme) {
        Scene s = new Scene(theme, "Party");
        s.put(new UnitFrameComponent(s.place(12, 28, 110, 22), "Defal").tag("12")
                .bar(0, 0.8F).bar(1, 0.65F).leader(true).selected(true));
        s.put(new UnitFrameComponent(s.place(12, 54, 110, 22), "Tigar").tag("9")
                .bar(0, 0.35F).bar(1, 0.9F).onClick(() -> { }));
        s.put(new UnitFrameComponent(s.place(12, 80, 110, 22), "Orizon").tag("11")
                .bar(0, 0.6F).bar(1, 0.4F).offline(true));
        s.put(new UnitFrameComponent(s.place(12, 106, 110, 22), "Bogar").tag("7")
                .bar(0, 0F).bar(1, 0.2F).down(true));
        s.put(new UnitFrameComponent(s.place(140, 28, 148, 22), "Blaze").tag("24 m")
                .picture(ItemView.of("minecraft:blaze_powder")).bar(0, 0.55F));
        s.put(new UnitFrameComponent(s.place(140, 54, 148, 22), "Ender Dragon")
                .picture(ItemView.of("minecraft:dragon_breath")).bar(0, 0.9F, 0xFFB84DFF).bar(1, 0.3F));
        s.h = 106 + 22 + 10;
        return s;
    }

    // --- round 3: rarity, loss trail, dialogue tail, tab keys, party list --------------------------------------

    /** One slot per rarity with an item, a 3 by 4 grid of mixed rarities, a large legendary slot, an inactive one. */
    static Scene rarityScene(Theme theme) {
        Scene s = new Scene(theme, "Rarity");
        String[] items = {"minecraft:leather_chestplate", "minecraft:iron_chestplate", "minecraft:diamond_chestplate",
                "minecraft:netherite_chestplate", "minecraft:elytra"};
        Rarity[] levels = Rarity.values();
        for (int i = 0; i < levels.length; i++) {
            s.put(new SlotComponent(s.place(12 + i * 22, 28, 18, 18)).item(ItemView.of(items[i])).rarity(levels[i])
                    .onClick(b -> { }));
        }
        s.put(new SlotComponent(s.place(12 + 5 * 22 + 8, 24, 26, 26)).large().item(ItemView.of("minecraft:nether_star"))
                .rarity(Rarity.LEGENDARY));
        s.put(new SlotComponent(s.place(12 + 5 * 22 + 42, 28, 18, 18)).item(ItemView.of("minecraft:golden_apple"))
                .rarity(Rarity.EPIC, 0xFFB84DFF));
        SlotComponent off = s.put(new SlotComponent(s.place(12 + 5 * 22 + 64, 28, 18, 18))
                .item(ItemView.of("minecraft:trident")).rarity(Rarity.RARE));
        off.active(false);
        SlotGridComponent grid = s.put(new SlotGridComponent(s.place(12, 60, 4 * 18, 3 * 18), 3, 4));
        String[] loot = {"minecraft:bread", "minecraft:iron_sword", "minecraft:diamond", "minecraft:emerald",
                "minecraft:golden_carrot", "minecraft:bow", "minecraft:totem_of_undying", "minecraft:ender_pearl",
                "minecraft:apple", "minecraft:shield", "minecraft:enchanted_golden_apple"};
        for (int i = 0; i < loot.length; i++) {
            grid.item(i, ItemView.of(loot[i]), 1);
            grid.rarity(i, levels[i % levels.length]);
        }
        grid.marked(6, true);
        grid.onClick((index, button) -> { });
        s.h = 60 + 3 * 18 + 10;
        return s;
    }

    /**
     * Unit frames and a progress bar hit twice: the first set cut 650 ms before the shot (draining), the second cut
     * 150 ms before it (still held); the third frame has no trail. Drawn frame by frame, the hits falling between.
     */
    private static int trailShot(BenchDraw.McFont font, Theme theme, File out) {
        Scene s = new Scene(theme, "Loss trail");
        UnitFrameComponent draining = s.put(new UnitFrameComponent(s.place(12, 28, 130, 22), "Defal").tag("12")
                .lossTrail(true).bar(0, 1F).bar(1, 0.9F));
        UnitFrameComponent held = s.put(new UnitFrameComponent(s.place(12, 56, 130, 22), "Tigar").tag("9")
                .lossTrail(true).bar(0, 0.9F).bar(1, 0.7F));
        UnitFrameComponent plain = s.put(new UnitFrameComponent(s.place(12, 84, 130, 22), "Orizon").tag("11")
                .bar(0, 0.9F).bar(1, 0.7F));
        ProgressComponent boss = s.put(new ProgressComponent(s.place(156, 32, 132, 7)).fraction(1F).lossTrail(true));
        s.h = 84 + 22 + 10;
        BenchDraw.MockDraw d = frame(font, s);
        now += 1000;
        draining.bar(0, 0.4F).bar(1, 0.5F);
        boss.fraction(0.55F);
        d = frame(font, s);
        now += 500;
        held.bar(0, 0.35F);
        plain.bar(0, 0.35F);
        d = frame(font, s);
        now += 150;
        d = frame(font, s);
        d.save(out);
        return 1;
    }

    private static BenchDraw.MockDraw frame(BenchDraw.McFont font, Scene s) {
        BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, SCENE_W, SCENE_H);
        d.backdrop();
        s.draw(d, -100, -100, 1F);
        return d;
    }

    /** A tail down toward a speaker below, words left of a speaker on the right; a tail up toward one above. */
    static Scene tailScene(Theme theme) {
        Scene s = new Scene(theme, "Dialogue tail");
        Box below = s.place(12, 28, 276, 64);
        s.put(new DialogueComponent(below)).speaker("Thorian, Innkeeper").picture(ItemView.of("minecraft:villager_spawn_egg"))
                .speakerSide(SurfaceSide.RIGHT).tail(SurfaceSide.BOTTOM, below.x() + below.w() - 40)
                .text("A room is 20 gold. Food and supplies are cheaper.");
        Box above = s.place(12, 100, 276, 60);
        s.put(new DialogueComponent(above)).speaker("Zuri").tail(SurfaceSide.TOP, above.x() + 30)
                .text("Can we rest here? The road was long.");
        s.h = 170;
        return s;
    }

    /** Icon-only category tabs as in Taival's inventory, each with its key cap, the fourth disabled; plain tabs with keys. */
    static Scene tabKeysScene(Theme theme) {
        Scene s = new Scene(theme, "Tab keys");
        TabsComponent tabs = s.put(new TabsComponent(s.place(12, 30, 200, 20),
                List.of("All", "Weapons", "Armour", "Food", "Loot"), 2, i -> { }));
        String[] icons = {"minecraft:chest", "minecraft:iron_sword", "minecraft:iron_chestplate", "minecraft:bread",
                "minecraft:gold_nugget"};
        for (int i = 0; i < icons.length; i++) {
            tabs.icon(i, ItemView.of(icons[i]));
        }
        tabs.labelOnShown(true).keyCaps("1", "2", "3", "4", "5").cycleKey("F");
        tabs.disabled(3, true, "Nothing to eat");
        TabsComponent plain = s.put(new TabsComponent(s.place(12, 70, 200, 20),
                List.of("Quests", "Skills", "Map"), 0, i -> { }));
        plain.keyCaps("Q", "K", "M");
        s.h = 100;
        return s;
    }

    /** A party of four under a header, the second selected, the third hovered; pets in a grid of two columns. */
    static Scene partyListScene(Theme theme) {
        Scene s = new Scene(theme, "Party list");
        PartyListComponent party = s.put(new PartyListComponent(s.place(12, 28, 120, 0))).header("Party").tag("4/5")
                .gap(2).onSelect(i -> { });
        party.add(new UnitFrameComponent(new Box("defal", 0, 0, 0, 0), "Defal").tag("12").bar(0, 0.8F).bar(1, 0.65F)
                .leader(true));
        party.add(new UnitFrameComponent(new Box("tigar", 0, 0, 0, 0), "Tigar").tag("9").bar(0, 0.35F).bar(1, 0.9F));
        party.add(new UnitFrameComponent(new Box("orizon", 0, 0, 0, 0), "Orizon").tag("11").bar(0, 0.6F).bar(1, 0.4F)
                .tooltip("Orizon", "Plains, 40 m"));
        party.add(new UnitFrameComponent(new Box("bogar", 0, 0, 0, 0), "Bogar").tag("7").bar(0, 0F).bar(1, 0.2F)
                .down(true));
        party.select(1);
        PartyListComponent pets = s.put(new PartyListComponent(s.place(150, 28, 138, 0))).header("Pets").columns(2)
                .frameHeight(18);
        pets.add(new UnitFrameComponent(new Box("wolf", 0, 0, 0, 0), "Rex").picture(ItemView.of("minecraft:bone"))
                .bar(0, 0.9F));
        pets.add(new UnitFrameComponent(new Box("cat", 0, 0, 0, 0), "Mia").picture(ItemView.of("minecraft:cod"))
                .bar(0, 0.5F));
        pets.add(new UnitFrameComponent(new Box("horse", 0, 0, 0, 0), "Bolt").picture(ItemView.of("minecraft:saddle"))
                .bar(0, 0.2F));
        pets.select(0);
        s.h = 28 + party.h() + 10;
        return s;
    }
}
