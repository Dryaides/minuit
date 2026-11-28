package dev.dryaides.minuit.internal;

public enum ItemTips {
    GAME,
    VANILLA,
    THEMED;

    public static final ClientKey<ItemTips> KEY = ClientKey.named("itemTips", GAME, true, ItemTips::parse)
            .askedAs(dev.dryaides.minuit.Feature.GAME_TOOLTIPS, THEMED);

    public static ItemTips parse(String name) {
        if (name != null) {
            for (ItemTips m : values()) {
                if (m.name().equalsIgnoreCase(name)) {
                    return m;
                }
            }
        }
        return null;
    }
}
