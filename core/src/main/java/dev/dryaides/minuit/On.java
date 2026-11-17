package dev.dryaides.minuit;

/**
 * The state of a widget an {@link Effect} follows: it eases in while the state holds and back out when it ends, from
 * wherever it is. See {@link BaseComponent#effect}.
 */
@Incubating
public enum On {
    /** The pointer is on the widget and the widget is active. */
    HOVER,
    /** A press is held on the widget, under the pointer; see {@link BaseComponent#effectPressed}. */
    PRESS,
    /** The keyboard is on the widget. */
    FOCUS,
    /** The widget is the chosen one; see {@link BaseComponent#effectSelected}. */
    SELECTED,
    /** The widget is not active. */
    DISABLED,
    /**
     * Once, when the widget is added to a panel, made visible by {@link BaseComponent#visible(boolean)}, given this
     * effect, or asked by {@link BaseComponent#appear}. It takes no pointer and no keyboard stop until the effect ends.
     * Runs {@link Effects#fade} and {@link Effects#slide}.
     */
    APPEAR,
    /**
     * Once, when the widget is hidden by {@link BaseComponent#visible(boolean)} or {@link BaseComponent#disappear}, or
     * removed by {@link PanelComponent#remove}: it is still drawn until the effect ends, takes no input meanwhile, and
     * a removed one leaves the panel then. Writing the {@code visible} field skips it. Runs {@link Effects#fade} and
     * {@link Effects#slide}.
     */
    DISAPPEAR
}
