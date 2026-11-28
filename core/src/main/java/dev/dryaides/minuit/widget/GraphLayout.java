package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Places the nodes of a {@link NodeGraphComponent} that were given no position. Pure arithmetic over ids, sizes and
 * links; the graph calls it whenever a node waits for a place.
 */
@Incubating
public final class GraphLayout {
    /** The way the links run, from prerequisite to dependent. */
    public enum Direction { RIGHT, DOWN, LEFT, UP }

    private final Direction way;
    private final int gapAcross;
    private final int gapAlong;
    private final boolean radial;

    private GraphLayout(Direction way, int gapAcross, int gapAlong, boolean radial) {
        this.way = way == null ? Direction.RIGHT : way;
        this.radial = radial;
        this.gapAcross = Math.max(0, gapAcross);
        this.gapAlong = Math.max(0, gapAlong);
    }

    /**
     * Layers: each node one layer past its farthest prerequisite (longest path from the roots), a cycle broken at the
     * link that closes it, with a log line. Inside a layer the order comes from two barycentre sweeps, then swaps of
     * neighbours while they remove crossings. Layers stand {@code gapAlong} apart past the largest node, nodes in a
     * layer {@code gapAcross} apart past their sizes.
     */
    public static GraphLayout layered(Direction way, int gapAcross, int gapAlong) {
        return new GraphLayout(way, gapAcross, gapAlong, false);
    }

    /**
     * Rings: one root at the centre, several roots spread on the first ring; each depth (as in {@link #layered}) on its
     * own ring. Each node owns an angular sector sized by the leaves under it, and its children share that sector, so
     * no subtree crosses another. A node with several prerequisites stands one ring past its deepest one, at the
     * circular mean of their angles, moved along its ring off any node already there.
     * Rings stand at least {@code gapAlong} apart past the largest node, and a ring grows until nodes on it stand
     * {@code gapAcross} apart past their sizes. Fixed nodes keep their place.
     */
    public static GraphLayout radial(int gapAcross, int gapAlong) {
        return new GraphLayout(Direction.RIGHT, gapAcross, gapAlong, true);
    }

    static final class Item {
        final String id;
        float x;
        float y;
        final int size;
        int layer;
        float order;
        int ring;
        float lo;
        float hi;

        Item(String id, float x, float y, int size) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.size = size;
        }

        boolean fixed() {
            return !Float.isNaN(x) && !Float.isNaN(y);
        }
    }

    List<List<Item>> place(List<Item> items, List<String[]> links, List<String[]> broken) {
        Map<String, Item> byId = new LinkedHashMap<>();
        for (Item it : items) {
            byId.put(it.id, it);
        }
        Map<String, List<String>> out = new HashMap<>();
        for (String id : byId.keySet()) {
            out.put(id, new ArrayList<>());
        }
        for (String[] l : links) {
            if (byId.containsKey(l[0]) && byId.containsKey(l[1]) && !l[0].equals(l[1])) {
                out.get(l[0]).add(l[1]);
            }
        }
        dropBackEdges(byId, out, broken);
        layer(byId, out);
        int depth = 0;
        for (Item it : byId.values()) {
            depth = Math.max(depth, it.layer + 1);
        }
        List<List<Item>> layers = new ArrayList<>();
        for (int i = 0; i < depth; i++) {
            layers.add(new ArrayList<>());
        }
        for (Item it : byId.values()) {
            layers.get(it.layer).add(it);
        }
        Map<String, List<String>> in = new HashMap<>();
        for (String id : byId.keySet()) {
            in.put(id, new ArrayList<>());
        }
        for (Map.Entry<String, List<String>> e : out.entrySet()) {
            for (String to : e.getValue()) {
                in.get(to).add(e.getKey());
            }
        }
        if (radial) {
            rings(byId, out, in);
            return layers;
        }
        order(layers, out, in, byId);
        position(layers);
        return layers;
    }

    private void rings(Map<String, Item> byId, Map<String, List<String>> out, Map<String, List<String>> in) {
        Map<String, List<Item>> kids = new HashMap<>();
        List<Item> roots = new ArrayList<>();
        List<Item> joins = new ArrayList<>();
        for (Item it : byId.values()) {
            kids.put(it.id, new ArrayList<>());
        }
        for (Item it : byId.values()) {
            List<String> from = in.get(it.id);
            if (from.isEmpty()) {
                roots.add(it);
            } else if (from.size() == 1) {
                kids.get(from.get(0)).add(it);
            } else {
                joins.add(it);
            }
        }
        Map<String, Integer> leaves = new HashMap<>();
        int total = 0;
        for (Item r : roots) {
            total += leaves(r, kids, leaves);
        }
        int shift = roots.size() > 1 ? 1 : 0;
        float at = (float) (-Math.PI / 2);
        float unit = (float) (2 * Math.PI / Math.max(1, total));
        for (Item r : roots) {
            float w = unit * leaves.get(r.id);
            sectors(r, at, at + w, shift, kids, leaves);
            at += w;
        }
        joins.sort((a, b) -> Integer.compare(a.layer, b.layer));
        for (Item j : joins) {
            double sx = 0;
            double sy = 0;
            float w = Float.MAX_VALUE;
            for (String id : in.get(j.id)) {
                Item p = byId.get(id);
                double a = (p.lo + p.hi) / 2.0;
                sx += Math.cos(a);
                sy += Math.sin(a);
                w = Math.min(w, p.hi - p.lo);
            }
            if (Math.hypot(sx, sy) < 1e-4) {
                Item p = byId.get(in.get(j.id).get(0));
                Item q = byId.get(in.get(j.id).get(1));
                sx = Math.cos((p.lo + p.hi) / 2.0) + Math.cos((q.lo + q.hi) / 2.0);
                sy = Math.sin((p.lo + p.hi) / 2.0) + Math.sin((q.lo + q.hi) / 2.0);
            }
            float mean = (float) Math.atan2(sy, sx);
            leaves(j, kids, leaves);
            sectors(j, mean - w / 2F, mean + w / 2F, shift, kids, leaves);
        }
        int deepest = 0;
        int biggest = 1;
        for (Item it : byId.values()) {
            deepest = Math.max(deepest, it.ring);
            biggest = Math.max(biggest, it.size);
        }
        float[] radius = new float[deepest + 1];
        for (Item it : byId.values()) {
            float w = it.hi - it.lo;
            if (it.ring > 0 && w < Math.PI && !joins.contains(it)) {
                radius[it.ring] = Math.max(radius[it.ring], (it.size + gapAcross) / w);
            }
        }
        for (int k = 1; k <= deepest; k++) {
            radius[k] = Math.max(radius[k], radius[k - 1] + biggest + gapAlong);
        }
        List<Item> done = new ArrayList<>();
        List<Item> free = new ArrayList<>();
        for (Item it : byId.values()) {
            (it.fixed() ? done : free).add(it);
        }
        free.sort((a, b) -> Boolean.compare(joins.contains(a), joins.contains(b)));
        for (Item it : free) {
            float r = radius[it.ring];
            double mid = (it.lo + it.hi) / 2.0;
            double step = r > 0 ? (it.size + gapAcross) / (double) r : 0;
            for (int k = 0; k < 2000; k++) {
                int n = (k + 1) / 2 * (k % 2 == 1 ? 1 : -1);
                if (r > 0) {
                    it.x = (float) (r * Math.cos(mid + n * step));
                    it.y = (float) (r * Math.sin(mid + n * step));
                } else {
                    it.x = Math.abs(n) * (it.size + gapAcross);
                    it.y = 0;
                }
                if (!meets(it, done)) {
                    break;
                }
            }
            done.add(it);
        }
    }

    private static int leaves(Item it, Map<String, List<Item>> kids, Map<String, Integer> leaves) {
        int n = 0;
        for (Item k : kids.get(it.id)) {
            n += leaves(k, kids, leaves);
        }
        n = Math.max(1, n);
        leaves.put(it.id, n);
        return n;
    }

    private static void sectors(Item it, float lo, float hi, int shift, Map<String, List<Item>> kids,
            Map<String, Integer> leaves) {
        it.lo = lo;
        it.hi = hi;
        it.ring = it.layer + shift;
        float unit = (hi - lo) / leaves.get(it.id);
        float at = lo;
        for (Item k : kids.get(it.id)) {
            float w = unit * leaves.get(k.id);
            sectors(k, at, at + w, shift, kids, leaves);
            at += w;
        }
    }

    private static void dropBackEdges(Map<String, Item> byId, Map<String, List<String>> out, List<String[]> broken) {
        Map<String, Integer> mark = new HashMap<>();
        for (String root : byId.keySet()) {
            if (mark.containsKey(root)) {
                continue;
            }
            List<String> stack = new ArrayList<>();
            List<Integer> next = new ArrayList<>();
            stack.add(root);
            next.add(0);
            mark.put(root, 1);
            while (!stack.isEmpty()) {
                int top = stack.size() - 1;
                String at = stack.get(top);
                List<String> outs = out.get(at);
                int k = next.get(top);
                if (k >= outs.size()) {
                    mark.put(at, 2);
                    stack.remove(top);
                    next.remove(top);
                    continue;
                }
                next.set(top, k + 1);
                String to = outs.get(k);
                Integer m = mark.get(to);
                if (m == null) {
                    mark.put(to, 1);
                    stack.add(to);
                    next.add(0);
                } else if (m == 1) {
                    outs.remove(k);
                    next.set(top, k);
                    if (broken != null) {
                        broken.add(new String[] {at, to});
                    }
                    System.err.println("[minuit] graph layout: link " + at + " -> " + to + " closes a cycle, laid out"
                            + " as if absent");
                }
            }
        }
    }

    private static void layer(Map<String, Item> byId, Map<String, List<String>> out) {
        Map<String, Integer> indeg = new HashMap<>();
        for (String id : byId.keySet()) {
            indeg.put(id, 0);
        }
        for (List<String> tos : out.values()) {
            for (String to : tos) {
                indeg.merge(to, 1, Integer::sum);
            }
        }
        List<String> ready = new ArrayList<>();
        for (String id : byId.keySet()) {
            byId.get(id).layer = 0;
            if (indeg.get(id) == 0) {
                ready.add(id);
            }
        }
        for (int i = 0; i < ready.size(); i++) {
            Item at = byId.get(ready.get(i));
            for (String to : out.get(at.id)) {
                Item t = byId.get(to);
                t.layer = Math.max(t.layer, at.layer + 1);
                if (indeg.merge(to, -1, Integer::sum) == 0) {
                    ready.add(to);
                }
            }
        }
    }

    private static void order(List<List<Item>> layers, Map<String, List<String>> out, Map<String, List<String>> in,
            Map<String, Item> byId) {
        renumberAll(layers);
        for (int sweep = 0; sweep < 2; sweep++) {
            for (int i = 1; i < layers.size(); i++) {
                byBarycentre(layers.get(i), in, byId);
            }
            for (int i = layers.size() - 2; i >= 0; i--) {
                byBarycentre(layers.get(i), out, byId);
            }
        }
        boolean better = true;
        for (int pass = 0; better && pass < 20; pass++) {
            better = false;
            for (int i = 0; i < layers.size(); i++) {
                List<Item> row = layers.get(i);
                for (int j = 0; j + 1 < row.size(); j++) {
                    int before = crossingsAround(layers, i, out, byId);
                    Collections.swap(row, j, j + 1);
                    renumber(row);
                    if (crossingsAround(layers, i, out, byId) < before) {
                        better = true;
                    } else {
                        Collections.swap(row, j, j + 1);
                        renumber(row);
                    }
                }
            }
        }
    }

    private static void renumberAll(List<List<Item>> layers) {
        for (List<Item> row : layers) {
            renumber(row);
        }
    }

    private static void renumber(List<Item> row) {
        for (int j = 0; j < row.size(); j++) {
            row.get(j).order = j;
        }
    }

    private static void byBarycentre(List<Item> row, Map<String, List<String>> links, Map<String, Item> byId) {
        Map<Item, Float> key = new HashMap<>();
        for (Item it : row) {
            List<String> near = links.get(it.id);
            if (near.isEmpty()) {
                key.put(it, it.order);
                continue;
            }
            float sum = 0F;
            for (String id : near) {
                sum += byId.get(id).order;
            }
            key.put(it, sum / near.size());
        }
        row.sort((a, b) -> {
            int c = Float.compare(key.get(a), key.get(b));
            return c != 0 ? c : Float.compare(a.order, b.order);
        });
        renumber(row);
    }

    private static int crossingsAround(List<List<Item>> layers, int i, Map<String, List<String>> out,
            Map<String, Item> byId) {
        int n = 0;
        if (i > 0) {
            n += crossings(layers.get(i - 1), out, byId);
        }
        if (i + 1 < layers.size()) {
            n += crossings(layers.get(i), out, byId);
        }
        return n;
    }

    static int crossings(List<Item> row, Map<String, List<String>> out, Map<String, Item> byId) {
        List<float[]> ends = new ArrayList<>();
        for (Item a : row) {
            for (String to : out.get(a.id)) {
                Item b = byId.get(to);
                if (b.layer == a.layer + 1) {
                    ends.add(new float[] {a.order, b.order});
                }
            }
        }
        int n = 0;
        for (int p = 0; p < ends.size(); p++) {
            for (int q = p + 1; q < ends.size(); q++) {
                float[] e = ends.get(p);
                float[] f = ends.get(q);
                if ((e[0] - f[0]) * (e[1] - f[1]) < 0) {
                    n++;
                }
            }
        }
        return n;
    }

    private void position(List<List<Item>> layers) {
        int biggest = 1;
        for (List<Item> row : layers) {
            for (Item it : row) {
                biggest = Math.max(biggest, it.size);
            }
        }
        float pitch = biggest + gapAlong;
        List<Item> done = new ArrayList<>();
        for (List<Item> row : layers) {
            for (Item it : row) {
                if (it.fixed()) {
                    done.add(it);
                }
            }
        }
        for (int i = 0; i < layers.size(); i++) {
            List<Item> row = layers.get(i);
            float span = -gapAcross;
            for (Item it : row) {
                span += it.size + gapAcross;
            }
            float at = -span / 2F;
            for (Item it : row) {
                float along = i * pitch;
                float across = at + it.size / 2F;
                at += it.size + gapAcross;
                if (it.fixed()) {
                    continue;
                }
                put(it, along, across);
                for (int guard = 0; guard < 1000 && meets(it, done); guard++) {
                    across += it.size + gapAcross;
                    put(it, along, across);
                }
                done.add(it);
            }
        }
    }

    private void put(Item it, float along, float across) {
        switch (way) {
            case RIGHT -> { it.x = along; it.y = across; }
            case LEFT -> { it.x = -along; it.y = across; }
            case DOWN -> { it.x = across; it.y = along; }
            case UP -> { it.x = across; it.y = -along; }
        }
    }

    private boolean meets(Item it, List<Item> others) {
        for (Item o : others) {
            float reach = (it.size + o.size) / 2F + gapAcross / 2F;
            if (Math.abs(it.x - o.x) < reach && Math.abs(it.y - o.y) < reach) {
                return true;
            }
        }
        return false;
    }
}
