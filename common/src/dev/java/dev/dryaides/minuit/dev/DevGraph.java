package dev.dryaides.minuit.dev;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.NodeGraphComponent;
import dev.dryaides.minuit.widget.NodeGraphComponent.Labels;
import dev.dryaides.minuit.widget.NodeGraphComponent.Shape;
import dev.dryaides.minuit.widget.NodeGraphComponent.State;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.client.MinuitScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

public final class DevGraph {

    private static final int WIDTH = 340;
    private static final int HEIGHT = 200;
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

    private DevGraph() {
    }

    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("minuit_devgraph").executes(c -> {
            Minecraft.getInstance().execute(() -> MinuitScreen.show(new GraphScreen()));
            return 1;
        });
    }

    private static NodeGraphComponent chapter(Box box) {
        NodeGraphComponent g = new NodeGraphComponent(box).labels(Labels.BELOW);
        for (int i = 0; i < IDS.length; i++) {
            g.node(IDS[i], X[i], Y[i]).icon(ItemView.of(ITEMS[i])).label(TITLES[i]).state(STATES[i])
                    .shape(i == 9 || i == 11 ? Shape.CIRCLE : Shape.SQUARE);
        }
        for (int[] dep : DEPS) {
            g.link(IDS[dep[0]], IDS[dep[1]]);
        }
        return g;
    }

    private static final class GraphScreen extends MinuitScreen {

        GraphScreen() {
            super("minuit.demo.title");
        }

        @Override
        protected PanelComponent build(int screenWidth, int screenHeight) {
            int left = (screenWidth - WIDTH) / 2;
            int top = (screenHeight - HEIGHT) / 2;
            return new PanelComponent(Themes.byId("minuit"), I18n::get, left, top) {
                {
                    add(chapter(at(new Box("graph", 6, 6, WIDTH - 12, HEIGHT - 12))));
                }

                @Override
                public int width() {
                    return WIDTH;
                }

                @Override
                public int height() {
                    return HEIGHT;
                }

                @Override
                protected void drawBackground(Draw d, int mx, int my) {
                    this.theme.frame().panel(d, this.theme.palette(), this.left, this.top, width(), height());
                }
            };
        }
    }
}
