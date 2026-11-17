package dev.dryaides.minuit;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Pictures that replace the look of the frame's parts: a button, a panel, a well, a slot, a tab, or any part an
 * image family names ({@code "header"}, {@code "section"}, {@code "popup"}, {@code "toast"}, {@code "track"},
 * {@code "button.primary"} ...). Set it on one component with {@link BaseComponent#skin(Skin)} or on a whole theme
 * with {@link Theme#withSkin(Skin)}; a part with no picture keeps the theme's look.
 *
 * <p>A picture tinted {@link Picture#FACE} takes the colour the part is drawn with (role, hover, disabled), so one
 * greyscale texture wears every palette and state. Labels on a skinned button or tab pick their ink by contrast
 * against the picture's average colour.
 *
 * <p>Immutable: each setter returns a new skin.
 */
@Incubating
public final class Skin {
    private final Picture any;
    private final Map<String, Picture> parts;

    private Skin(Picture any, Map<String, Picture> parts) {
        this.any = any;
        this.parts = parts;
    }

    /**
     * One picture for whichever part the component draws: a button's plate, a panel's back. On a panel it dresses
     * the panel only; its children keep their own parts (set those with {@link #button}, {@link #slot} ...).
     */
    public static Skin of(Picture any) {
        return new Skin(any, Collections.<String, Picture>emptyMap());
    }

    /** A skin with no picture yet, to fill part by part. */
    public static Skin parts() {
        return new Skin(null, Collections.<String, Picture>emptyMap());
    }

    public Skin button(Picture rest) {
        return part("button", rest);
    }

    /**
     * A button picture per state; null keeps {@code rest}. The hover picture fades in over the rest one as the
     * pointer comes; pressed shows while held down, disabled while the button is off.
     */
    public Skin button(Picture rest, Picture hover, Picture pressed, Picture disabled) {
        return part("button", rest).part("button.hover", hover).part("button.pressed", pressed)
                .part("button.disabled", disabled);
    }

    public Skin panel(Picture p) {
        return part("panel", p);
    }

    /** Wells and text fields. */
    public Skin well(Picture p) {
        return part("well", p);
    }

    /** An 18 by 18 inventory slot; {@code hover} null keeps {@code rest}. */
    public Skin slot(Picture rest, Picture hover) {
        return part("slot", rest).part("slot.hover", hover);
    }

    /** A tab; {@code selected} null keeps {@code rest}. */
    public Skin tab(Picture rest, Picture selected) {
        return part("tab", rest).part("tab.selected", selected);
    }

    /** Any part by its image family name; null removes it. */
    public Skin part(String name, Picture p) {
        Map<String, Picture> copy = new HashMap<>(this.parts);
        if (p == null) {
            copy.remove(name);
        } else {
            copy.put(name, p);
        }
        return new Skin(this.any, Collections.unmodifiableMap(copy));
    }

    /** The picture for {@code name}, else the one for {@code fallback}, else the {@link #of} picture; null if none. */
    Picture find(String name, String fallback) {
        Picture p = this.parts.get(name);
        if (p == null && fallback != null) {
            p = this.parts.get(fallback);
        }
        return p != null ? p : this.any;
    }

    /** The picture for a state of a part, or null: no fallback. */
    Picture exact(String name) {
        return this.parts.get(name);
    }

    /** What a panel hands its children: the named parts, not the {@link #of} picture. */
    Skin inherited() {
        return this.any == null ? this : this.parts.isEmpty() ? null : new Skin(null, this.parts);
    }
}
