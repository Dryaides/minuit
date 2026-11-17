package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A party: {@link UnitFrameComponent}s of one size in a column, or in a grid of {@link #columns}, under an optional
 * header, with one member selected. The list lays the frames out, so every mod's party looks the same.
 *
 * <pre>{@code
 * PartyListComponent party = add(new PartyListComponent(at(new Box("party", 8, 8, 110, 0))))
 *         .header("Party").tag("3/4")
 *         .onSelect(i -> target(members.get(i)));
 * party.add(new UnitFrameComponent(new Box("zuri", 0, 0, 0, 0), "Zuri").skin(skins.of(zuri)).bar(0, 0.8F));
 * party.add(new UnitFrameComponent(new Box("tigar", 0, 0, 0, 0), "Tigar").picture(ItemView.of("minecraft:zombie_head")));
 * }</pre>
 *
 * <p>The box's height is ignored: {@code h} follows the header and the rows. The list owns each frame's place,
 * size and {@link UnitFrameComponent#selected} ring; the frames keep their own bars, states and tips. A click on a
 * frame selects it; with the keyboard on the list, the arrows move the selection (Up and Down by a row, Left and
 * Right in a grid), Home and End go to the ends, Enter and Space report the selected member again.
 */
@Incubating
public class PartyListComponent extends BaseComponent {

    /** Incubating. The header row's height. */
    public static final int HEADER_H = 11;
    /** Incubating. A frame's height unless {@link #frameHeight} sets another. */
    public static final int FRAME_H = 22;

    private static final int VEIL = 0xA0;

    private final List<UnitFrameComponent> frames = new ArrayList<>();
    private String header = "";
    private String tag = "";
    private int frameH = FRAME_H;
    private int gap = 2;
    private int columns = 1;
    private int selected = -1;
    private IntConsumer onSelect;

    @Incubating
    public PartyListComponent(Box box) {
        super(box);
        relayout();
    }

    /** Adds {@code frame} at the end; the list sets its box. Returns the frame. */
    @Incubating
    public UnitFrameComponent add(UnitFrameComponent frame) {
        frames.add(frame);
        relayout();
        return frame;
    }

    /** Removes every frame and the selection. */
    @Incubating
    public PartyListComponent clear() {
        frames.clear();
        selected = -1;
        relayout();
        return this;
    }

    @Incubating
    public int size() {
        return frames.size();
    }

    @Incubating
    public UnitFrameComponent frame(int index) {
        return frames.get(index);
    }

    /** A title over the frames, in the quieter ink; empty for none. */
    @Incubating
    public PartyListComponent header(String header) {
        this.header = header == null ? "" : header;
        relayout();
        return this;
    }

    /** A short text at the header's right: "3/4", a zone. Shown only with a header. */
    @Incubating
    public PartyListComponent tag(String tag) {
        this.tag = tag == null ? "" : tag;
        return this;
    }

    /** Every frame's height, 12 at least. */
    @Incubating
    public PartyListComponent frameHeight(int px) {
        this.frameH = Math.max(12, px);
        relayout();
        return this;
    }

    /** Pixels between two frames, both ways. */
    @Incubating
    public PartyListComponent gap(int px) {
        this.gap = Math.max(0, px);
        relayout();
        return this;
    }

    /** Frames side by side in a row before the next row starts; 1, the default, is a column. */
    @Incubating
    public PartyListComponent columns(int columns) {
        this.columns = Math.max(1, columns);
        relayout();
        return this;
    }

    /** Called with the member's index on a click, Enter or Space, and when the arrows move the selection. */
    @Incubating
    public PartyListComponent onSelect(IntConsumer onSelect) {
        this.onSelect = onSelect;
        return this;
    }

    /** Selects member {@code index} without calling back; -1 for none. */
    @Incubating
    public PartyListComponent select(int index) {
        this.selected = index >= 0 && index < frames.size() ? index : -1;
        return this;
    }

    @Incubating
    public int selected() {
        return selected;
    }

    public PartyListComponent active(boolean active) {
        this.active = active;
        return this;
    }

    @Override
    public PartyListComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    private int top() {
        return y + (header.isEmpty() ? 0 : HEADER_H + gap);
    }

    private int frameW() {
        return Math.max(1, (w - (columns - 1) * gap) / columns);
    }

    private int rows() {
        return (frames.size() + columns - 1) / columns;
    }

    /** The top left of cell {@code index}, as {x, y}. */
    int[] cell(int index) {
        return new int[] {x + index % columns * (frameW() + gap), top() + index / columns * (frameH + gap)};
    }

    private void relayout() {
        int rows = rows();
        h = top() - y + rows * frameH + Math.max(0, rows - 1) * gap;
        for (int i = 0; i < frames.size(); i++) {
            UnitFrameComponent f = frames.get(i);
            int[] at = cell(i);
            f.x = at[0];
            f.y = at[1];
            f.w = frameW();
            f.h = frameH;
        }
    }

    /** True for a member the mouse and the arrows can pick: shown and not greyed out. */
    private boolean pickable(int i) {
        UnitFrameComponent f = frames.get(i);
        return f.visible && f.active;
    }

    private int frameAt(double mx, double my) {
        // the list may have moved since its last draw (a scroll box moves only the list)
        relayout();
        for (int i = 0; i < frames.size(); i++) {
            if (pickable(i) && frames.get(i).isOver(mx, my)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The member an arrow lands on from {@code from} in a list of {@code count} in {@code columns}: {@code dx} a
     * column, {@code dy} a row; it stays when the move leaves the list. No selection lands on the first member.
     */
    static int move(int from, int count, int columns, int dx, int dy) {
        if (count <= 0) {
            return -1;
        }
        if (from < 0 || from >= count) {
            return 0;
        }
        int col = from % columns;
        int next = from + dy * columns + dx;
        if (dx != 0 && (col + dx < 0 || col + dx >= columns)) {
            return from;
        }
        return next >= 0 && next < count ? next : from;
    }

    /** As {@link #move}, stepping over members that cannot be picked; stays when none lies that way. */
    private int land(int from, int dx, int dy) {
        int at = from;
        if (at < 0 || at >= frames.size()) {
            return first(0, 1);
        }
        while (true) {
            int next = move(at, frames.size(), columns, dx, dy);
            if (next == at) {
                return from;
            }
            if (pickable(next)) {
                return next;
            }
            at = next;
        }
    }

    /** The first pickable member from {@code start} going by {@code dir}, or -1. */
    private int first(int start, int dir) {
        for (int i = start; i >= 0 && i < frames.size(); i += dir) {
            if (pickable(i)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        relayout();
        Palette p = theme.palette();
        if (!header.isEmpty()) {
            int textY = y + (HEADER_H - RowLook.FONT_H) / 2 + 1;
            int room = w;
            if (!tag.isEmpty()) {
                String shownTag = d.ellipsize(tag, Math.max(0, w / 2));
                int tw = d.width(shownTag);
                d.text(shownTag, x + w - tw + 1, textY, p.textFaint());
                room -= tw + 4;
            }
            d.text(d.ellipsize(header, Math.max(0, room)), x, textY, active ? p.textSoft() : p.textFaint());
        }
        boolean pointing = active && hovered;
        for (int i = 0; i < frames.size(); i++) {
            UnitFrameComponent f = frames.get(i);
            f.selected(i == selected);
            if (pointing && !f.clickable() && pickable(i) && f.isOver(mx, my)) {
                theme.frame().row(d, p, f.x, f.y, f.w, f.h, RowLook.tint(p, 1F));
            }
            f.draw(d, theme, mx, my, delta);
        }
        if (!active) {
            d.fill(x, y, x + w, y + h, Shapes.alpha(FormLook.surface(p), VEIL));
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        relayout();
        for (UnitFrameComponent f : frames) {
            List<String> own = f.visible && f.isOver(mx, my) ? f.tooltipAt(mx, my) : null;
            if (own != null) {
                return own;
            }
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible || !active || button != 0) {
            return false;
        }
        int i = frameAt(mx, my);
        if (i < 0) {
            return false;
        }
        UnitFrameComponent f = frames.get(i);
        if (!f.clickable()) {
            BaseComponent.click();
        }
        pick(i);
        f.mouseClicked(mx, my, button);
        return true;
    }

    private void pick(int i) {
        selected = i;
        if (onSelect != null) {
            onSelect.accept(i);
        }
    }

    @Override
    protected boolean navigable() {
        return active && !frames.isEmpty();
    }

    @Override
    protected boolean activate() {
        if (!active || selected < 0 || selected >= frames.size() || !pickable(selected)) {
            return false;
        }
        BaseComponent.click();
        pick(selected);
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!active || frames.isEmpty()) {
            return false;
        }
        int next;
        switch (key) {
            case UP -> next = land(selected, 0, -1);
            case DOWN -> next = land(selected, 0, 1);
            case LEFT -> next = land(selected, -1, 0);
            case RIGHT -> next = land(selected, 1, 0);
            case HOME -> next = first(0, 1);
            case END -> next = first(frames.size() - 1, -1);
            case ENTER, SPACE -> {
                return activate();
            }
            default -> {
                return false;
            }
        }
        if (next == selected || next < 0) {
            return false;
        }
        pick(next);
        return true;
    }

    @Override
    protected Box focusBox() {
        relayout();
        if (selected >= 0 && selected < frames.size()) {
            UnitFrameComponent f = frames.get(selected);
            return new Box("member", f.x, f.y, f.w, f.h);
        }
        return super.focusBox();
    }
}
