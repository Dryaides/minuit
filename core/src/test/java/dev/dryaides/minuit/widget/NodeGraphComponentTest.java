package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NodeGraphComponentTest {

    private static final class Fills extends Draw {
        final List<int[]> rects = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            rects.add(new int[] {x0, y0, x1, y1});
        }

        @Override protected void string(String text, int x, int y, int argb) { }
        @Override public int width(String text) { return 6 * text.length(); }
        @Override public String cut(String text, int maxWidth) { return text; }
        @Override public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) { }
        @Override protected void pushPose(float x, float y, float scale) { }
        @Override protected void popPose() { }
        @Override public void scissor(int x0, int y0, int x1, int y1) { }
        @Override public void endScissor() { }
        @Override public void tooltip(List<String> lines, int x, int y) { }
    }

    /**
     * Design rule (section 2, margin): after a fit, every node's box lies inside the view less the margin on each
     * side, margin 24 units scaled by the zoom. Three nodes of mixed sizes spread wider than tall.
     */
    @Test
    void fitShowsEveryNodeInsideTheMargin() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 10, 20, 200, 100));
        g.node("a", 0, 0);
        g.node("b", 200, 0);
        g.node("c", 120, -60).size(40);
        g.fit();
        float m = 24 * g.zoom();
        for (NodeGraphComponent.Node n : g.nodes()) {
            float half = n.size() / 2F * g.zoom();
            float sx = g.toScreenX(n.x());
            float sy = g.toScreenY(n.y());
            assertTrue(sx - half >= 10 + m - 1e-3, n.id() + " left");
            assertTrue(sx + half <= 210 - m + 1e-3, n.id() + " right");
            assertTrue(sy - half >= 20 + m - 1e-3, n.id() + " top");
            assertTrue(sy + half <= 120 - m + 1e-3, n.id() + " bottom");
        }
    }

    /**
     * Culling (section 3): a node far right of the view gives no fill at all, while the one in view does. The fake
     * renderer ignores the scissor, so any fill of the far node would land past the box's right edge.
     */
    @Test
    void nodeOutsideTheViewDrawsNothing() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("near", 0, 0);
        g.node("far", 1000, 0);
        g.jumpTo(1F, 0F, 0F);
        Fills d = new Fills();
        g.draw(d, Themes.MINIMALIST, -1, -1, 0F);
        assertEquals(1, g.drawnNodes);
        boolean nearDrawn = false;
        for (int[] r : d.rects) {
            assertTrue(r[0] < 200, "fill at x " + r[0] + " belongs to the far node");
            nearDrawn |= r[0] >= 88 && r[2] <= 112 && r[1] >= 38 && r[3] <= 62;
        }
        assertTrue(nearDrawn, "the node in view is drawn");
    }

    /**
     * ELBOW rule (section 4, as the game's advancement lines): wider than tall, the link leaves the source's right
     * side on its centre row, turns at half way between the centres (x 50), runs down to the target's row and ends
     * on the target's left side. 24-unit nodes at (0, 0) and (100, 40).
     */
    @Test
    void elbowTurnsHalfWayBetweenTheCentres() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        NodeGraphComponent.Node a = g.node("a", 0, 0);
        NodeGraphComponent.Node b = g.node("b", 100, 40);
        float[] xs = new float[4];
        float[] ys = new float[4];
        int n = NodeGraphComponent.path(a, b, NodeGraphComponent.LinkStyle.ELBOW, xs, ys);
        assertEquals(4, n);
        assertArrayEquals(new float[] {12, 50, 50, 88}, xs, 1e-4F);
        assertArrayEquals(new float[] {0, 0, 40, 40}, ys, 1e-4F);
    }

    /** Section 3: the wheel zooms one step in around the pointer, and the graph point under it stays put. */
    @Test
    void wheelKeepsTheGraphPointUnderThePointer() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("a", 0, 0);
        g.node("b", 300, 100);
        g.jumpTo(1F, 100F, 50F);
        float u = g.toGraphX(150);
        float v = g.toGraphY(30);
        assertTrue(g.mouseScrolled(150, 30, 1));
        assertTrue(g.zoom() > 1F, "one step in");
        assertEquals(150F, g.toScreenX(u), 1e-3);
        assertEquals(30F, g.toScreenY(v), 1e-3);
    }

    /**
     * Section 3 hit order: a circle node sits on a straight link. A click inside the circle picks the node, not the
     * link under it; a click in the circle's box corner but outside the circle (14 px from its centre, radius 12)
     * reaches the link.
     */
    @Test
    void nodeIsHitBeforeTheLinkUnderIt() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("a", -80, 10);
        g.node("b", 80, 10);
        g.node("c", 0, 0).shape(NodeGraphComponent.Shape.CIRCLE);
        g.link("a", "b").style(NodeGraphComponent.LinkStyle.STRAIGHT);
        g.jumpTo(1F, 0F, 0F);
        String[] picked = new String[1];
        String[] link = new String[1];
        g.onSelect(id -> picked[0] = id).onLinkClick((f, t) -> link[0] = f + ">" + t);
        g.mouseClicked(100, 60, 0);
        g.mouseReleased(100, 60, 0);
        assertEquals("c", picked[0]);
        assertEquals(null, link[0]);
        g.mouseClicked(110, 60, 0);
        g.mouseReleased(110, 60, 0);
        assertEquals("a>b", link[0]);
    }

    /**
     * Section 3 keyboard travel: Right from a goes to b, linked 100 units right, over c, unlinked but nearer (73
     * units, in the cone): a linked node counts at half its distance.
     */
    @Test
    void rightArrowFollowsTheLink() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("a", 0, 0);
        g.node("b", 100, 0);
        g.node("c", 70, 20);
        g.link("a", "b");
        g.select("a");
        g.focused(true);
        assertTrue(g.keyPressed(InputKey.RIGHT, false));
        assertEquals("b", g.selected());
    }

    private static NodeGraphComponent mixedLinks() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("a", 0, 0);
        g.node("b", 80, 30);
        g.node("c", 80, -40);
        g.node("d", 140, 10);
        g.link("a", "b").style(NodeGraphComponent.LinkStyle.CURVE);
        g.link("a", "c").style(NodeGraphComponent.LinkStyle.STRAIGHT).arrow(NodeGraphComponent.Arrow.MIDDLE);
        g.link("b", "d").dashed(true);
        g.link("c", "d").style(NodeGraphComponent.LinkStyle.CURVE).width(2);
        return g;
    }

    /**
     * Design section 4 (lot 3): link runs are kept per zoom step and replayed under a translate. After a pan by 7 whole
     * GUI px at zoom 2 no link is rasterised again, and the fills are those of a fresh graph drawn at the panned view.
     */
    @Test
    void panByWholePixelsReplaysTheKeptRuns() {
        NodeGraphComponent g = mixedLinks();
        g.jumpTo(2F, 40.25F, 10F);
        g.draw(new Fills(), Themes.MINIMALIST, -1, -1, 0F);
        int built = g.linkRunsBuilt;
        assertTrue(built > 0, "the first draw builds the runs");
        g.jumpTo(2F, 40.25F + 3.5F, 10F);
        Fills panned = new Fills();
        g.draw(panned, Themes.MINIMALIST, -1, -1, 0F);
        assertEquals(built, g.linkRunsBuilt, "no link rasterised again after the pan");
        NodeGraphComponent fresh = mixedLinks();
        fresh.jumpTo(2F, 43.75F, 10F);
        Fills ref = new Fills();
        fresh.draw(ref, Themes.MINIMALIST, -1, -1, 0F);
        assertEquals(ref.rects.size(), panned.rects.size());
        for (int i = 0; i < ref.rects.size(); i++) {
            assertArrayEquals(ref.rects.get(i), panned.rects.get(i), "fill " + i);
        }
    }

    /**
     * Arrow geometry: a head on a 45 degree link points along it. The pixel farthest along the link (the tip) lies on
     * the link's line, and the two pixels farthest across it (the base corners) sit level along the link and
     * either side of the line, each within one pixel.
     */
    @Test
    void headOnADiagonalPointsAlongTheLink() {
        Fills d = new Fills();
        NodeGraphComponent.head(d, 50, 50, 1F, 1F, 0xFFFFFFFF);
        double k = Math.sqrt(0.5);
        double tipAlong = -Double.MAX_VALUE;
        double tipAcross = 0;
        double minAcross = Double.MAX_VALUE;
        double maxAcross = -Double.MAX_VALUE;
        double alongAtMin = 0;
        double alongAtMax = 0;
        int pixels = 0;
        for (int[] r : d.rects) {
            for (int px = r[0]; px < r[2]; px++) {
                for (int py = r[1]; py < r[3]; py++) {
                    double ex = px + 0.5 - 50.5;
                    double ey = py + 0.5 - 50.5;
                    double along = (ex + ey) * k;
                    double across = (ey - ex) * k;
                    pixels++;
                    if (along > tipAlong) {
                        tipAlong = along;
                        tipAcross = across;
                    }
                    if (across < minAcross) {
                        minAcross = across;
                        alongAtMin = along;
                    }
                    if (across > maxAcross) {
                        maxAcross = across;
                        alongAtMax = along;
                    }
                }
            }
        }
        assertTrue(pixels >= 4, "a head, not a dot: " + pixels);
        assertEquals(0, tipAcross, 1.0, "tip on the line");
        assertTrue(tipAlong >= alongAtMin && tipAlong >= alongAtMax, "the base is behind the tip");
        assertEquals(alongAtMin, alongAtMax, 1.0, "base perpendicular to the link");
        assertEquals(0, (minAcross + maxAcross) / 2, 1.0, "base centred on the line");
        assertTrue(maxAcross - minAcross >= 2, "the base spans the line");
    }

    /**
     * Section 3 hit test, mask shapes answer by the mask's alpha: a 16 x 16 ring (solid from radius 4 to 8 texels)
     * on a 32-unit node at zoom 1 is solid from 8 to 16 px round the centre. The centre is the hole, 12 px right of
     * it is the rim, the box corner is outside the ring.
     */
    @Test
    void ringMaskMissesItsHoleAndHitsItsRim() {
        int[] px = new int[16 * 16];
        for (int i = 0; i < px.length; i++) {
            double dx = i % 16 + 0.5 - 8;
            double dy = i / 16 + 0.5 - 8;
            double r = Math.sqrt(dx * dx + dy * dy);
            px[i] = r >= 4 && r <= 8 ? 0xFFFFFFFF : 0;
        }
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 100));
        g.node("ring", 0, 0).size(32).shape(NodeGraphComponent.Shape.mask("ring", 16, 16, px));
        g.jumpTo(1F, 0F, 0F);
        assertEquals(null, g.nodeAt(100.5, 50.5), "hole");
        assertEquals("ring", g.nodeAt(112.5, 50.5), "rim");
        assertEquals(null, g.nodeAt(85, 35), "corner of the box");
    }

    /**
     * Section 3 mini map: a press on the mini map's centre puts the view centre on the centre of the nodes' bounds.
     * Square bounds give a square mini map, a quarter of the 200 px width (50 px), 4 px in from the bottom right
     * corner, so its centre is at (171, 131). The view starts zoomed in on a far corner, so the move is real.
     */
    @Test
    void pressOnTheMiniMapCentreCentresTheBounds() {
        NodeGraphComponent g = new NodeGraphComponent(new Box("g", 0, 0, 200, 160))
                .miniMap(MapViewComponent.Corner.BOTTOM_RIGHT);
        g.node("a", 0, 0);
        g.node("b", 400, 400);
        g.node("c", 100, 300);
        g.jumpTo(2F, 0F, 0F);
        g.mouseClicked(171, 131, 0);
        g.mouseReleased(171, 131, 0);
        assertEquals(200F, g.toGraphX(100), 0.5F);
        assertEquals(200F, g.toGraphY(80), 0.5F);
    }
}
