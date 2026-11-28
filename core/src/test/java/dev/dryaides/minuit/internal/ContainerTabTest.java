package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.internal.port.GamePlatform;
import dev.dryaides.minuit.internal.port.Platform;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerTabTest {

    /** The survival inventory at GUI scale 3 on 1920x1080: 176x166 at (232, 97); the recipe book moves it 77 right. */
    private static final int LEFT = 232;
    private static final int TOP = 97;
    private static final int IMAGE_W = 176;
    private static final int BOOK_SHIFT = 77;
    private static final ClientConfigFile.TabPlace SHOWN = new ClientConfigFile.TabPlace(true, 0, 0);

    /** The tab stands on the container's top edge, inside its width, and goes along with the recipe book. */
    @Test
    void restsOnTheTopEdgeAndFollowsTheRecipeBook() {
        Box tab = ContainerTab.at(SHOWN, LEFT, TOP);
        assertEquals(TOP, tab.y() + tab.h());
        assertTrue(tab.x() >= LEFT && tab.x() + tab.w() <= LEFT + IMAGE_W / 2,
                "left half of the edge, clear of Inventory Profiles Next's top right buttons");
        Box shifted = ContainerTab.at(SHOWN, LEFT + BOOK_SHIFT, TOP);
        assertEquals(tab.x() + BOOK_SHIFT, shifted.x());
        assertEquals(tab.y(), shifted.y());
    }

    /** A screen as tall as the window leaves no room above: no tab rather than one cut off. */
    @Test
    void noTabWithoutRoomAbove() {
        assertNull(ContainerTab.at(SHOWN, LEFT, 4));
        assertNull(ContainerTab.at(new ClientConfigFile.TabPlace(false, 0, 0), LEFT, TOP));
    }

    /** A file with no containerTab leaves the tab hidden. The player's offset and hide come from the file. */
    @Test
    void fileKeysPlaceTheTab() {
        assertEquals(ClientConfigFile.TabPlace.DEFAULT, ClientConfigFile.parse("{\"mods\": {}}").get(dev.dryaides.minuit.internal.ContainerTab.KEY));
        ClientConfigFile.TabPlace moved = ClientConfigFile.parse(
                "{\"containerTab\": {\"offsetX\": 40, \"offsetY\": -2}}").get(dev.dryaides.minuit.internal.ContainerTab.KEY);
        assertTrue(moved.shown());
        Box tab = ContainerTab.at(moved, LEFT, TOP);
        assertEquals(TOP - 2, tab.y() + tab.h());
        assertFalse(ClientConfigFile.parse("{\"containerTab\": {\"shown\": false}}").get(dev.dryaides.minuit.internal.ContainerTab.KEY).shown());
    }

    /**
     * minuit alone, a 2.x file that left the tab where 2.1 drew it: the inventory opens, and a click where that tab
     * stood stays the game's. A drawn tab would have needed the null {@code Draw}.
     */
    @Test
    void defaultSetupLeavesNoTabToClick(@TempDir Path game) throws IOException {
        Files.createDirectories(game.resolve("config"));
        Files.writeString(game.resolve("config").resolve("minuit-client.json"), """
                {
                  "mods": {},
                  "reducedMotion": false,
                  "containerTab": {
                    "shown": true,
                    "offsetX": 0,
                    "offsetY": 0
                  },
                  "itemTips": "game",
                  "wholeGame": false
                }
                """);
        Platform.install(new GamePlatform() {
            @Override
            public Path gameDir() {
                return game;
            }
        });
        Object inventory = new Object();
        ContainerTab.draw(inventory, null, 0, 0, LEFT, TOP, 0, 0);
        Box tab21 = ContainerTab.at(SHOWN, LEFT, TOP);
        assertFalse(ContainerTab.click(inventory, LEFT, TOP, tab21.x() + tab21.w() / 2.0, tab21.y() + tab21.h() / 2.0));
    }
}
