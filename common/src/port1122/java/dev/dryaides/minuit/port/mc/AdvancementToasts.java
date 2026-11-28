package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.MinuitItems;
import dev.dryaides.minuit.internal.GameToasts;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * The game's advancement toasts as minuit draws them ({@link GameToasts}) on 1.12.2, which has no mixin and no toast
 * event: before each frame, an advancement toast still waiting in the game's queue is swapped for a themed one when
 * the player chose so. The queue and the toast's advancement are found by type, so obfuscated names do not matter.
 */
public final class AdvancementToasts implements IToast {

    private static final Logger LOG = LogManager.getLogger("minuit");
    private static Field queue;
    private static Field advancement;
    private static boolean broken;

    private final ToastSpec spec;
    private final GameToasts.Kind kind;
    private boolean playedSound;

    private AdvancementToasts(ToastSpec spec, GameToasts.Kind kind) {
        this.spec = spec;
        this.kind = kind;
    }

    /** At the start of each frame, before the game draws its toasts. */
    @SuppressWarnings("unchecked")
    public static void swap() {
        if (broken || MinuitClient.gameToasts() != GameToasts.THEMED) {
            return;
        }
        try {
            GuiToast gui = Minecraft.getMinecraft().getToastGui();
            if (queue == null) {
                queue = field(GuiToast.class, Deque.class);
                advancement = field(AdvancementToast.class, Advancement.class);
            }
            Deque<IToast> waiting = (Deque<IToast>) queue.get(gui);
            if (waiting.isEmpty()) {
                return;
            }
            List<IToast> now = new ArrayList<>(waiting.size());
            boolean swapped = false;
            for (IToast toast : waiting) {
                IToast themed = toast instanceof AdvancementToast
                        ? themed((Advancement) advancement.get(toast)) : null;
                now.add(themed != null ? themed : toast);
                swapped |= themed != null;
            }
            if (swapped) {
                waiting.clear();
                waiting.addAll(now);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            LOG.warn("minuit: the game's advancement toasts stay the game's: {}", e.toString());
        }
    }

    private static Field field(Class<?> owner, Class<?> type) throws NoSuchFieldException {
        for (Field f : owner.getDeclaredFields()) {
            if (f.getType() == type) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new NoSuchFieldException(owner.getSimpleName() + " " + type.getSimpleName());
    }

    private static IToast themed(Advancement adv) {
        DisplayInfo display = adv == null ? null : adv.getDisplay();
        if (display == null) {
            return null;
        }
        FrameType type = display.getFrame();
        GameToasts.Kind kind = type == FrameType.CHALLENGE ? GameToasts.Kind.CHALLENGE
                : type == FrameType.GOAL ? GameToasts.Kind.GOAL : GameToasts.Kind.TASK;
        ToastSpec spec = GameToasts.advancement(I18n.format("advancements.toast." + type.getName()),
                display.getTitle().getUnformattedText(),
                display.getIcon().isEmpty() ? null : MinuitItems.view(display.getIcon()));
        LOG.info("minuit: themed advancement toast, {}: {}", kind.name().toLowerCase(Locale.ROOT), spec.body());
        return new AdvancementToasts(spec, kind);
    }

    /** One call per frame draws, plays the challenge sound once and answers the game's 5 seconds, as the game does. */
    @Override
    public IToast.Visibility draw(GuiToast toasts, long visibleForMs) {
        GameToasts.drawAdvancement(new GuiDraw(), null, this.spec, this.kind, 0, 0, visibleForMs, 1.0);
        if (!this.playedSound && visibleForMs > 0L) {
            this.playedSound = true;
            if (this.kind == GameToasts.Kind.CHALLENGE) {
                toasts.getMinecraft().getSoundHandler().playSound(
                        PositionedSoundRecord.getRecord(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F));
            }
        }
        return visibleForMs >= 5000L ? IToast.Visibility.HIDE : IToast.Visibility.SHOW;
    }
}
