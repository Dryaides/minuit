package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphLayoutTest {

    private static List<GraphLayout.Item> free(String... ids) {
        List<GraphLayout.Item> items = new ArrayList<>();
        for (String id : ids) {
            items.add(new GraphLayout.Item(id, Float.NaN, Float.NaN, 24));
        }
        return items;
    }

    private static List<String[]> links(String... pairs) {
        List<String[]> out = new ArrayList<>();
        for (String p : pairs) {
            out.add(p.split(">"));
        }
        return out;
    }

    /**
     * Design section 9 lot 5, on a 15-quest chapter laid out to the right: every link runs to a later layer (its
     * dependent stands further right), and no two node boxes overlap. One quest is fixed where the free ones would go.
     */
    @Test
    void linksRunForwardAndBoxesNeverOverlap() {
        List<GraphLayout.Item> items = free("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n");
        items.add(new GraphLayout.Item("fixed", 48F, 0F, 32));
        List<String[]> links = links("a>b", "a>c", "b>d", "c>d", "d>e", "d>f", "e>g", "f>g", "c>h", "h>i", "i>j",
                "g>k", "j>k", "a>l", "l>m", "m>n", "b>fixed");
        GraphLayout.layered(GraphLayout.Direction.RIGHT, 16, 32).place(items, links, null);
        Map<String, GraphLayout.Item> by = new HashMap<>();
        for (GraphLayout.Item it : items) {
            by.put(it.id, it);
        }
        assertEquals(48F, by.get("fixed").x, "a fixed node keeps its place");
        for (String[] l : links) {
            if (!l[1].equals("fixed") && !l[0].equals("fixed")) {
                assertTrue(by.get(l[1]).x > by.get(l[0]).x, l[0] + " > " + l[1]);
            }
        }
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                GraphLayout.Item a = items.get(i);
                GraphLayout.Item b = items.get(j);
                float reach = (a.size + b.size) / 2F;
                boolean overlap = Math.abs(a.x - b.x) < reach && Math.abs(a.y - b.y) < reach;
                assertFalse(overlap, a.id + " and " + b.id + " overlap");
            }
        }
    }

    /**
     * Design section 9 lot 5: on a 7-node graph of three layers the crossing count after ordering equals the least
     * one over every order of every layer (brute force: 2! x 3! x 2! = 24 orders).
     */
    @Test
    void sevenNodeOrderReachesTheLeastCrossings() {
        List<GraphLayout.Item> items = free("a", "b", "c", "d", "e", "f", "g");
        List<String[]> links = links("a>e", "b>c", "a>d", "b>e", "c>g", "e>f", "d>f", "d>g");
        List<List<GraphLayout.Item>> layers =
                GraphLayout.layered(GraphLayout.Direction.RIGHT, 16, 32).place(items, links, null);
        Map<String, List<String>> out = new HashMap<>();
        Map<String, GraphLayout.Item> by = new HashMap<>();
        for (GraphLayout.Item it : items) {
            out.put(it.id, new ArrayList<>());
            by.put(it.id, it);
        }
        for (String[] l : links) {
            out.get(l[0]).add(l[1]);
        }
        int got = total(layers, out, by);
        int least = least(layers, 0, out, by);
        assertEquals(least, got);
    }

    private static int total(List<List<GraphLayout.Item>> layers, Map<String, List<String>> out,
            Map<String, GraphLayout.Item> by) {
        int n = 0;
        for (List<GraphLayout.Item> row : layers) {
            n += GraphLayout.crossings(row, out, by);
        }
        return n;
    }

    private static int least(List<List<GraphLayout.Item>> layers, int i, Map<String, List<String>> out,
            Map<String, GraphLayout.Item> by) {
        if (i == layers.size()) {
            return total(layers, out, by);
        }
        List<GraphLayout.Item> row = layers.get(i);
        float[] kept = new float[row.size()];
        for (int k = 0; k < row.size(); k++) {
            kept[k] = row.get(k).order;
        }
        int best = Integer.MAX_VALUE;
        for (int[] perm : perms(row.size())) {
            for (int k = 0; k < row.size(); k++) {
                row.get(k).order = perm[k];
            }
            best = Math.min(best, least(layers, i + 1, out, by));
        }
        for (int k = 0; k < row.size(); k++) {
            row.get(k).order = kept[k];
        }
        return best;
    }

    private static List<int[]> perms(int n) {
        List<int[]> all = new ArrayList<>();
        permute(new int[n], new boolean[n], 0, all);
        return all;
    }

    private static void permute(int[] at, boolean[] used, int k, List<int[]> all) {
        if (k == at.length) {
            all.add(at.clone());
            return;
        }
        for (int v = 0; v < at.length; v++) {
            if (!used[v]) {
                used[v] = true;
                at[k] = v;
                permute(at, used, k + 1, all);
                used[v] = false;
            }
        }
    }

    /** Design section 2: a cycle is broken at the link that closes it, reported, and every node still gets a place. */
    @Test
    void cycleEndsAndIsReported() {
        List<GraphLayout.Item> items = free("a", "b", "c", "d");
        List<String[]> broken = new ArrayList<>();
        GraphLayout.layered(GraphLayout.Direction.DOWN, 8, 16).place(items, links("a>b", "b>c", "c>a", "c>d"),
                broken);
        assertEquals(1, broken.size());
        assertEquals("c", broken.get(0)[0]);
        assertEquals("a", broken.get(0)[1]);
        for (GraphLayout.Item it : items) {
            assertFalse(Float.isNaN(it.x) || Float.isNaN(it.y), it.id);
        }
    }

    /**
     * A skill tree laid out radially, one hub fixed off the layout: every free node stands at its ring's
     * radius, rings grow outward by at least a node plus the gap, siblings own disjoint sectors inside their parent's,
     * and the fixed node does not move.
     */
    @Test
    void radialRingsAndDisjointSectors() {
        List<GraphLayout.Item> items = free("core", "str", "agi", "int", "str2", "str3", "agi2", "agi3", "int2",
                "int3", "ult");
        items.add(new GraphLayout.Item("hub", 300F, -40F, 24));
        List<String[]> links = links("core>str", "core>agi", "core>int", "str>str2", "str2>str3", "agi>agi2",
                "agi2>agi3", "int>int2", "int2>int3", "str3>ult", "agi3>ult", "int3>ult", "core>hub");
        GraphLayout.radial(12, 18).place(items, links, null);
        Map<String, GraphLayout.Item> by = new HashMap<>();
        Map<Integer, Float> ringR = new HashMap<>();
        for (GraphLayout.Item it : items) {
            by.put(it.id, it);
            if (it.id.equals("hub")) {
                continue;
            }
            float r = (float) Math.hypot(it.x, it.y);
            Float seen = ringR.putIfAbsent(it.ring, r);
            if (seen != null) {
                assertEquals(seen, r, 0.01F, it.id + " off its ring");
            }
        }
        assertEquals(0F, ringR.get(0), 0.01F);
        for (int k = 1; ringR.containsKey(k); k++) {
            assertTrue(ringR.get(k) - ringR.get(k - 1) >= 24 + 18 - 0.01F, "ring " + k + " too close");
        }
        String[][] siblings = {{"str", "agi", "int", "hub"}};
        for (String[] group : siblings) {
            for (int a = 0; a < group.length; a++) {
                for (int b = a + 1; b < group.length; b++) {
                    GraphLayout.Item p = by.get(group[a]);
                    GraphLayout.Item q = by.get(group[b]);
                    assertTrue(p.hi <= q.lo + 1e-4F || q.hi <= p.lo + 1e-4F, p.id + " and " + q.id + " overlap");
                }
            }
        }
        String[][] parentOf = {{"str2", "str"}, {"agi3", "agi2"}, {"int3", "int2"}};
        for (String[] pc : parentOf) {
            GraphLayout.Item c = by.get(pc[0]);
            GraphLayout.Item p = by.get(pc[1]);
            assertTrue(c.lo >= p.lo - 1e-4F && c.hi <= p.hi + 1e-4F, pc[0] + " outside " + pc[1]);
        }
        assertEquals(300F, by.get("hub").x);
        assertEquals(-40F, by.get("hub").y);
    }

    /** Two roots share the first ring, opposite halves for equal subtrees, nothing at the centre. */
    @Test
    void radialSeveralRootsOnFirstRing() {
        List<GraphLayout.Item> items = free("a", "b", "a1", "b1");
        GraphLayout.radial(8, 16).place(items, links("a>a1", "b>b1"), null);
        GraphLayout.Item a = items.get(0);
        GraphLayout.Item b = items.get(1);
        assertEquals(1, a.ring);
        assertEquals(Math.hypot(a.x, a.y), Math.hypot(b.x, b.y), 0.01);
        assertTrue(Math.hypot(a.x, a.y) >= 24 + 16 - 0.01);
        assertEquals(0F, a.x + b.x, 0.01F);
        assertEquals(0F, a.y + b.y, 0.01F);
    }

    /** A capstone with prerequisites at angles a and b stands at their circular mean, one ring past them. */
    @Test
    void radialJoinAtCircularMeanOfParents() {
        List<GraphLayout.Item> items = free("r", "p", "q", "s", "j");
        GraphLayout.radial(8, 16).place(items, links("r>p", "r>q", "r>s", "p>j", "q>j"), null);
        GraphLayout.Item p = items.get(1);
        GraphLayout.Item q = items.get(2);
        GraphLayout.Item j = items.get(4);
        double a = Math.atan2(p.y, p.x);
        double b = Math.atan2(q.y, q.x);
        double mean = Math.atan2(Math.sin(a) + Math.sin(b), Math.cos(a) + Math.cos(b));
        assertEquals(mean, Math.atan2(j.y, j.x), 1e-4);
        assertTrue(Math.hypot(j.x, j.y) > Math.hypot(p.x, p.y) + 24);
    }
}
