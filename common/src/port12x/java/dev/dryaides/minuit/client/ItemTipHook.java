package dev.dryaides.minuit.client;

import com.mojang.datafixers.util.Either;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.ItemTipTable;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
     * True on loaders with no tooltip event (Fabric): the mixins on the game's stack overloads then call
     * {@link #parts}. Forge and NeoForge leave it false and go through {@link #gather} from their event.
     */
    public static volatile boolean mixinPath;

    private ItemTipHook() {
    }

    /**
     * The parts the game would draw for {@code stack}'s {@code lines} and {@code image}, with the rules applied;
     * null when the mixin path is off or no rule changes them, so the caller draws as the game does.
     */
    public static List<ClientTooltipComponent> parts(ItemStack stack, List<Component> lines,
                                                     Optional<TooltipComponent> image) {
        if (!mixinPath || stack == null || stack.isEmpty() || ItemTipTable.GAME.isEmpty()) {
            return null;
        }
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        for (Component line : lines) {
            elements.add(Either.left(line));
        }
        image.ifPresent(i -> elements.add(elements.isEmpty() ? 0 : 1, Either.right(i)));
        if (!gather(stack, elements)) {
            return null;
        }
        List<ClientTooltipComponent> parts = new ArrayList<>(elements.size());
        for (Either<FormattedText, TooltipComponent> e : elements) {
            parts.add(e.map(text -> ClientTooltipComponent.create(Language.getInstance().getVisualOrder(text)),
                    part -> part instanceof MinuitTooltip own ? own.client() : ClientTooltipComponent.create(part)));
        }
        return parts;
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
