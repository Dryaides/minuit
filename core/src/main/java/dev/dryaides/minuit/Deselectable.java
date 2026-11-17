package dev.dryaides.minuit;

/**
 * A component holding one selection that the player can clear: a click inside its box that hits no row or cell
 * clears it, and so does a click on empty panel space or Escape when the panel asks for it
 * ({@link PanelComponent#deselectOnEmpty}). Lists, grids, tables, trees and reorder lists do it, on by default;
 * each one takes {@code deselectOnEmpty(false)} to keep its selection and {@code onDeselect(Runnable)} to hear it.
 */
@Incubating
public interface Deselectable {

    /** Clears the selection when the component allows it and holds one, then runs its onDeselect; true if it did. */
    @Incubating
    boolean deselect();

    /** The switch and callback each {@link Deselectable} keeps, so every component clears the same way. */
    final class State {
        boolean on = true;
        Runnable onDeselect;

        /** Runs {@code clear} and the callback when on and {@code held}; true if it did. */
        boolean clear(boolean held, Runnable clear) {
            if (!this.on || !held) {
                return false;
            }
            clear.run();
            if (this.onDeselect != null) {
                this.onDeselect.run();
            }
            return true;
        }
    }
}
