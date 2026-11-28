package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.widget.HudMode;

import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.widget.ItemPickerComponent;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.widget.RichTextComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.UiSound;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.LongSupplier;

public final class HostState {

    public static final int FACE_OPACITY_DEFAULT = 80;
    public static final int FACE_OPACITY_MIN = 0;
    public static final int FACE_OPACITY_MAX = 100;
    public static final int FULL_SCREEN_DIM_DEFAULT = 75;
    public static final int FULL_SCREEN_DIM_MIN = 0;
    public static final int FULL_SCREEN_DIM_MAX = 100;

    public static final ClientKey<Boolean> REDUCED_MOTION = ClientKey.flag("reducedMotion", false, false);
    public static final ClientKey<MotionStyle> MOTION = ClientKey.named("motion", null, false, MotionStyle::parse);
    public static final ClientKey<HudMode> HUD_MODE = new ClientKey<>("hudMode", HudMode.FULL, true,
            v -> v instanceof String s && !s.equalsIgnoreCase(HudMode.HIDDEN.name()) ? parseHudMode(s) : null,
            m -> (m == HudMode.HIDDEN ? HudMode.FULL : m).name().toLowerCase(java.util.Locale.ROOT));
    public static final ClientKey<Integer> FACE_OPACITY = ClientKey.number("faceOpacity", FACE_OPACITY_DEFAULT,
            FACE_OPACITY_MIN, FACE_OPACITY_MAX);
    public static final ClientKey<Boolean> FULL_SCREEN_BLUR = ClientKey.flag("fullScreenBlur", true, false);
    public static final ClientKey<Integer> FULL_SCREEN_DIM = ClientKey.number("fullScreenDim", FULL_SCREEN_DIM_DEFAULT,
            FULL_SCREEN_DIM_MIN, FULL_SCREEN_DIM_MAX);
    public static final ClientKey<String> BACKGROUND = ClientKey.text("background");
    public static final ClientKey<Boolean> PEEK_ON_DRAG = ClientKey.flag("peekOnDrag", true, false);

    private static HudMode parseHudMode(String name) {
        for (HudMode m : HudMode.values()) {
            if (m.name().equalsIgnoreCase(name)) {
                return m;
            }
        }
        return null;
    }

    private static volatile UiSound sound = UiSound.NONE;
    private static volatile LongSupplier clock = System::currentTimeMillis;
    private static volatile BooleanSupplier paused = () -> false;
    private static volatile boolean reducedMotion;
    private static volatile int uiScaleSteps;
    private static volatile long framebuffer;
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
    private static volatile int features;
    private static volatile SettingsStore settings = SettingsStore.memory();
    private static volatile HudPlaces hudPlaces = HudPlaces.memory();

    private static volatile ColorProfiles colors = ColorProfiles.memory();

    private HostState() {
    }

    public static ColorProfiles colors() {
        return colors;
    }

    public static void colors(ColorProfiles profiles) {
        colors = java.util.Objects.requireNonNull(profiles);
        ThemeGeneration.bump();
    }

    public static SettingsStore settings() {
        return settings;
    }

    public static void settings(SettingsStore store) {
        settings = java.util.Objects.requireNonNull(store);
    }

    public static HudPlaces hudPlaces() {
        return hudPlaces;
    }

    public static void hudPlaces(HudPlaces places) {
        hudPlaces = java.util.Objects.requireNonNull(places);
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

    public static boolean paused() {
        return paused.getAsBoolean();
    }

    public static void paused(BooleanSupplier now) {
        paused = now;
    }

    public static void feed(String lang, BooleanSupplier pausedNow) {
        language(lang);
        paused(pausedNow);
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

    public static void framebuffer(int width, int height) {
        framebuffer = ((long) width << 32) | (height & 0xFFFFFFFFL);
    }

    public static int framebufferWidth() {
        return (int) (framebuffer >>> 32);
    }

    public static int framebufferHeight() {
        return (int) framebuffer;
    }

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

    public static boolean on(Feature feature) {
        return (features & 1 << feature.ordinal()) != 0;
    }

    public static void features(java.util.Set<Feature> on) {
        int bits = 0;
        for (Feature f : on) {
            bits |= 1 << f.ordinal();
        }
        features = bits;
    }

    public static ItemTips itemTips() {
        return itemTips;
    }

    public static void itemTips(ItemTips now) {
        itemTips = now == null ? ItemTips.THEMED : now;
    }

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

    public record FullScreenLook(int faceOpacity, int dim, boolean blur, String background) {
        public static final FullScreenLook DEFAULT = new FullScreenLook(FACE_OPACITY_DEFAULT,
                FULL_SCREEN_DIM_DEFAULT, true, null);
    }

    public static FullScreenLook fullScreen() {
        return fullScreen;
    }

    public static void fullScreen(FullScreenLook now) {
        fullScreen = now == null ? FullScreenLook.DEFAULT : now;
    }

    public static Function<String, Theme> hudThemes() {
        return hudThemes;
    }

    public static void hudThemes(Function<String, Theme> now) {
        hudThemes = now;
    }
}
