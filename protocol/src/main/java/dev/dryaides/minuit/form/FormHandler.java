package dev.dryaides.minuit.form;

/**
 * What a server does with a player's screen. Every call comes after {@link FormSession} has checked
 * the input against the form as sent and stored it, so {@link FormSession#value} already reads the
 * new value.
 */
public interface FormHandler {

    default void changed(FormSession session, String id, Value value) {
    }

    /**
     * A piece the player dropped on a {@code footprints} grid. Nothing is stored: the handler answers with
     * {@link FormSession#pieces}, the old pieces when it refuses the move.
     */
    default void moved(FormSession session, String id, dev.dryaides.minuit.wire.FootprintWire.Move move) {
    }

    default void pressed(FormSession session, String id) {
    }

    /**
     * A press that carries the total the player confirmed, as a cart's checkout does; {@code confirmed}
     * is {@link dev.dryaides.minuit.wire.InputMessage#NONE} when the client sent none.
     */
    default void pressed(FormSession session, String id, long confirmed) {
        pressed(session, id);
    }

    default void closed(FormSession session, CloseReason why) {
    }
}
