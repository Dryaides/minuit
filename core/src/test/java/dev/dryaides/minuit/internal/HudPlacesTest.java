package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.HudAnchor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudPlacesTest {

    private static final String OTHER = "\"gone\":{\"dial\":{\"anchor\":\"center\",\"dx\":3,\"dy\":-7,\"scale\":2,\"note\":\"kept\"}}";
    private static final String PLAYER = "{\"version\":1,\"mods\":{" + OTHER
            + ",\"roundearth\":{\"keys\":{\"hidden\":false}}}}";
    private static final String PACK = "{\"version\":1,\"mods\":{\"roundearth\":{\"keys\":{\"hidden\":true},"
            + "\"horizon\":{\"anchor\":\"top_right\",\"dx\":-4,\"dy\":30,\"scale\":1}}}}";

    @Test
    void thePlayersFieldsWinThePacksFillTheRest() {
        HudPlaces places = HudPlaces.of(PLAYER, PACK);
        assertFalse(places.get("roundearth", "keys").hides());
        HudPlaces.Place horizon = places.get("roundearth", "horizon");
        assertEquals(HudAnchor.TOP_RIGHT, horizon.anchor());
        assertEquals(-4, horizon.dx());
        assertEquals(30, horizon.dy());
        assertEquals(1, horizon.steps());
        assertFalse(places.get("roundearth", "air").placed());
    }

    @Test
    void aRewriteKeepsAnUninstalledModsEntryByteForByte() {
        String[] written = {null};
        HudPlaces places = new HudPlaces(() -> PLAYER, () -> PACK, text -> written[0] = text);
        places.put("roundearth", "horizon", HudPlaces.Place.NONE.at(HudAnchor.BOTTOM_LEFT, 6, -2).hiding(true));
        places.save();
        assertTrue(written[0].contains(OTHER), written[0]);
        HudPlaces again = HudPlaces.of(written[0], PACK);
        HudPlaces.Place horizon = again.get("roundearth", "horizon");
        assertEquals(HudAnchor.BOTTOM_LEFT, horizon.anchor());
        assertEquals(6, horizon.dx());
        assertEquals(-2, horizon.dy());
        assertTrue(horizon.hides());
        // The pack's scale shows through: the player set none.
        assertEquals(1, horizon.steps());
    }
}
