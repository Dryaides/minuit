package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Incubating;

/** A click on the aimed {@link WorldTag}: the attack key (left by default) or the use key (right). */
@Incubating
public record WorldClick(WorldTag tag, boolean attack) {

    @Incubating
    public boolean use() {
        return !this.attack;
    }
}
