package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.HudPlaces;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The HUD editor: the whole screen over the game's HUD, no background. The player drags a part to move it (its anchor
 * becomes the 3x3 cell holding its centre), drags the corner handle or turns the wheel to change its scale by whole
 * GUI-scale steps, right-clicks for Hide, Reset place, Reset size and Reset part. Tab picks the next part, the arrows
 * nudge it (Shift: 10 px), + and - scale it, H hides it, R resets it. Snap is on until the toolbar turns it off; Alt
 * held drags free. Done writes {@code config/minuit-hud.json}; Cancel and Escape put back the places of the opening.
 *
 * <p>The screen draws at the game's GUI scale, not the player's minuit UI scale, so its pixels are the game's.
 */
@Internal
public final class HudEditor extends PanelComponent {

    private static final int GRID = 0x30FFFFFF;
    private static final int SILHOUETTE = 0x50707070;
    private static final int FAINT = 0x60FFFFFF;
    private static final int HANDLE = 5;
    private static final int BAR_W = 196;
    private static final int ROW = 14;

    private final HudLayer layer = HudLayer.main();
    private final HudPlaces places = this.layer.places();
    private final String opened;
    private final float panel;
    private final Function<String, String> modName;
    private final Runnable close;
    private final int screenW;
    private final int screenH;
    private final ContextMenuComponent menu;
    private final DialogComponent resetMod;
    private final DialogComponent resetAll;
    private final List<String> mods = new ArrayList<>();
    private String focus;
    private boolean snap = true;
    private boolean finished;
    private boolean barPlaced;
    private HudPart selected;
    private HudPart dragged;
    private boolean resizing;
    private double grabX;
    private double grabY;
    private final int[] snapped = new int[4];
    private int[] boxes = new int[64];

    /**
     * @param panel   GUI pixels per pixel of this panel: the screen's minuit UI scale, 1 when it draws at the game's
     * @param opened  the places to put back on Cancel, from {@link #opened()} of the editor this one replaces after a
     *                resize; null takes them now
     * @param focus   the mod whose parts the editor opens on, the others dimmed and locked; null for every mod
     * @param modName a mod's display name by id
     * @param close   leaves the editor screen, after Done or Cancel
     */
    public HudEditor(Theme theme, Words words, int screenW, int screenH, float panel, String opened, String focus,
            Function<String, String> modName, Runnable close) {
        super(theme, words, 0, 0);
        this.panel = panel > 0F ? panel : 1F;
        this.opened = opened != null ? opened : this.places.snapshot();
        this.screenW = screenW;
        this.screenH = screenH;
        this.modName = modName == null ? id -> id : modName;
        this.close = close;
        for (HudPart p : this.layer.partArray()) {
            if (!this.mods.contains(p.modId)) {
                this.mods.add(p.modId);
            }
        }
        this.focus = focus != null && this.mods.contains(focus) ? focus : null;
        this.layer.editing(true, this.focus);
        keyboardNav(false);
        add(toolbar());
        this.menu = add(new ContextMenuComponent(bounds(), this));
        this.resetMod = add(DialogComponent.confirmDestructive(bounds(), words.get("minuit.hud.reset_mod"),
                words.get("minuit.hud.reset_mod_confirm"), words.get("minuit.hud.reset"), words.get("minuit.hud.cancel"),
                () -> {
                    if (this.focus != null) {
                        this.places.clear(this.focus);
                    } else {
                        for (String m : this.mods) {
                            this.places.clear(m);
                        }
                    }
                    this.layer.placesChanged();
                }, () -> { }));
        this.resetAll = add(DialogComponent.confirmDestructive(bounds(), words.get("minuit.hud.reset_all"),
                words.get("minuit.hud.reset_all_confirm"), words.get("minuit.hud.reset"), words.get("minuit.hud.cancel"),
                () -> {
                    this.places.clear();
                    this.layer.placesChanged();
                }, () -> { }));
    }

    private WindowComponent toolbar() {
        List<String> labels = new ArrayList<>();
        labels.add(this.words.get("minuit.hud.all"));
        for (String m : this.mods) {
            labels.add(this.modName.apply(m));
        }
        HudEditor editor = this;
        PanelComponent bar = new PanelComponent(this.theme, this.words, 0, 0) {
            {
                add(DropdownComponent.of(new Box("mod", 0, 0, 120, ROW), labels,
                        editor.focus == null ? 0 : editor.mods.indexOf(editor.focus) + 1, i -> editor.focus(i)));
                add(new ToggleComponent(new Box("snap", 126, 0, BAR_W - 126, ROW), editor.words.get("minuit.hud.snap"),
                        editor.snap, on -> editor.snap = on));
                ButtonComponent mod = ButtonComponent.small(new Box("reset_mod", 0, ROW + 4, 0, ROW),
                        editor.words.get("minuit.hud.reset_mod"), editor::askResetMod);
                ButtonComponent all = ButtonComponent.small(new Box("reset_all", 0, ROW + 4, 0, ROW),
                        editor.words.get("minuit.hud.reset_all"), editor::askResetAll);
                ButtonComponent cancel = ButtonComponent.small(new Box("cancel", 0, ROW + 4, 0, ROW),
                        editor.words.get("minuit.hud.cancel"), editor::cancel);
                ButtonComponent done = ButtonComponent.small(new Box("done", 0, ROW + 4, 0, ROW),
                        editor.words.get("minuit.hud.done"), editor::done);
                ButtonComponent.fitRow(new Box("row", 0, ROW + 4, BAR_W, ROW), 3, mod, all, cancel, done);
                add(mod);
                add(all);
                add(cancel);
                add(done);
            }

            @Override
            public int width() {
                return BAR_W;
            }

            @Override
            public int height() {
                return 2 * ROW + 4;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        int w = BAR_W + WindowComponent.chromeWidth();
        int h = bar.height() + WindowComponent.chromeHeight(true, false);
        int x = (this.screenW - w) / 2;
        return new WindowComponent("minuit:hud-editor", bar, new Box("toolbar", x, freeY(x, w, h), 0, 0))
                .title(this.words.get("minuit.hud.title"))
                .within(bounds());
    }

    private int freeY(int x, int w, int h) {
        int[] tries = {4, this.screenH / 4, (this.screenH - h) / 2, this.screenH * 3 / 4 - h};
        float s = s();
        for (int y : tries) {
            boolean free = true;
            for (HudPart p : this.layer.partArray()) {
                if (editable(p) && x < (p.x + p.bw) * s && x + w > p.x * s && y < (p.y + p.bh) * s && y + h > p.y * s) {
                    free = false;
                    break;
                }
            }
            if (free) {
                return y;
            }
        }
        return 4;
    }

    private void focus(int index) {
        this.focus = index <= 0 || index > this.mods.size() ? null : this.mods.get(index - 1);
        this.layer.editing(true, this.focus);
        if (this.selected != null && !this.layer.edits(this.selected)) {
            this.selected = null;
        }
    }

    private void askResetMod() {
        this.resetMod.open(this);
    }

    private void askResetAll() {
        this.resetAll.open(this);
    }

    /** Writes the places and leaves. */
    public void done() {
        if (!this.finished) {
            this.finished = true;
            this.places.save();
            this.layer.editing(false, null);
            this.layer.placesChanged();
        }
        this.close.run();
    }

    /** Puts back the places of the opening and leaves. */
    public void cancel() {
        restore();
        this.close.run();
    }

    private void restore() {
        if (!this.finished) {
            this.finished = true;
            this.places.restore(this.opened);
            this.layer.editing(false, null);
            this.layer.placesChanged();
        }
    }

    @Override
    public void closing() {
        restore();
    }

    @Override
    public int width() {
        return this.screenW;
    }

    @Override
    public int height() {
        return this.screenH;
    }

    /** The places at the opening, for a new editor built after a resize. */
    public String opened() {
        return this.opened;
    }

    private float s() {
        float s = this.layer.scale();
        return (s > 0F ? s : 1F) / this.panel;
    }

    private boolean editable(HudPart p) {
        return p.shown && p.placed && this.layer.edits(p);
    }

    private HudPart partAt(double mx, double my) {
        double lx = mx / s();
        double ly = my / s();
        HudPart[] parts = this.layer.partArray();
        for (int i = parts.length - 1; i >= 0; i--) {
            HudPart p = parts[i];
            if (editable(p) && lx >= p.x && lx < p.x + p.bw && ly >= p.y && ly < p.y + p.bh) {
                return p;
            }
        }
        return null;
    }

    private int handleX(HudPart p) {
        return p.x + p.bw / 2 < this.layer.logicalWidth() / 2 ? p.x + p.bw - HANDLE : p.x;
    }

    private int handleY(HudPart p) {
        return p.y + p.bh / 2 < this.layer.logicalHeight() / 2 ? p.y + p.bh - HANDLE : p.y;
    }

    private boolean onHandle(HudPart p, double mx, double my) {
        double lx = mx / s();
        double ly = my / s();
        int hx = handleX(p);
        int hy = handleY(p);
        return lx >= hx && lx < hx + HANDLE && ly >= hy && ly < hy + HANDLE;
    }

    private String name(HudPart p) {
        String key = "hud." + p.modId + "." + p.id;
        String text = this.words.get(key);
        return text == null || text.equals(key) ? p.id.replace('_', ' ') : text;
    }

    private HudPlaces.Place own(HudPart p) {
        return this.places.own(p.modId, p.id);
    }

    private void put(HudPart p, HudPlaces.Place place) {
        this.places.put(p.modId, p.id, place);
        this.layer.placesChanged();
    }

    private void moveTo(HudPart p, int x, int y) {
        int sw = this.layer.logicalWidth();
        int sh = this.layer.logicalHeight();
        x = Math.max(0, Math.min(x, sw - p.bw));
        y = Math.max(0, Math.min(y, sh - p.bh));
        HudAnchor a = HudEditMath.anchorAt(x + p.bw / 2, y + p.bh / 2, sw, sh);
        put(p, own(p).at(a, x - a.originX(sw, p.bw), y - a.originY(sh, p.bh)));
        p.x = x;
        p.y = y;
    }

    private void scaleBy(HudPart p, int by) {
        setSteps(p, Math.round(p.k * this.layer.effectiveScale()) - this.layer.effectiveScale() + by);
    }

    private void setSteps(HudPart p, int steps) {
        int e = this.layer.effectiveScale();
        steps = Math.max(Math.max(HudPlaces.SCALE_MIN, 1 - e), Math.min(Math.min(HudPlaces.SCALE_MAX, this.layer.largestScale() - e), steps));
        put(p, own(p).scaled(steps == 0 ? null : steps));
    }

    private void toggleHidden(HudPart p) {
        put(p, own(p).hiding(!this.places.get(p.modId, p.id).hides()));
    }

    private void resetPart(HudPart p) {
        put(p, null);
    }

    private List<ContextMenuComponent.Item> itemsFor(HudPart p) {
        boolean hides = this.places.get(p.modId, p.id).hides();
        return List.of(
                ContextMenuComponent.Item.action(this.words.get(hides ? "minuit.hud.show" : "minuit.hud.hide"), () -> toggleHidden(p)),
                ContextMenuComponent.Item.separator(),
                ContextMenuComponent.Item.action(this.words.get("minuit.hud.reset_place"), () -> put(p, own(p).unplaced())),
                ContextMenuComponent.Item.action(this.words.get("minuit.hud.reset_size"), () -> put(p, own(p).scaled(null))),
                ContextMenuComponent.Item.action(this.words.get("minuit.hud.reset_part"), () -> resetPart(p)));
    }

    boolean menuOpen() {
        return this.menu.isOpen();
    }

    private boolean busy() {
        return popupOpen() || this.overlay != null || this.menu.isOpen() || this.resetMod.isOpen() || this.resetAll.isOpen();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        boolean took = super.mouseClicked(mx, my, button);
        // A clicked window comes to the front; the menu and the dialogs must stay after it to open.
        for (BaseComponent last : List.of(this.menu, this.resetMod, this.resetAll)) {
            this.widgets.remove(last);
            this.widgets.add(last);
        }
        if (took) {
            return true;
        }
        HudPart p = partAt(mx, my);
        this.selected = p;
        if (p == null) {
            return false;
        }
        if (button == 1) {
            this.menu.itemsAt((x, y) -> itemsFor(p));
            this.menu.open((int) mx, (int) my);
            return true;
        }
        if (button != 0) {
            return false;
        }
        this.dragged = p;
        this.resizing = onHandle(p, mx, my);
        this.grabX = mx / s() - p.x;
        this.grabY = my / s() - p.y;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        HudPart p = this.dragged;
        if (p == null) {
            return super.mouseDragged(mx, my, button, dx, dy);
        }
        double lx = mx / s();
        double ly = my / s();
        if (this.resizing) {
            int ox = handleX(p) == p.x ? p.x + p.bw : p.x;
            int oy = handleY(p) == p.y ? p.y + p.bh : p.y;
            float want = (float) Math.max(Math.abs(lx - ox) / Math.max(1, p.w), Math.abs(ly - oy) / Math.max(1, p.h));
            int e = this.layer.effectiveScale();
            setSteps(p, Math.round(want * e) - e);
            return true;
        }
        int x = (int) Math.round(lx - this.grabX);
        int y = (int) Math.round(ly - this.grabY);
        this.snapped[2] = HudEditMath.NONE;
        this.snapped[3] = HudEditMath.NONE;
        if (this.snap && !BaseComponent.heldKeys().alt()) {
            int n = collectBoxes(p);
            HudEditMath.snap(x, y, p.bw, p.bh, this.layer.logicalWidth(), this.layer.logicalHeight(), this.boxes, n, this.snapped);
            x = this.snapped[0];
            y = this.snapped[1];
        }
        moveTo(p, x, y);
        return true;
    }

    private int collectBoxes(HudPart dragged) {
        VanillaHud v = this.layer.vanilla();
        v.reserve();
        HudPart[] parts = this.layer.partArray();
        int need = 4 * (v.count() + parts.length);
        if (this.boxes.length < need) {
            this.boxes = new int[need];
        }
        float s = this.layer.scale() > 0F ? this.layer.scale() : 1F;
        int n = 0;
        for (int i = 0; i < v.count(); i++) {
            int b = 4 * n++;
            this.boxes[b] = (int) Math.floor(v.x0(i) / s);
            this.boxes[b + 1] = (int) Math.floor(v.y0(i) / s);
            this.boxes[b + 2] = (int) Math.ceil(v.x1(i) / s);
            this.boxes[b + 3] = (int) Math.ceil(v.y1(i) / s);
        }
        for (HudPart q : parts) {
            if (q == dragged || !q.shown || !q.placed || q.place.hides() || follows(q, dragged)) {
                continue;
            }
            int b = 4 * n++;
            this.boxes[b] = q.x;
            this.boxes[b + 1] = q.y;
            this.boxes[b + 2] = q.x + q.bw;
            this.boxes[b + 3] = q.y + q.bh;
        }
        return n;
    }

    private static boolean follows(HudPart q, HudPart leader) {
        for (HudPart l = q.leader; l != null; l = l.leader) {
            if (l == leader) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean mine = this.dragged != null;
        this.dragged = null;
        this.resizing = false;
        this.snapped[2] = HudEditMath.NONE;
        this.snapped[3] = HudEditMath.NONE;
        return super.mouseReleased(mx, my, button) || mine;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (super.mouseScrolled(mx, my, amount)) {
            return true;
        }
        HudPart p = partAt(mx, my);
        if (p == null || amount == 0) {
            return false;
        }
        this.selected = p;
        scaleBy(p, amount > 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (busy() || focus() != null) {
            return super.keyPressed(key, shift);
        }
        HudPart p = this.selected != null && editable(this.selected) ? this.selected : null;
        int step = shift ? 10 : 1;
        switch (key) {
            case ESCAPE -> {
                cancel();
                return true;
            }
            case TAB -> {
                cycle(shift ? -1 : 1);
                return true;
            }
            case LEFT, RIGHT, UP, DOWN -> {
                if (p == null) {
                    return false;
                }
                int dx = key == InputKey.LEFT ? -step : key == InputKey.RIGHT ? step : 0;
                int dy = key == InputKey.UP ? -step : key == InputKey.DOWN ? step : 0;
                moveTo(p, p.x + dx, p.y + dy);
                return true;
            }
            default -> {
                return super.keyPressed(key, shift);
            }
        }
    }

    @Override
    public boolean charTyped(int codepoint) {
        if (busy() || focus() != null) {
            return super.charTyped(codepoint);
        }
        HudPart p = this.selected != null && editable(this.selected) ? this.selected : null;
        if (p == null) {
            return super.charTyped(codepoint);
        }
        switch (Character.toLowerCase(codepoint)) {
            case 'h' -> toggleHidden(p);
            case 'r' -> resetPart(p);
            case '+', '=' -> scaleBy(p, 1);
            case '-' -> scaleBy(p, -1);
            default -> {
                return super.charTyped(codepoint);
            }
        }
        return true;
    }

    private void cycle(int way) {
        List<HudPart> list = new ArrayList<>();
        for (HudPart p : this.layer.partArray()) {
            if (editable(p)) {
                list.add(p);
            }
        }
        if (list.isEmpty()) {
            this.selected = null;
            return;
        }
        int at = list.indexOf(this.selected);
        this.selected = list.get(Math.floorMod(at < 0 ? way > 0 ? 0 : -1 : at + way, list.size()));
    }

    @Override
    protected boolean hasFace() {
        return false;
    }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        if (!this.barPlaced) {
            this.barPlaced = true;
            this.widgets.set(0, toolbar());
        }
        Palette pal = this.theme.palette();
        int accent = 0xFF000000 | pal.accent();
        VanillaHud v = this.layer.vanilla();
        v.reserve();
        d.push(0F, 0F, 1F / this.panel);
        for (int i = 0; i < v.count(); i++) {
            d.fill(v.x0(i), v.y0(i), v.x1(i), v.y1(i), SILHOUETTE);
        }
        d.pop();
        float s = s();
        int sw = this.layer.logicalWidth();
        int sh = this.layer.logicalHeight();
        HudPart hover = this.dragged != null ? this.dragged : busy() ? null : partAt(mx, my);
        d.push(0F, 0F, s);
        if (this.dragged != null && !this.resizing) {
            for (int c = 1; c < 3; c++) {
                d.fill(sw * c / 3, 0, sw * c / 3 + 1, sh, GRID);
                d.fill(0, sh * c / 3, sw, sh * c / 3 + 1, GRID);
            }
        }
        for (HudPart p : this.layer.partArray()) {
            if (!editable(p)) {
                continue;
            }
            boolean lit = p == hover || p == this.selected;
            outline(d, p.x, p.y, p.bw, p.bh, lit ? accent : FAINT);
            if (p.place.hides()) {
                crossedEye(d, p.x + 1, p.y + 1, pal.text());
            }
            if (lit) {
                d.fill(handleX(p), handleY(p), handleX(p) + HANDLE, handleY(p) + HANDLE, accent);
                String label = name(p);
                if (this.resizing && p == this.dragged || p.k != 1F) {
                    label += "  x" + Math.round(p.k * this.layer.effectiveScale());
                }
                int ty = HudEditMath.labelY(p.y, p.bh, sh);
                int tx = Math.max(0, Math.min(p.x, sw - d.width(label)));
                d.fill(tx - 1, ty - 1, tx + d.width(label) + 1, ty + 9, 0xA0000000);
                d.text(label, tx, ty, 0xFFFFFFFF);
            }
        }
        if (this.dragged != null && !this.resizing) {
            if (this.snapped[2] != HudEditMath.NONE) {
                d.fill(this.snapped[2], 0, this.snapped[2] + 1, sh, accent);
            }
            if (this.snapped[3] != HudEditMath.NONE) {
                d.fill(0, this.snapped[3], sw, this.snapped[3] + 1, accent);
            }
        }
        d.pop();
    }

    private static void outline(Draw d, int x, int y, int w, int h, int argb) {
        d.fill(x, y, x + w, y + 1, argb);
        d.fill(x, y + h - 1, x + w, y + h, argb);
        d.fill(x, y + 1, x + 1, y + h - 1, argb);
        d.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }

    private static void crossedEye(Draw d, int x, int y, int color) {
        Icon.EYE.glyph16().draw(d, x, y, 0xFF000000 | color, 1F);
        for (int i = 1; i < 15; i++) {
            d.fill(x + i, y + 15 - i, x + i + 1, y + 16 - i, 0xFF000000 | color);
        }
    }
}
