package dev.dryaides.minuit;

import dev.dryaides.minuit.widget.KbdComponent;
import dev.dryaides.minuit.widget.MouseGlyph;
import java.util.List;

/** One key binding of the game or a mod, as a key binding field shows and changes it. */
public interface KeyBinding {

    /** The bound key in the player's language, such as "R", "Ctrl + M" or "Mouse Button 4". */
    String keyName();

    /**
     * The mouse button the binding is on (0 left, 1 right, 2 middle, more for the side buttons), or -1 when it is on
     * a key or unbound. A {@link KbdComponent} draws buttons 0 to 2 as the {@link MouseGlyph}.
     */
    default int mouseButton() {
        return -1;
    }

    boolean isDefault();

    /** Names of the other bindings on the same key and the full modifier mask. */
    List<String> conflicts();

    /**
     * True when {@link #bind} keeps {@link KeyPress#modifier}: NeoForge and Forge bindings. A binding that
     * returns false gets presses without a modifier, so it never shows a combo it does not hold.
     */
    default boolean supportsModifiers() {
        return false;
    }

    /**
     * True when {@link #bind} keeps every modifier of {@link KeyPress#mods}, Meta included. A binding that
     * only {@linkplain #supportsModifiers supports one} (NeoForge, Forge) gets at most one of Ctrl, Shift, Alt.
     */
    default boolean supportsMultipleModifiers() {
        return false;
    }

    void bind(KeyPress key);

    void unbind();

    void reset();

    /**
     * Incubating. What the binding holds now (key, mouse button, modifiers) as a value {@link #restore} takes back:
     * equal values for the same bind. Null, the default, when the host cannot tell; an undo then leaves the binding.
     */
    @Incubating
    default Object state() {
        return null;
    }

    /** Incubating. Binds again what a {@link #state} taken earlier held; null does nothing. */
    @Incubating
    default void restore(Object state) {
    }
}
