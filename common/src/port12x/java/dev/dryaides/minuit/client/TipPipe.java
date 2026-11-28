package dev.dryaides.minuit.client;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.internal.TipRuns;
import dev.dryaides.minuit.mixin.client.GuiGraphicsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Hands a tip with game content to the game's tooltip pipeline on 1.20.1 and 1.21.1, which draws at once: each item's
 * lines and image as the game builds them, minuit's runs of parts as {@link MinuitClientTooltip}s between them. The
 * panel's theme is armed in {@link GameTooltips} for the box the game draws during the call.
 */
@Internal
public final class TipPipe {

    /** The loader's steps round an item's tooltip: Forge and NeoForge gather events and keep the stack for theirs. */
    public interface Loader {
        List<ClientTooltipComponent> gather(ItemStack stack, List<Component> lines, Optional<TooltipComponent> image,
                                            int mx, int screenW, int screenH, Font font);

        void item(GuiGraphics g, Font font, List<Component> lines, Optional<TooltipComponent> image, ItemStack stack,
                  int mx, int my);
    }

    private static final Loader VANILLA = new Loader() {
        @Override
        public List<ClientTooltipComponent> gather(ItemStack stack, List<Component> lines,
                                                   Optional<TooltipComponent> image, int mx, int screenW, int screenH,
                                                   Font font) {
            List<ClientTooltipComponent> parts = new ArrayList<>(lines.size() + 1);
            for (Component line : lines) {
                parts.add(ClientTooltipComponent.create(line.getVisualOrderText()));
            }
            image.ifPresent(picture -> parts.add(parts.isEmpty() ? 0 : 1, ClientTooltipComponent.create(picture)));
            return parts;
        }

        @Override
        public void item(GuiGraphics g, Font font, List<Component> lines, Optional<TooltipComponent> image,
                         ItemStack stack, int mx, int my) {
            g.renderTooltip(font, lines, image, mx, my);
        }
    };

    private static Loader loader = VANILLA;
    private static Tip lastTip;
    private static Theme lastTheme;
    private static boolean lastHeld;
    private static List<TipRuns.Run> lastRuns;
    private static MinuitClientTooltip[] lastOwn;

    private TipPipe() {
    }

    public static void install(Loader loaderSteps) {
        loader = loaderSteps;
    }

    /** The game's tooltip for {@code stack}, its lines built once; false when they are all blank. */
    static boolean item(GuiGraphics g, Font font, ItemStack stack, int mx, int my) {
        List<Component> lines = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
        if (blank(lines)) {
            return false;
        }
        loader.item(g, font, lines, stack.getTooltipImage(), stack, mx, my);
        return true;
    }

    static boolean render(GuiGraphics g, Font font, Tip tip, int mx, int my, Theme theme) {
        if (tip == null || !tip.hasGameContent() && theme != null) {
            return false;
        }
        boolean held = tip.hasHeld() && BaseComponent.heldKeys().shift();
        if (!tip.equals(lastTip) || theme != lastTheme || held != lastHeld) {
            lastRuns = TipRuns.split(tip.form(held));
            lastOwn = new MinuitClientTooltip[lastRuns.size()];
            Tip dress = tip;
            for (int i = 0; i < lastOwn.length; i++) {
                Tip own = lastRuns.get(i).own();
                lastOwn[i] = own == null ? null : new MinuitClientTooltip(own, theme, dress);
                dress = own == null ? dress : null;
            }
            lastTip = tip;
            lastTheme = theme;
            lastHeld = held;
        }
        GameTooltips.arm(theme);
        try {
            if (lastOwn.length == 1 && lastOwn[0] == null) {
                ItemStack stack = GuiDraw.stack(lastRuns.get(0).item());
                return !stack.isEmpty() && item(g, font, stack, mx, my);
            }
            List<ClientTooltipComponent> parts = new ArrayList<>();
            for (int i = 0; i < lastOwn.length; i++) {
                if (lastOwn[i] != null) {
                    parts.add(lastOwn[i]);
                    continue;
                }
                ItemStack stack = GuiDraw.stack(lastRuns.get(i).item());
                if (!stack.isEmpty()) {
                    // Item lines are built each frame, as the game does for a slot: shift and F3+H change them.
                    parts.addAll(loader.gather(stack, Screen.getTooltipFromItem(Minecraft.getInstance(), stack),
                            stack.getTooltipImage(), mx, g.guiWidth(), g.guiHeight(), font));
                }
            }
            if (parts.isEmpty()) {
                return false;
            }
            ((GuiGraphicsAccessor) g).minuit$renderTooltip(font, parts, mx, my, DefaultTooltipPositioner.INSTANCE);
            return true;
        } finally {
            GameTooltips.arm(null);
        }
    }

    private static boolean blank(List<Component> lines) {
        for (Component line : lines) {
            if (!line.getString().isBlank()) {
                return false;
            }
        }
        return true;
    }
}
