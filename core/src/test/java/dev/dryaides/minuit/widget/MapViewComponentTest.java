package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Picture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MapViewComponentTest {

    private static Picture picture() {
        return Picture.of(new IconArt() {
            @Override
            public int width() {
                return 400;
            }

            @Override
            public int height() {
                return 200;
            }

            @Override
            public void draw(Draw d, int x, int y, int color, float alpha) {
            }
        });
    }

    /**
     * Box 200 x 100 at (10, 20): the fit is 0.5 GUI px per map pixel, so zoom 2 is 1 px per map pixel. With map point
     * (100, 50) in the middle (110, 70), map point (130, 60) is 30 right and 10 down: screen (140, 80), and back.
     */
    @Test
    void mapPointToScreenAndBackAtZoomTwo() {
        MapViewComponent map = new MapViewComponent(new Box("m", 10, 20, 200, 100), picture());
        map.jumpTo(2F, 100F, 50F);
        assertEquals(140F, map.toScreenX(130F), 1e-4);
        assertEquals(80F, map.toScreenY(60F), 1e-4);
        assertEquals(130F, map.toMapX(140), 1e-4);
        assertEquals(60F, map.toMapY(80), 1e-4);
    }

    /**
     * Wrapped 400 wide, centre x 20 at 1 px per map pixel: the box's left edge (screen 10) is 100 map pixels left of
     * the centre, x -80, which is x 320 on the map; a map x of 390 is drawn 30 left of the centre, at screen 80.
     */
    @Test
    void wrapFoldsAPointPastTheLeftEdge() {
        MapViewComponent map = new MapViewComponent(new Box("m", 10, 20, 200, 100), picture()).wrap(true);
        map.jumpTo(2F, 20F, 100F);
        assertEquals(320F, map.toMapX(10), 1e-4);
        assertEquals(80F, map.toScreenX(390F), 1e-4);
        assertEquals(30F, MapViewComponent.wrapX(430F, 400F), 1e-4);
        assertEquals(370F, MapViewComponent.wrapX(-30F, 400F), 1e-4);
    }

    /** Without wrap, at zoom 1 the whole map shows, so any centre asked for comes back to the middle of the map. */
    @Test
    void fitViewKeepsTheMapInTheBox() {
        MapViewComponent map = new MapViewComponent(new Box("m", 0, 0, 200, 100), picture());
        map.jumpTo(1F, 20F, 10F);
        assertEquals(200F, map.centerX(), 1e-4);
        assertEquals(100F, map.centerY(), 1e-4);
    }
}
