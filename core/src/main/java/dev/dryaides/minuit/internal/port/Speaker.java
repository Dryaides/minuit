package dev.dryaides.minuit.internal.port;

public record Speaker(double x, double y, double z, double eyeHeight, double bbHeight,
                      boolean alive, boolean showsName, boolean player, boolean camera) {
}
