package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.GraphLayout;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.NodeGraphComponent;
import dev.dryaides.minuit.widget.NodeGraphComponent.Labels;
import dev.dryaides.minuit.widget.NodeGraphComponent.LinkStyle;
import dev.dryaides.minuit.widget.NodeGraphComponent.Look;
import dev.dryaides.minuit.widget.NodeGraphComponent.Shape;
import dev.dryaides.minuit.widget.NodeGraphComponent.State;

/** A quest chapter as a node graph: states, link styles, node looks, a large graph for the perf count. */
public final class NodeGraphDemo implements Demo {
    private static final String[] IDS = {"wood", "table", "pick", "stone", "furnace", "iron", "bucket", "shield",
            "armor", "diamond", "enchant", "nether"};
    private static final String[] ITEMS = {"minecraft:oak_log", "minecraft:crafting_table", "minecraft:wooden_pickaxe",
            "minecraft:cobblestone", "minecraft:furnace", "minecraft:iron_ingot", "minecraft:bucket",
            "minecraft:torch", "minecraft:iron_chestplate", "minecraft:diamond", "minecraft:enchanting_table",
            "minecraft:obsidian"};
    private static final String[] TITLES = {"Getting Wood", "Benchmarking", "Time to Mine", "Stone Age",
            "Hot Topic", "Acquire Hardware", "Bucket", "Not Today", "Suit Up", "Diamonds!", "Enchanter",
            "Into Fire"};
    private static final float[] X = {0, 40, 80, 120, 160, 200, 240, 240, 280, 240, 280, 320};
    private static final float[] Y = {40, 40, 40, 0, 0, 40, 0, 80, 80, 40, 40, 0};
    private static final int[][] DEPS = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {5, 7}, {7, 8}, {5, 9},
            {9, 10}, {9, 11}, {6, 11}};
    private static final State[] STATES = {State.DONE, State.DONE, State.DONE, State.DONE, State.DONE, State.CLAIMABLE,
            State.ACTIVE, State.AVAILABLE, State.LOCKED, State.AVAILABLE, State.LOCKED, State.LOCKED};
    private static final State[] FIVE = {State.LOCKED, State.AVAILABLE, State.ACTIVE, State.DONE, State.CLAIMABLE};

    private static NodeGraphComponent chapter(Box box) {
        NodeGraphComponent g = new NodeGraphComponent(box);
        for (int i = 0; i < IDS.length; i++) {
            g.node(IDS[i], X[i], Y[i]).icon(ItemView.of(ITEMS[i])).label(TITLES[i]).state(STATES[i])
                    .shape(i == 9 || i == 11 ? Shape.CIRCLE : Shape.SQUARE);
        }
        for (int[] dep : DEPS) {
            g.link(IDS[dep[0]], IDS[dep[1]]);
        }
        return g;
    }

    /** The five states in a row, with a link into each from a shared root above. */
    private static NodeGraphComponent five(Box box, Look look) {
        NodeGraphComponent g = new NodeGraphComponent(box).look(look).labels(Labels.BELOW).margin(16);
        g.node("root", 80, 0).icon(ItemView.of("minecraft:book")).state(State.DONE);
        for (int i = 0; i < FIVE.length; i++) {
            String id = FIVE[i].name();
            g.node(id, i * 40, 48).icon(ItemView.of(ITEMS[i * 2 + 1])).label(id).state(FIVE[i]);
            g.link("root", id);
        }
        return g;
    }

    @Override
    public void states(Stage stage) {
        stage.state("chapter of 12 quests, fit", 260, 120, s -> s.add(chapter(new Box("g", 4, 4, 252, 112))));
        stage.state("five states side by side", 240, 120,
                s -> s.add(five(new Box("g", 4, 4, 232, 112), Look.ADVANCEMENT)));
        stage.state("selected node", 200, 120, s -> {
            NodeGraphComponent g = s.add(chapter(new Box("g", 4, 4, 192, 112)).labels(Labels.BELOW));
            g.select("iron");
            g.jumpTo(1F, 200, 40);
        });
        stage.state("300 nodes 500 links", 260, 160, s -> s.add(large(new Box("g", 4, 4, 252, 152))));
        stage.state("links: elbow and straight", 420, 120, s -> {
            s.add(chapter(new Box("elbow", 4, 4, 204, 112)).linkStyle(LinkStyle.ELBOW));
            s.add(chapter(new Box("straight", 212, 4, 204, 112)).linkStyle(LinkStyle.STRAIGHT));
        });
        stage.state("hover tip on a node", 300, 140, s -> {
            NodeGraphComponent g = s.add(chapter(new Box("g", 4, 4, 292, 132)));
            g.jumpTo(1F, 200, 40);
            s.move(1, 1);
            s.move(Math.round(g.toScreenX(200)), Math.round(g.toScreenY(40)));
            s.settle(800);
        });
        stage.state("zoomed on a node", 200, 120, s -> {
            NodeGraphComponent g = s.add(chapter(new Box("g", 4, 4, 192, 112)).labels(Labels.BELOW));
            g.zoomTo("diamond");
            int cx = Math.round(g.toScreenX(240));
            int cy = Math.round(g.toScreenY(40));
            s.scroll(cx, cy, 1);
            s.scroll(cx, cy, 1);
            s.settle(400);
        });
        stage.state("keyboard focus", 200, 120, s -> {
            NodeGraphComponent g = s.add(chapter(new Box("g", 4, 4, 192, 112)));
            g.jumpTo(1F, 160, 40);
            s.focus(g);
            g.select("furnace");
            s.key(dev.dryaides.minuit.InputKey.RIGHT);
            s.settle(400);
        });
        stage.state("three link styles", 628, 120, s -> {
            s.add(chapter(new Box("elbow", 4, 4, 204, 112)).linkStyle(LinkStyle.ELBOW));
            s.add(chapter(new Box("straight", 212, 4, 204, 112)).linkStyle(LinkStyle.STRAIGHT));
            s.add(chapter(new Box("curve", 420, 4, 204, 112)).linkStyle(LinkStyle.CURVE));
        });
        stage.state("flow on hovered node", 300, 140, s -> {
            NodeGraphComponent g = s.add(chapter(new Box("g", 4, 4, 292, 132)));
            g.jumpTo(1F, 200, 40);
            s.move(1, 1);
            s.move(Math.round(g.toScreenX(200)), Math.round(g.toScreenY(40)));
            s.settle(300);
        });
        stage.state("dashed and middle arrows", 420, 120, s -> {
            NodeGraphComponent a = s.add(chapter(new Box("elbow", 4, 4, 204, 112)));
            NodeGraphComponent b = s.add(chapter(new Box("curve", 212, 4, 204, 112)).linkStyle(LinkStyle.CURVE));
            for (NodeGraphComponent g : new NodeGraphComponent[] {a, b}) {
                for (NodeGraphComponent.Link l : g.links()) {
                    l.arrow(NodeGraphComponent.Arrow.MIDDLE).dashed(l.to().equals("bucket") || l.to().equals("armor"));
                }
            }
        });
        stage.state("all shapes x states", 300, 236, s -> {
            s.add(shapes(new Box("advancement", 4, 4, 292, 112), Look.ADVANCEMENT));
            s.add(shapes(new Box("slot", 4, 120, 292, 112), Look.SLOT));
        });
        stage.state("smooth flat: pixel top and smooth bottom", 300, 236, s -> {
            s.add(shapes(new Box("pixel", 4, 4, 292, 112), Look.ADVANCEMENT));
            s.add(shapes(new Box("smooth", 4, 120, 292, 112), Look.ADVANCEMENT).smooth(true));
        });
        stage.state("node sizes with badges and progress", 300, 140, s -> {
            NodeGraphComponent g = s.add(new NodeGraphComponent(new Box("g", 4, 4, 292, 132)).labels(Labels.BELOW)
                    .grid(16));
            g.node("small", 0, 0).size(24).icon(ItemView.of("minecraft:diamond")).badge("3").label("24 units");
            g.node("mid", 48, 0).size(32).icon(ItemView.of("minecraft:diamond")).progress(0.6F).label("32 units")
                    .state(State.ACTIVE);
            g.node("big", 104, 0).size(48).shape(Shape.HEXAGON).icon(ItemView.of("minecraft:nether_star"))
                    .badge("!").progress(0.25F).label("48 units").state(State.CLAIMABLE);
            g.link("small", "mid");
            g.link("mid", "big");
        });
        stage.state("auto layout of a 15-quest chapter", 300, 160, s -> s.add(auto(new Box("g", 4, 4, 292, 152), false)));
        stage.state("mixed fixed and placed", 300, 160, s -> s.add(auto(new Box("g", 4, 4, 292, 152), true)));
        stage.state("mini map with the view mid-chapter", 300, 160, s -> {
            NodeGraphComponent g = s.add(auto(new Box("g", 4, 4, 292, 152), false)
                    .miniMap(dev.dryaides.minuit.widget.MapViewComponent.Corner.BOTTOM_RIGHT));
            g.jumpTo(2F, 120F, 0F);
        });
        stage.state("quest book on the graph", 420, 200, NodeGraphDemo::questBook);
        stage.state("skill tree on a space backdrop", 360, 220, s -> skillTree(s));
        stage.state("chosen path to a selected skill", 360, 220, s -> skillTree(s).chosenPath(true).select("agi3"));
        stage.state("skill tree, radial layout", 360, 220, s -> skillTree(s, true));
        stage.state("node frames: advancement and slot", 480, 120, s -> {
            s.add(five(new Box("advancement", 4, 4, 232, 112), Look.ADVANCEMENT));
            s.add(five(new Box("slot", 244, 4, 232, 112), Look.SLOT));
        });
    }

    /**
     * Design section 8: chapters on the left, the chapter's graph in the middle with its mini map, the picked quest
     * on the right with its tasks and a claim button. Composition only: every part is the kit's.
     */
    private static void questBook(bench.api.Scene s) {
        dev.dryaides.minuit.widget.TreeComponent<String> chapters = s.add(new dev.dryaides.minuit.widget.TreeComponent<>(
                new Box("chapters", 4, 4, 92, 192), java.util.List.of("Getting started", "Into the Nether", "The End",
                "Side quests"), c -> java.util.List.of(), c -> c));
        chapters.select("Getting started");
        NodeGraphComponent g = s.add(chapter(new Box("graph", 100, 4, 186, 192))
                .miniMap(dev.dryaides.minuit.widget.MapViewComponent.Corner.BOTTOM_RIGHT));
        g.select("iron");
        g.node("iron").badge("!");
        s.add(new dev.dryaides.minuit.widget.TextComponent(new Box("title", 292, 6, 124, 10), "Acquire Hardware"));
        dev.dryaides.minuit.widget.ChecklistComponent tasks = s.add(new dev.dryaides.minuit.widget.ChecklistComponent(
                new Box("tasks", 292, 20, 124, 0), java.util.List.of("Mine iron ore", "Smelt 3 iron ingots")));
        tasks.state(0, dev.dryaides.minuit.widget.ChecklistComponent.State.DONE);
        tasks.progress(1, 3, 3);
        s.add(new dev.dryaides.minuit.widget.ButtonComponent(new Box("claim", 292, 180, 124, 16), "Claim", () -> { }));
    }

    /**
     * A reference layout (a skill tree on a space backdrop): a search field, the points left, the
     * tree with nodes of three sizes and every state, Confirm and Cancel, a progress bar along the foot.
     */
    private static NodeGraphComponent skillTree(bench.api.Scene s) {
        return skillTree(s, false);
    }

    /** With {@code radial}, the same tree on rings around the core, links straight. */
    private static NodeGraphComponent skillTree(bench.api.Scene s, boolean radial) {
        s.add(new dev.dryaides.minuit.widget.TextFieldComponent(new Box("search", 4, 4, 120, 14), "", v -> { })
                .placeholder("Search skills"));
        s.add(new dev.dryaides.minuit.widget.TextComponent(new Box("points", 270, 7, 86, 10), "Points left: 3"));
        NodeGraphComponent g = s.add(new NodeGraphComponent(new Box("tree", 4, 22, 352, 158)).flow(false)
                .backdrop(dev.dryaides.minuit.draw.Picture.of(new Space()).fit(dev.dryaides.minuit.draw.Picture.Fit.COVER)).labels(Labels.HOVER)
                .layout(radial ? GraphLayout.radial(12, 18) : GraphLayout.layered(GraphLayout.Direction.UP, 12, 18))
                .linkStyle(radial ? NodeGraphComponent.LinkStyle.STRAIGHT : NodeGraphComponent.LinkStyle.ELBOW));
        String[] ids = {"core", "str", "agi", "int", "str2", "str3", "agi2", "agi3", "int2", "int3", "ult"};
        State[] st = {State.DONE, State.DONE, State.DONE, State.CLAIMABLE, State.AVAILABLE, State.LOCKED,
                State.DONE, State.CLAIMABLE, State.LOCKED, State.LOCKED, State.LOCKED};
        String[] items = {"minecraft:nether_star", "minecraft:iron_sword", "minecraft:feather", "minecraft:book",
                "minecraft:diamond_sword", "minecraft:netherite_sword", "minecraft:rabbit_foot",
                "minecraft:elytra", "minecraft:enchanted_book", "minecraft:experience_bottle", "minecraft:dragon_egg"};
        for (int i = 0; i < ids.length; i++) {
            NodeGraphComponent.Node n = g.node(ids[i], Float.NaN, Float.NaN).state(st[i])
                    .icon(ItemView.of(items[i])).shape(i == 0 || i == 10 ? Shape.HEXAGON : Shape.CIRCLE)
                    .size(i == 0 || i == 10 ? 32 : i < 4 ? 24 : 20);
            if (st[i] == State.CLAIMABLE) {
                n.badge("1");
            }
        }
        String[] pairs = {"core>str", "core>agi", "core>int", "str>str2", "str2>str3", "agi>agi2", "agi2>agi3",
                "int>int2", "int2>int3", "str3>ult", "agi3>ult", "int3>ult"};
        for (String p : pairs) {
            String[] ab = p.split(">");
            g.link(ab[0], ab[1]).arrow(NodeGraphComponent.Arrow.NONE);
        }
        s.add(new dev.dryaides.minuit.widget.ProgressComponent(new Box("progress", 4, 184, 232, 8)).fraction(5F / 11F));
        s.add(new dev.dryaides.minuit.widget.ButtonComponent(new Box("cancel", 240, 182, 56, 16), "Cancel", () -> { }));
        s.add(new dev.dryaides.minuit.widget.ButtonComponent(new Box("confirm", 300, 182, 56, 16), "Confirm", () -> { }));
        return g;
    }

    /** A pixel space backdrop drawn in code: a night sky, a fixed scatter of stars and a planet's rim. */
    private static final class Space implements dev.dryaides.minuit.draw.IconArt {
        @Override public int width() { return 160; }
        @Override public int height() { return 100; }

        @Override
        public void draw(dev.dryaides.minuit.draw.Draw d, int x, int y, int color, float alpha) {
            d.fill(x, y, x + 160, y + 100, 0xFF0B0E24);
            d.fill(x, y + 60, x + 160, y + 100, 0xFF111638);
            for (int i = 0; i < 70; i++) {
                int sx = (i * 73 + 11) % 160;
                int sy = (i * 41 + 7) % 100;
                d.fill(x + sx, y + sy, x + sx + 1, y + sy + 1, i % 5 == 0 ? 0xFFFFF4C0 : 0xFF8890C8);
            }
            for (int row = 0; row < 24; row++) {
                int half = (int) Math.round(Math.sqrt(Math.max(0, 40 * 40 - (40 - row) * (40 - row))));
                d.fill(x + 130 - half, y + 76 + row, x + 130 + half, y + 77 + row, 0xFF3A2F6E);
            }
        }
    }

    /**
     * Fifteen quests given no position, laid out by the default layered layout; with {@code mixed}, two of them keep
     * a hand-set place and the rest keep clear of them.
     */
    private static NodeGraphComponent auto(Box box, boolean mixed) {
        NodeGraphComponent g = new NodeGraphComponent(box).layout(GraphLayout.layered(GraphLayout.Direction.RIGHT,
                10, 20));
        String[] ids = {"a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "o"};
        for (int i = 0; i < ids.length; i++) {
            g.node(ids[i], Float.NaN, Float.NaN).icon(ItemView.of(ITEMS[i % ITEMS.length])).state(STATES[i % 12]);
        }
        if (mixed) {
            g.node("d").at(88, -60).shape(Shape.HEXAGON).size(32);
            g.node("k").at(220, 60).shape(Shape.CIRCLE);
        }
        String[] pairs = {"a>b", "a>c", "b>d", "c>d", "d>e", "d>f", "e>g", "f>g", "c>h", "h>i", "i>j", "g>k",
                "j>k", "a>l", "l>m", "m>n", "n>o", "b>o"};
        for (String p : pairs) {
            g.link(p.substring(0, 1), p.substring(2));
        }
        return g;
    }

    /** Every shape down, every state across, each shape's row linked left to right. */
    private static NodeGraphComponent shapes(Box box, Look look) {
        NodeGraphComponent g = new NodeGraphComponent(box).look(look).margin(8);
        Shape[] all = {Shape.SQUARE, Shape.ROUNDED, Shape.CIRCLE, Shape.HEXAGON, Shape.DIAMOND, ring()};
        for (int r = 0; r < all.length; r++) {
            for (int c = 0; c < FIVE.length; c++) {
                String id = r + ":" + c;
                g.node(id, c * 36, r * 30).shape(all[r]).state(FIVE[c]).icon(ItemView.of(ITEMS[(r + c) % 12]))
                        .size(22);
                if (c > 0) {
                    g.link(r + ":" + (c - 1), id);
                }
            }
        }
        return g;
    }

    /** A ring as a mask shape: 16 x 16 texels, solid between radius 4 and 8. */
    static Shape ring() {
        int[] px = new int[16 * 16];
        for (int i = 0; i < px.length; i++) {
            float dx = i % 16 + 0.5F - 8;
            float dy = i / 16 + 0.5F - 8;
            float r = (float) Math.sqrt(dx * dx + dy * dy);
            px[i] = r <= 8F && r >= 4F ? 0xFFFFFFFF : 0;
        }
        return Shape.mask("ring", 16, 16, px);
    }

    /** 300 nodes on a 20 x 15 grid, 500 links to nearby nodes, picked by a fixed sequence so the picture repeats. */
    private static NodeGraphComponent large(Box box) {
        NodeGraphComponent g = new NodeGraphComponent(box);
        State[] states = {State.DONE, State.AVAILABLE, State.LOCKED, State.ACTIVE, State.CLAIMABLE};
        for (int i = 0; i < 300; i++) {
            g.node("n" + i, (i % 20) * 40, (i / 20) * 40).state(states[(i * 7) % 5])
                    .icon(ItemView.of(ITEMS[i % ITEMS.length]));
        }
        int made = 0;
        for (int i = 0; made < 500; i++) {
            int from = (i * 37) % 300;
            int col = from % 20;
            int row = from / 20;
            int to = switch (i % 3) {
                case 0 -> col < 19 ? from + 1 : -1;
                case 1 -> row < 14 ? from + 20 : -1;
                default -> col < 19 && row < 14 ? from + 21 : -1;
            };
            if (to < 0 || g.links().stream().anyMatch(l -> l.from().equals("n" + from) && l.to().equals("n" + to))) {
                if (i > 5000) {
                    break;
                }
                continue;
            }
            g.link("n" + from, "n" + to);
            made++;
        }
        return g;
    }
}
