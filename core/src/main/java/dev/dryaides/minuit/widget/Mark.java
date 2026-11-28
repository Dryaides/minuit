package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;

/**
 * What a mark on a scaled instrument looks like. Every instrument that scrolls or sweeps a scale takes marks by slot:
 * {@code mark(slot, value, Mark)}.
 */
@Incubating
public enum Mark {
    /** A limit drawn across the scale (a floor, a never-exceed speed), in the theme's warn colour. */
    LINE,
    /** A caret on the scale's edge (a target, a set speed), in the theme's accent colour. */
    BUG
}
