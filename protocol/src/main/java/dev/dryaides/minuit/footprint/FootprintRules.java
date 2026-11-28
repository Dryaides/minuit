package dev.dryaides.minuit.footprint;

/** What the grid needs to know about an item. */
public interface FootprintRules<T> {
    /** Unturned size of the item. */
    default Size size(T item) { return Size.ONE; }

    /** Whether the grid takes this item at all. */
    default boolean accepts(T item) { return true; }

    /** Same item and components, room left in the placed stack. */
    default boolean stacks(T held, T placed) { return false; }

    /** Whether this item may be turned a quarter. */
    default boolean turns(T item) { Size s = size(item); return s.w() != s.h(); }
}
