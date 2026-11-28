package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.HostState;
import java.util.ArrayList;
import java.util.List;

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

    void line(Draw d, TextLayout.Line line, int x, int y, int base, int linkInk, int under, int mx, int my, boolean hovered) {
        int from = this.areas.size();
        List<TextLayout.Placed> runs = line.runs();
        int top = y + line.y();
        for (int i = 0; i < runs.size(); i++) {
            TextLayout.Placed p = runs.get(i);
            String url = p.run().link();
            if (url != null) {
                int x0 = x + p.x();
                int x1 = x0 + d.styledWidth(p.run().text(), p.run().style());
                if (i + 1 < runs.size() && url.equals(runs.get(i + 1).run().link())) {
                    x1 = x + runs.get(i + 1).x();
                }
                this.areas.add(new Area(x0, top - 1, x1, top + LINE, url));
            }
        }
        String hot = null;
        for (int i = from; hovered && hot == null && i < this.areas.size(); i++) {
            if (this.areas.get(i).contains(mx, my)) {
                hot = this.areas.get(i).url();
            }
        }
        d.laidLine(line, x, y, base, linkInk, under, hot, hot == null ? linkInk : hoverInk(linkInk, base));
    }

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
