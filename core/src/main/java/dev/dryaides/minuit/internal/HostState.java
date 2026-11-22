package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.HudMode;

import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.ItemPickerComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.RichTextComponent;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.UiSound;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * The host hooks shared by every mod in the game. Only minuit's host glue and benches write them; mods read them
 * through {@link dev.dryaides.minuit.BaseComponent}'s getters.
 */
public final class HostState {

    private static volatile UiSound sound = UiSound.NONE;
    private static volatile LongSupplier clock = System::currentTimeMillis;
    private static volatile boolean reducedMotion;
    private static volatile int uiScaleSteps;
    private static volatile String language = "en_us";
    private static volatile HudMode hudMode = HudMode.FULL;
    private static volatile ItemTips itemTips = ItemTips.THEMED;
    private static volatile ToastLeave toastLeave = ToastLeave.FADE;
    private static volatile boolean peekOnDrag = true;
    private static volatile MotionStyle screenMotion = MotionStyle.SUBTLE;
    private static volatile MotionStyle playerMotion;
    private static volatile HeldKeys keys = HeldKeys.NONE;
    private static volatile ItemPickerComponent.SortStore sorts = ItemPickerComponent.SortStore.memory();
    private static volatile RichTextComponent.LinkOpener links = url -> { };
    private static volatile FullScreenLook fullScreen = FullScreenLook.DEFAULT;
    private static volatile Function<String, Theme> hudThemes;

    private HostState() {
    }

    public static UiSound sound() {
        return sound;
    }

    public static void sound(UiSound now) {
        sound = now;
    }

    public static LongSupplier clock() {
        return clock;
    }

    public static void clock(LongSupplier now) {
        clock = now;
    }

    public static boolean reducedMotion() {
        return reducedMotion;
    }

    public static void reducedMotion(boolean now) {
        reducedMotion = now;
    }

    public static int uiScaleSteps() {
        return uiScaleSteps;
    }

    public static void uiScaleSteps(int now) {
        uiScaleSteps = now;
    }

    /** The game's language code (en_us, fr_fr), for layout findings; the game host sets it. */
    public static String language() {
        return language;
    }

    public static void language(String now) {
        language = now == null ? "en_us" : now;
    }

    public static HudMode hudMode() {
        return hudMode;
    }

    public static void hudMode(HudMode now) {
        hudMode = now == null || now == HudMode.HIDDEN ? HudMode.FULL : now;
    }

    /** Who draws tooltips; benches keep the theme's popup, the game host sets the player's choice. */
    public static ItemTips itemTips() {
        return itemTips;
    }

    public static void itemTips(ItemTips now) {
        itemTips = now == null ? ItemTips.THEMED : now;
    }

    /** How a toast minuit draws leaves; the game host sets the player's choice. */
    /** False when the player keeps every screen whole while a value is dragged; pushed by the client config. */
    public static boolean peekOnDrag() {
        return peekOnDrag;
    }

    public static void peekOnDrag(boolean now) {
        peekOnDrag = now;
    }

    public static ToastLeave toastLeave() {
        return toastLeave;
    }

    public static void toastLeave(ToastLeave now) {
        toastLeave = now == null ? ToastLeave.FADE : now;
    }

    public static MotionStyle screenMotion() {
        return screenMotion;
    }

    public static void screenMotion(MotionStyle now) {
        screenMotion = now;
    }

    public static MotionStyle playerMotion() {
        return playerMotion;
    }

    public static void playerMotion(MotionStyle now) {
        playerMotion = now;
    }

    public static HeldKeys keys() {
        return keys;
    }

    public static void keys(HeldKeys now) {
        keys = now;
    }

    public static ItemPickerComponent.SortStore sorts() {
        return sorts;
    }

    public static void sorts(ItemPickerComponent.SortStore now) {
        sorts = now;
    }

    public static RichTextComponent.LinkOpener links() {
        return links;
    }

    public static void links(RichTextComponent.LinkOpener now) {
        links = now;
    }

    /**
     * The player's full-screen face opacity and dim (percent), blur and background id (null for none). {@link #DEFAULT}
     * holds what the client config gives with no file.
     */
    public record FullScreenLook(int faceOpacity, int dim, boolean blur, String background) {
        public static final FullScreenLook DEFAULT = new FullScreenLook(ClientConfigFile.Settings.FACE_OPACITY_DEFAULT,
                ClientConfigFile.Settings.FULL_SCREEN_DIM_DEFAULT, true, null);
    }

    public static FullScreenLook fullScreen() {
        return fullScreen;
    }

    public static void fullScreen(FullScreenLook now) {
        fullScreen = now == null ? FullScreenLook.DEFAULT : now;
    }

    /** The theme a HUD part wears by mod id when its layer has no lookup of its own; null until the game host sets it. */
    public static Function<String, Theme> hudThemes() {
        return hudThemes;
    }

    public static void hudThemes(Function<String, Theme> now) {
        hudThemes = now;
    }
}
