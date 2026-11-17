package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import java.util.ArrayList;
import java.util.List;

/**
 * The links a component drew this frame, in screen coordinates: draws link lines with a hover ink, then answers
 * which URL is under the pointer for the tooltip and the click. Shared by every component that shows links.
 */
final class LinkAreas {

    private static final int LINE = 10;

    private record Area(int x0, int y0, int x1, int y1, String url) {
        boolean contains(double mx, double my) {
            return mx >= this.x0 && mx < this.x1 && my >= this.y0 && my < this.y1;
        }
    }

    private final List<Area> areas = new ArrayList<>();

    void clear() {
        this.areas.clear();
    }

    /**
     * Draws one line at {@code x, y} and records its links; the link under ({@code mx}, {@code my}) takes the
     * hover ink when {@code hovered}.
     */
    void line(Draw d, RichText line, int x, int y, int base, int linkInk, int under, int mx, int my, boolean hovered) {
        int from = this.areas.size();
        int pen = x;
        for (RichText.Run run : line.runs()) {
            int rw = d.styledWidth(run.text(), run.style());
            if (run.link() != null) {
                this.areas.add(new Area(pen, y - 1, pen + rw, y + LINE, run.link()));
            }
            pen += rw;
        }
        String hot = null;
        for (int i = from; hovered && hot == null && i < this.areas.size(); i++) {
            if (this.areas.get(i).contains(mx, my)) {
                hot = this.areas.get(i).url();
            }
        }
        d.rich(line, x, y, base, linkInk, under, hot, hot == null ? linkInk : hoverInk(linkInk, base));
    }

    /** The link ink pulled halfway to the text ink: lighter on a dark panel, darker on a light one. */
    private static int hoverInk(int linkInk, int base) {
        return Shapes.mix(linkInk, base, 0.45F);
    }

    String at(double mx, double my) {
        for (Area area : this.areas) {
            if (area.contains(mx, my)) {
                return area.url();
            }
        }
        return null;
    }

    /** Opens the link under the pointer through the host's opener; false when there is none. */
    boolean open(double mx, double my) {
        String url = at(mx, my);
        if (url == null) {
            return false;
        }
        BaseComponent.click();
        HostState.links().open(url);
        return true;
    }
}
