package dev.dryaides.minuit.client;

import com.mojang.datafixers.util.Either;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.internal.TipRuns;
import dev.dryaides.minuit.mixin.client.GuiGraphicsExtractorInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Hands a tip with game content to the game's tooltip pipeline: each item's lines and image as the game builds them,
 * minuit's runs of parts as {@link MinuitTooltip}s between them. The game places, fires the loader's tooltip events
 * and draws; a theme rides on the style id ({@link TipStyles}).
 */
@Internal
public final class TipPipe {

    /** Queues the tooltip for this frame; NeoForge's runs its gather event and keeps the stack for its other events. */
    public interface Queue {
        void queue(GuiGraphicsExtractor g, Font font, List<Either<FormattedText, TooltipComponent>> elements,
                   ItemStack stack, int mx, int my, Identifier style);
    }

    private static final Queue VANILLA = (g, font, elements, stack, mx, my, style) -> {
        List<ClientTooltipComponent> parts = new ArrayList<>(elements.size());
        for (Either<FormattedText, TooltipComponent> element : elements) {
            parts.add(element.map(
                    text -> ClientTooltipComponent.create(text instanceof Component c ? c.getVisualOrderText()
                            : Language.getInstance().getVisualOrder(text)),
                    image -> image instanceof MinuitTooltip own ? own.client() : ClientTooltipComponent.create(image)));
        }
        ((GuiGraphicsExtractorInvoker) g).minuit$queueTooltip(font, parts, mx, my, DefaultTooltipPositioner.INSTANCE,
                style, false);
    };

    private static Queue queue = VANILLA;
    private static Tip lastTip;
    private static Theme lastTheme;
    private static boolean lastHeld;
    private static List<TipRuns.Run> lastRuns;
    private static MinuitTooltip[] lastOwn;

    private TipPipe() {
    }

    /** Called by a loader whose tooltip pipeline has more steps than the game's. */
    public static void install(Queue loaderQueue) {
        queue = loaderQueue;
    }

    static boolean queue(GuiGraphicsExtractor g, Font font, Tip tip, int mx, int my, Theme theme) {
        if (tip == null || !tip.hasGameContent() && theme != null) {
            return false;
        }
        boolean held = tip.hasHeld() && BaseComponent.heldKeys().shift();
        if (!tip.equals(lastTip) || theme != lastTheme || held != lastHeld) {
            lastRuns = TipRuns.split(tip.form(held));
            lastOwn = new MinuitTooltip[lastRuns.size()];
            Tip dress = tip;
            for (int i = 0; i < lastOwn.length; i++) {
                Tip own = lastRuns.get(i).own();
                lastOwn[i] = own == null ? null : new MinuitTooltip(own, theme, dress);
                dress = own == null ? dress : null;
            }
            lastTip = tip;
            lastTheme = theme;
            lastHeld = held;
        }
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        ItemStack first = ItemStack.EMPTY;
        for (int i = 0; i < lastOwn.length; i++) {
            if (lastOwn[i] != null) {
                elements.add(Either.right(lastOwn[i]));
                continue;
            }
            ItemStack stack = GuiDraw.stack(lastRuns.get(i).item());
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (first.isEmpty()) {
                first = stack;
            }
            // Item lines are built each frame, as the game does for a slot: shift and F3+H change them.
            List<Component> lines = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
            Optional<TooltipComponent> image = stack.getTooltipImage();
            int at = elements.size();
            for (Component line : lines) {
                elements.add(Either.left(line));
            }
            image.ifPresent(picture -> elements.add(lines.isEmpty() ? at : at + 1, Either.right(picture)));
        }
        if (elements.isEmpty()) {
            return false;
        }
        Identifier style = theme != null ? TipStyles.id(theme) : first.get(DataComponents.TOOLTIP_STYLE);
        queue.queue(g, font, elements, first, mx, my, style);
        return true;
    }
}
