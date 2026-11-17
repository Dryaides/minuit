package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The "&lt; n/m &gt;" buttons of a paged list: previous and next at the box's ends, the page count between.
 * Pages are numbered from 1 on screen and from 0 in the callbacks. With one page or none it draws nothing and
 * takes no click or key. {@link SlotGridComponent#pager} builds one bound to a grid.
 */
@Incubating
public class PagerComponent extends BaseComponent {

    private final IntSupplier page;
    private final IntSupplier pages;
    private final IntConsumer show;
    private final ButtonComponent prev;
    private final ButtonComponent next;

    /** @param page the page shown, from 0; @param pages how many; @param show asked to show page n, any n */
    public PagerComponent(Box box, IntSupplier page, IntSupplier pages, IntConsumer show) {
        super(box);
        this.page = page;
        this.pages = pages;
        this.show = show;
        this.prev = new ButtonComponent(new Box("prev", 0, 0, 0, 0), "", () -> turn(-1)).icon(Icon.PREV);
        this.next = new ButtonComponent(new Box("next", 0, 0, 0, 0), "", () -> turn(1)).icon(Icon.NEXT);
    }

    private boolean shown() {
        return this.pages.getAsInt() > 1;
    }

    private void turn(int dir) {
        int count = this.pages.getAsInt();
        this.show.accept(Math.floorMod(this.page.getAsInt() + dir, count));
    }

    private void place() {
        int side = this.h;
        this.prev.x = this.x;
        this.next.x = this.x + this.w - side;
        for (ButtonComponent b : List.of(this.prev, this.next)) {
            b.y = this.y;
            b.w = side;
            b.h = this.h;
            b.active = this.active;
        }
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (!shown()) {
            return;
        }
        place();
        this.prev.draw(d, theme, mx, my, this.delta);
        this.next.draw(d, theme, mx, my, this.delta);
        String label = (this.page.getAsInt() + 1) + "/" + this.pages.getAsInt();
        d.centered(label, this.x + this.w / 2, RowLook.textY(this.y, this.h), theme.palette().textSoft());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!shown() || !this.active) {
            return false;
        }
        place();
        return this.prev.mouseClicked(mx, my, button) || this.next.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return this.prev.mouseReleased(mx, my, button) | this.next.mouseReleased(mx, my, button);
    }

    @Override
    public List<BaseComponent> stops() {
        if (!shown() || !this.active) {
            return List.of();
        }
        place();
        return new ArrayList<>(List.of(this.prev, this.next));
    }
}
