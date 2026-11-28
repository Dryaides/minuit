package dev.dryaides.minuit.paper;

/** Whether the vanilla fallback may show its objective in the player list slot of a scoreboard. */
final class ListSlot {

    private ListSlot() {
    }

    /** {@code holder} is the name of the objective in the list slot now, null when the slot is empty. */
    static boolean mayTake(String holder, String ours) {
        return holder == null || holder.equals(ours);
    }
}
