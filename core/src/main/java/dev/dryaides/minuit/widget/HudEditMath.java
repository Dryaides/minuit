package dev.dryaides.minuit.widget;

final class HudEditMath {

    static final int SNAP = 4;
    static final int NONE = Integer.MIN_VALUE;

    private HudEditMath() {
    }

    static int labelY(int y, int h, int sh) {
        int below = y + h + 2;
        return below + 9 <= sh ? below : Math.max(0, y - 11);
    }

    static HudAnchor anchorAt(int x, int y, int sw, int sh) {
        int column = Math.max(0, Math.min(2, sw <= 0 ? 0 : x * 3 / sw));
        int row = Math.max(0, Math.min(2, sh <= 0 ? 0 : y * 3 / sh));
        return HudAnchor.values()[row * 3 + column];
    }

    static void snap(int x, int y, int w, int h, int sw, int sh, int[] boxes, int n, int[] out) {
        int[] best = {0, NONE, Integer.MAX_VALUE};
        axis(x, w, sw, y, h, boxes, n, 0, best);
        out[0] = x + (best[1] == NONE ? 0 : best[0]);
        out[2] = best[1];
        best[1] = NONE;
        best[2] = Integer.MAX_VALUE;
        axis(y, h, sh, x, w, boxes, n, 1, best);
        out[1] = y + (best[1] == NONE ? 0 : best[0]);
        out[3] = best[1];
    }

    private static void axis(int at, int size, int screen, int across, int acrossSize, int[] boxes, int n, int k, int[] best) {
        offer(at, HudAnchor.MARGIN - at, HudAnchor.MARGIN, best);
        offer(at + size - (screen - HudAnchor.MARGIN), screen - HudAnchor.MARGIN - size - at, screen - HudAnchor.MARGIN, best);
        int mid = screen / 2;
        offer(at + size / 2 - mid, mid - size / 2 - at, mid, best);
        for (int i = 0; i < n; i++) {
            int lo = boxes[4 * i + k];
            int hi = boxes[4 * i + 2 + k];
            int acrossLo = boxes[4 * i + 1 - k];
            int acrossHi = boxes[4 * i + 3 - k];
            int reach = SNAP + HudLayer.GAP;
            if (across < acrossHi + reach && across + acrossSize > acrossLo - reach) {
                offer(at - hi, hi + HudLayer.GAP - at, hi, best);
                offer(at + size - lo, lo - HudLayer.GAP - size - at, lo, best);
            }
            offer(at - lo, lo - at, lo, best);
            offer(at + size - hi, hi - size - at, hi, best);
        }
    }

    private static void offer(int distance, int move, int line, int[] best) {
        if (Math.abs(distance) <= SNAP && Math.abs(move) < best[2]) {
            best[0] = move;
            best[1] = line;
            best[2] = Math.abs(move);
        }
    }
}
