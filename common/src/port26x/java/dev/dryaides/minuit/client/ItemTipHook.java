package dev.dryaides.minuit.client;

import com.mojang.datafixers.util.Either;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.ItemTipTable;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The declared item tips ({@code ItemTipRules}) on the game's tooltip of one stack, as {@link MinuitTooltip} parts.
 * Under the GAME and VANILLA settings the tip sits in the game's box and colours; under THEMED in the theme.
 */
@Internal
public final class ItemTipHook {

    private static List<Tip> lastTips = List.of();
    private static List<MinuitTooltip> lastParts = List.of();
    private static boolean lastThemed;
    private static int lastGeneration = -1;

    /**
     * True on loaders with no tooltip event (Fabric): the mixins on the game's slot and stack paths then call
     * {@link #carry} and {@link #take}. Forge and NeoForge leave it false and go through {@link #gather} from their event.
     */
    public static volatile boolean mixinPath;

    private ItemTipHook() {
    }

    private static ItemStack pending = ItemStack.EMPTY;

    /**
     * The stack whose tooltip the game queues next, from the mixins on the slot and stack paths; the queue call
     * then hands its parts to {@link #take}. Kept off unless the mixin path is on.
     */
    public static void carry(ItemStack stack) {
        pending = mixinPath && stack != null ? stack : ItemStack.EMPTY;
    }

    /**
     * {@code lines}, the parts the game is queueing, with the rules of the carried stack applied; the stack is
     * used once, so a queue overload calling another applies them once.
     */
    public static List<ClientTooltipComponent> take(List<ClientTooltipComponent> lines) {
        ItemStack stack = pending;
        pending = ItemStack.EMPTY;
        if (stack.isEmpty() || lines == null || ItemTipTable.GAME.isEmpty()) {
            return lines;
        }
        ItemTipTable.Pick pick = ItemTipTable.GAME.pick(MinuitItems.view(stack));
        if (pick.none()) {
            return lines;
        }
        List<Tip> tips = new ArrayList<>();
        List<ClientTooltipComponent> out = new ArrayList<>();
        if (pick.replace() != null) {
            tips.add(pick.replace());
        } else {
            out.addAll(lines);
        }
        tips.addAll(pick.append());
        for (MinuitTooltip part : tooltips(tips)) {
            out.add(part.client());
        }
        return out;
    }

    /** Applies the rules to {@code elements}, the stack's tooltip lines and images, in place; true when one applied. */
    public static boolean gather(ItemStack stack, List<Either<FormattedText, TooltipComponent>> elements) {
        if (stack == null || stack.isEmpty() || ItemTipTable.GAME.isEmpty()) {
            return false;
        }
        ItemTipTable.Pick pick = ItemTipTable.GAME.pick(MinuitItems.view(stack));
        if (pick.none()) {
            return false;
        }
        List<Tip> tips = new ArrayList<>();
        if (pick.replace() != null) {
            elements.clear();
            tips.add(pick.replace());
        }
        tips.addAll(pick.append());
        for (MinuitTooltip part : tooltips(tips)) {
            elements.add(Either.right(part));
        }
        return true;
    }

    /** The parts for {@code tips}, the last ones kept while the tips, theme and setting stay, so each lays out once. */
    private static List<MinuitTooltip> tooltips(List<Tip> tips) {
        boolean themed = MinuitClient.themedItemTips();
        if (tips.equals(lastTips) && themed == lastThemed && lastGeneration == Themes.generation()) {
            return lastParts;
        }
        List<MinuitTooltip> parts = new ArrayList<>();
        for (Tip tip : tips) {
            parts.add(new MinuitTooltip(tip, themed ? Themes.byId(ContainerTab.THEME_ID) : null));
        }
        lastTips = List.copyOf(tips);
        lastParts = parts;
        lastThemed = themed;
        lastGeneration = Themes.generation();
        return parts;
    }
}
