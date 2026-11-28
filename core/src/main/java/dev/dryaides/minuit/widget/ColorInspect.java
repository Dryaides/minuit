package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.theme.Palette.Role;
import dev.dryaides.minuit.internal.Accent;
import dev.dryaides.minuit.internal.ColorProfiles;
import dev.dryaides.minuit.internal.ColorProfiles.Scope;
import dev.dryaides.minuit.internal.FeatureAsks;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Inspector;
import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.RoleSteps.Group;
import dev.dryaides.minuit.internal.RoleSteps;
import dev.dryaides.minuit.internal.port.KeyCodes;
import dev.dryaides.minuit.internal.port.KeyStroke;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/**
 * The player's "inspect and recolor" mode over any minuit screen. The inspect trigger (Ctrl + right click by default,
 * rebound in the theme page's "My colours" tab) on a widget opens the colour editor for it; the "Inspect colours" game
 * key (unbound by default) turns on a hover card naming the colours the widget under the pointer draws with, and a
 * click then opens the editor. The editor writes the player's active profile ({@link ColorProfiles}) at one of three
 * scopes: every mod, the screen's mod, or that kind of component in that mod. Every change shows at once; Cancel goes
 * back to the colours at opening, closing the editor saves. Not API.
 */
@Internal
public final class ColorInspect {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int SWATCH = 7;
    private static final int ROW = 12;

    private static volatile IntPredicate inspectKey = code -> false;
    private static volatile IntFunction<String> keyNames = code -> "#" + code;

    private static PanelComponent modePanel;
    private static Editor editor;

    private ColorInspect() {
    }

    /** The game key that toggles the hover mode; set by the loaders' key registration. */
    public static void inspectKey(IntPredicate matches) {
        inspectKey = matches == null ? code -> false : matches;
    }

    /** Names a keyboard key code as the game does, for the trigger field; set by the loaders. */
    public static void keyNames(IntFunction<String> names) {
        keyNames = names == null ? code -> "#" + code : names;
    }

    /** The trigger the player set, or Ctrl + right click. */
    public static KeyPress trigger() {
        int[] t = HostState.colors().trigger();
        if (t == null) {
            return KeyPress.mouse(1).with(KeyPress.Modifier.CONTROL);
        }
        return (t[0] == 1 ? KeyPress.mouse(t[1]) : KeyPress.key(t[1], 0)).with(t[2]);
    }

    private static boolean held(int mods, boolean ctrl, boolean shift) {
        boolean wantCtrl = (mods & KeyPress.Modifier.CONTROL.bit()) != 0;
        boolean wantShift = (mods & KeyPress.Modifier.SHIFT.bit()) != 0;
        return wantCtrl == ctrl && wantShift == shift;
    }

    static boolean click(PanelComponent panel, double mx, double my, int button) {
        Editor open = editor;
        if (open != null && open.panel == panel) {
            return false;
        }
        KeyPress t = trigger();
        HeldKeys keys = HostState.keys();
        boolean trigger = t.kind() == KeyPress.Kind.MOUSE && t.code() == button && held(t.mods(), keys.ctrl(), keys.shift());
        boolean picking = modePanel == panel && button == 0;
        if (!trigger && !picking) {
            return false;
        }
        return pin(panel, (int) mx, (int) my);
    }

    /** A key on a panel; true when inspect took it. */
    public static boolean key(PanelComponent panel, KeyStroke stroke, KeyCodes codes) {
        if (inspectKey.test(stroke.code())) {
            if (editor != null) {
                editor.finish(false);
            }
            if (modePanel == panel) {
                leave();
            } else {
                modePanel = panel;
                Inspector.live = true;
            }
            return true;
        }
        KeyPress t = trigger();
        if (t.kind() == KeyPress.Kind.KEY && t.code() == stroke.code() && held(t.mods(), stroke.control(), stroke.shift())
                && editor == null) {
            return pin(panel, panel.lastMouseX, panel.lastMouseY);
        }
        if (modePanel == panel && editor == null && stroke.code() == codes.escape()) {
            leave();
            return true;
        }
        return false;
    }

    private static void leave() {
        modePanel = null;
        Inspector.live = editor != null;
        HostState.colors().save();
    }

    private static boolean pin(PanelComponent panel, int mx, int my) {
        Inspector.Found hit = Inspector.find(panel, mx, my, null);
        if (hit == null) {
            return false;
        }
        Inspector.live = true;
        editor = new Editor(panel, hit);
        return true;
    }

    static void queue(Draw d, PanelComponent panel, int mx, int my) {
        panel.lastMouseX = mx;
        panel.lastMouseY = my;
        Editor open = editor;
        if (open != null && open.panel == panel) {
            if (!open.pop.isOpen() && !open.pop.visible()) {
                open.finish(false);
            } else {
                open.settleRows();
                Inspector.Found h = open.hit;
                d.overlay(h.widget(), mx, my, (on, x, y) -> outline(on, h, panel.theme().palette().accent()))
                        .openWhile(() -> false);
            }
            return;
        }
        if (modePanel != panel) {
            return;
        }
        Inspector.Found hot = Inspector.find(panel, mx, my, null);
        if (hot == null) {
            return;
        }
        d.overlay(hot.widget(), mx, my, (on, x, y) -> {
            outline(on, hot, panel.theme().palette().accent());
            card(on, panel, hot, x, y);
        }).openWhile(() -> false);
    }

    private static void outline(Draw d, Inspector.Found h, int color) {
        d.fill(h.x0(), h.y0(), h.x1(), h.y0() + 1, color);
        d.fill(h.x0(), h.y1() - 1, h.x1(), h.y1(), color);
        d.fill(h.x0(), h.y0(), h.x0() + 1, h.y1(), color);
        d.fill(h.x1() - 1, h.y0(), h.x1(), h.y1(), color);
    }

    private static void card(Draw d, PanelComponent panel, Inspector.Found hit, int mx, int my) {
        Words words = panel.words;
        String mod = panel.theme().id();
        Palette p = palette(hit, panel);
        List<Row> rows = rows(hit, p, false);
        Theme t = panel.theme();
        Palette tp = t.palette();
        int under = tp.surface() | 0xFF000000;
        String title = componentName(words, hit.widget().colorKind());
        String sub = modName(mod);
        int width = Math.max(d.width(title), d.width(sub));
        List<String> labels = new ArrayList<>();
        ColorProfiles colors = HostState.colors();
        boolean dark = Accent.dark(p);
        for (Row r : rows) {
            String from = from(colors, words, mod, hit.widget().colorKind(), dark, r.id());
            String label = r.label(words) + "  " + ColorProfiles.hex(r.color(p)) + (from == null ? "" : "  (" + from + ")");
            labels.add(label);
            width = Math.max(width, SWATCH + 4 + d.width(label));
        }
        String hint = words.get("minuit.colours.card_hint");
        width = Math.max(width, d.width(hint));
        int pad = 5;
        int h = pad * 2 + 20 + rows.size() * ROW + 12;
        int w = width + pad * 2;
        Box area = panel.overlayArea();
        int x = mx + 12;
        int y = my + 12;
        if (x + w > area.right()) {
            x = mx - 12 - w;
        }
        if (y + h > area.bottom()) {
            y = my - 12 - h;
        }
        x = Math.max(area.x() + 2, x);
        y = Math.max(area.y() + 2, y);
        d.nextLayer();
        t.frame().popup(d, tp, x, y, w, h);
        int line = y + pad;
        d.text(title, x + pad, line, Ink.on(tp, under));
        d.text(sub, x + pad, line + 10, Ink.soft(tp, under));
        line += 22;
        for (int i = 0; i < rows.size(); i++) {
            int c = rows.get(i).color(p);
            d.fill(x + pad, line, x + pad + SWATCH, line + SWATCH, tp.text() | 0xFF000000);
            d.fill(x + pad + 1, line + 1, x + pad + SWATCH - 1, line + SWATCH - 1, c | 0xFF000000);
            d.text(labels.get(i), x + pad + SWATCH + 4, line, Ink.on(tp, under));
            line += ROW;
        }
        d.text(hint, x + pad, line + 1, Ink.soft(tp, under));
    }

    private record Row(List<Group> groups, Role role) {
        String id() {
            return this.role != null ? ColorProfiles.ROLE + RoleSteps.roleName(this.role) : this.groups.get(0).id;
        }

        int color(Palette p) {
            return this.role != null ? p.get(this.role) : this.groups.get(0).base(p);
        }

        String label(Words words) {
            if (this.role != null) {
                return RoleSteps.roleName(this.role);
            }
            List<String> names = new ArrayList<>();
            for (Group g : this.groups) {
                names.add(words.get("minuit.colours.group." + g.id));
            }
            return String.join(", ", names);
        }

        String others(Words words) {
            List<String> names = new ArrayList<>();
            for (Group g : this.groups.subList(1, this.groups.size())) {
                names.add(words.get("minuit.colours.group." + g.id));
            }
            return words.get("minuit.colours.also_used", String.join(", ", names));
        }
    }

    private static int fits(String label) {
        return TextMeasure.width(label) + 12;
    }

    private static Palette palette(Inspector.Found hit, PanelComponent panel) {
        Palette p = Inspector.paletteOf(hit.widget());
        return p != null ? p : panel.theme().palette();
    }

    private static Set<Integer> inks(Inspector.Found hit) {
        Set<Integer> inks = Inspector.inksOf(hit.widget());
        for (int i = 0; (inks == null || inks.isEmpty()) && i < hit.holders().size(); i++) {
            inks = Inspector.inksOf(hit.holders().get(i));
        }
        return inks;
    }

    static boolean drew(Set<Integer> inks, int color) {
        return color != 0 && (inks.contains(color) || inks.contains(color | 0xFF000000));
    }

    private static List<Row> rows(Inspector.Found hit, Palette p, boolean raw) {
        Set<Integer> inks = inks(hit);
        List<Row> out = new ArrayList<>();
        if (raw) {
            for (Role r : Role.values()) {
                if (inks == null || drew(inks, p.get(r))) {
                    out.add(new Row(null, r));
                }
            }
            return out;
        }
        for (Group g : Group.values()) {
            boolean used = inks == null || inks.isEmpty();
            for (Role r : g.roles) {
                used |= inks != null && drew(inks, p.get(r));
            }
            if (!used) {
                continue;
            }
            Row same = null;
            for (int i = 0; i < out.size(); i++) {
                if ((out.get(i).color(p) | 0xFF000000) == (g.base(p) | 0xFF000000)) {
                    same = out.get(i);
                    List<Group> merged = new ArrayList<>(same.groups());
                    merged.add(g);
                    out.set(i, new Row(merged, null));
                    break;
                }
            }
            if (same == null) {
                out.add(new Row(List.of(g), null));
            }
        }
        return out;
    }

    private static String from(ColorProfiles colors, Words words, String mod, String kind, boolean dark, String id) {
        if (colors.entries(Scope.KIND, ColorProfiles.kindKey(mod, kind), dark).containsKey(id)) {
            return words.get("minuit.colours.from.kind");
        }
        if (colors.entries(Scope.MOD, mod, dark).containsKey(id)) {
            return words.get("minuit.colours.from.mod");
        }
        if (colors.entries(Scope.GLOBAL, null, dark).containsKey(id)) {
            return words.get("minuit.colours.from.global");
        }
        return null;
    }

    static String componentName(Words words, String kind) {
        String key = "minuit.component." + kind;
        String name = words.get(key);
        if (name == null || name.equals(key)) {
            return kind.isEmpty() ? kind : Character.toUpperCase(kind.charAt(0)) + kind.substring(1);
        }
        return name;
    }

    static String modName(String id) {
        String name = FeatureAsks.nameOf(id);
        return name == null || name.isEmpty() ? id : name;
    }

    private static final class Editor {
        final PanelComponent panel;
        final Inspector.Found hit;
        final PopoverComponent pop;
        final ColorPickerComponent picker;
        final String mod;
        final String kind;
        final boolean dark;
        final boolean follows;
        final String snapshot;
        final Words words;
        final List<RowButton> buttons = new ArrayList<>();
        final ButtonComponent[] which = new ButtonComponent[2];
        Scope scope = Scope.KIND;
        List<Row> rows;
        Row picked;
        int pickedGroup;
        boolean raw;
        boolean done;
        boolean inked;

        Editor(PanelComponent panel, Inspector.Found hit) {
            this.panel = panel;
            this.hit = hit;
            this.words = panel.words;
            this.mod = panel.theme().id();
            this.kind = hit.widget().colorKind();
            Palette p = palette(hit, panel);
            this.dark = Accent.dark(p);
            this.follows = Themes.byId(this.mod).palette().equals(panel.theme().palette());
            ColorProfiles colors = HostState.colors();
            this.snapshot = colors.snapshot();
            Box at = new Box("inspect", hit.x0(), hit.y0(), Math.max(1, hit.x1() - hit.x0()), Math.max(1, hit.y1() - hit.y0()));
            String comp = componentName(this.words, this.kind);
            String modName = modName(this.mod);
            List<String> scopes = List.of(this.words.get("minuit.colours.scope.all"), modName,
                    this.words.get("minuit.colours.scope.kind", comp));
            int whichW = 62;
            for (Group g : Group.values()) {
                whichW = Math.max(whichW, fits(this.words.get("minuit.colours.group." + g.id)));
            }
            int column = Math.max(126, 2 * whichW + 2);
            int resetW = Math.max(52, Math.max(fits(this.words.get("minuit.colours.reset")), fits(this.words.get("minuit.colours.cancel"))));
            int allW = Math.max(52, Math.max(fits(this.words.get("minuit.colours.reset_scope")), fits(this.words.get("minuit.colours.done"))));
            int left = column + 12;
            int segment = 0;
            for (String scope : scopes) {
                segment = Math.max(segment, fits(scope));
            }
            int width = Math.max(Math.max(258, left + 7 + Math.max(ColorPickerComponent.WIDTH, resetW + 4 + allW) + 7), 3 * segment + 14);
            this.pop = new PopoverComponent(at, panel).title(comp + " · " + modName).width(width);
            this.pop.add(new ToggleGroupComponent(new Box("scope", 0, 0, width - 14, 14), scopes, ToggleGroupComponent.Mode.SINGLE,
                    Set.of(2), on -> {
                        if (!on.isEmpty()) {
                            this.scope = Scope.values()[on.iterator().next()];
                        }
                    }).required(true), 7, 18);
            this.picker = new ColorPickerComponent(new Box("picker", 0, 0, ColorPickerComponent.WIDTH, 0), WHITE, this::changed)
                    .addsToRecent(true);
            this.pop.add(this.picker, left + 7, 38);
            this.rows = rows(hit, p, false);
            Set<Integer> seen = inks(hit);
            this.inked = seen != null && !seen.isEmpty();
            int y = 38;
            for (int i = 0; i < 9; i++) {
                RowButton b = new RowButton(this, i, column);
                this.buttons.add(b);
                this.pop.add(b, 7, y);
                y += ROW + 1;
            }
            for (int i = 0; i < 2; i++) {
                int g = i;
                this.which[i] = this.pop.add(new ButtonComponent(new Box("which" + i, 0, 0, whichW, 12), "", () -> {
                    this.pickedGroup = g;
                    markWhich();
                    showPicked();
                }).compact(true), 7 + i * (whichW + 2), y + 1);
            }
            int base = Math.max(y + 16, 38 + this.picker.height() + 4);
            this.pop.add(new ButtonComponent(new Box("raw", 0, 0, column, 14), this.words.get("minuit.colours.advanced"), () -> {
                this.raw = !this.raw;
                this.rows = rows(this.hit, palette(this.hit, this.panel), this.raw);
                pick(this.rows.isEmpty() ? null : this.rows.get(0));
            }).compact(true), 7, base);
            this.pop.add(new ButtonComponent(new Box("reset", 0, 0, resetW, 14), this.words.get("minuit.colours.reset"), () -> {
                if (this.picked != null) {
                    HostState.colors().set(this.scope, key(), this.dark, entry(), null);
                    refresh();
                }
            }).compact(true), left + 7, base);
            this.pop.add(new ButtonComponent(new Box("reset_scope", 0, 0, allW, 14), this.words.get("minuit.colours.reset_scope"), () -> {
                HostState.colors().reset(this.scope, key());
                refresh();
            }).compact(true).role(ButtonComponent.Role.DESTRUCTIVE), left + 7 + resetW + 4, base);
            String profile = colors.active();
            this.pop.add(new TextComponent(new Box("profile", 0, 0, column, 10), this.words.get("minuit.colours.profile",
                    profile == null ? ColorProfiles.FIRST : profile)), 7, base + 19);
            this.pop.add(new ButtonComponent(new Box("cancel", 0, 0, resetW, 14), this.words.get("minuit.colours.cancel"),
                    () -> finish(true)).compact(true), left + 7, base + 17);
            this.pop.add(new ButtonComponent(new Box("done", 0, 0, allW, 14), this.words.get("minuit.colours.done"),
                    () -> finish(false)).compact(true).role(ButtonComponent.Role.PRIMARY), left + 7 + resetW + 4, base + 17);
            this.pop.onClose(() -> finish(false));
            panel.add(this.pop);
            pick(this.rows.isEmpty() ? null : this.rows.get(0));
            this.pop.open();
        }

        String key() {
            return switch (this.scope) {
                case GLOBAL -> null;
                case MOD -> this.mod;
                case KIND -> ColorProfiles.kindKey(this.mod, this.kind);
            };
        }

        String entry() {
            Row r = this.picked;
            if (r.role() != null) {
                return r.id();
            }
            return r.groups().get(Math.min(this.pickedGroup, r.groups().size() - 1)).id;
        }

        void pick(Row row) {
            this.picked = row;
            this.pickedGroup = 0;
            boolean merged = row != null && row.groups() != null && row.groups().size() > 1;
            for (int i = 0; i < 2; i++) {
                this.which[i].visible(merged);
                if (merged) {
                    this.which[i].label(this.words.get("minuit.colours.group." + row.groups().get(i).id));
                }
            }
            markWhich();
            showPicked();
        }

        void markWhich() {
            for (int i = 0; i < 2; i++) {
                this.which[i].selected(i == this.pickedGroup);
            }
        }

        void showPicked() {
            if (this.picked != null) {
                Palette p = palette(this.hit, this.panel);
                Row r = this.picked;
                int c = r.role() != null ? p.get(r.role()) : r.groups().get(Math.min(this.pickedGroup, r.groups().size() - 1)).base(p);
                this.picker.setColor(c | 0xFF000000);
            }
        }

        void changed(int argb) {
            if (this.picked == null || this.done) {
                return;
            }
            HostState.colors().set(this.scope, key(), this.dark, entry(), argb | 0xFF000000);
            refresh();
        }

        void settleRows() {
            if (this.inked || this.done) {
                return;
            }
            Set<Integer> seen = inks(this.hit);
            if (seen == null || seen.isEmpty()) {
                return;
            }
            this.inked = true;
            this.rows = rows(this.hit, palette(this.hit, this.panel), this.raw);
            pick(this.rows.isEmpty() ? null : this.rows.get(0));
        }

        void refresh() {
            if (this.follows) {
                this.panel.retheme(Themes.byId(this.mod));
            }
            Redraw.ask();
        }

        void finish(boolean cancel) {
            if (this.done) {
                return;
            }
            this.done = true;
            ColorProfiles colors = HostState.colors();
            if (cancel) {
                colors.restore(this.snapshot);
                refresh();
            }
            colors.save();
            if (this.pop.isOpen()) {
                this.pop.close();
            }
            this.panel.remove(this.pop);
            if (editor == this) {
                editor = null;
            }
            Inspector.live = modePanel != null;
        }
    }

    private static final class RowButton extends BaseComponent {
        private final Editor editor;
        private final int index;

        private String tip;

        RowButton(Editor editor, int index, int width) {
            super(new Box("row" + index, 0, 0, width, ROW));
            this.editor = editor;
            this.index = index;
        }

        private Row row() {
            return this.index < this.editor.rows.size() ? this.editor.rows.get(this.index) : null;
        }

        @Override
        public boolean visible() {
            return super.visible() && row() != null;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Row r = row();
            if (r == null) {
                return;
            }
            Palette tp = theme.palette();
            Palette p = palette(this.editor.hit, this.editor.panel);
            boolean chosen = r == this.editor.picked;
            if (chosen || hovered) {
                d.fill(this.x, this.y, this.x + this.w, this.y + this.h, chosen ? tp.section() | 0xFF000000 : tp.raisedHover());
            }
            int under = (chosen ? tp.section() : tp.surface()) | 0xFF000000;
            d.fill(this.x + 2, this.y + 2, this.x + 2 + SWATCH + 1, this.y + 3 + SWATCH, tp.text() | 0xFF000000);
            d.fill(this.x + 3, this.y + 3, this.x + 2 + SWATCH, this.y + 2 + SWATCH, r.color(p) | 0xFF000000);
            boolean set = HostState.colors().entries(this.editor.scope, this.editor.key(), this.editor.dark).containsKey(r.id());
            int room = this.w - SWATCH - 8 - (set ? 6 : 0);
            String label = r.label(this.editor.words);
            String tip = null;
            if (r.role() == null && r.groups().size() > 1 && d.width(label) > room) {
                label = this.editor.words.get("minuit.colours.group." + r.groups().get(0).id);
                tip = r.others(this.editor.words);
            }
            if (!java.util.Objects.equals(tip, this.tip)) {
                this.tip = tip;
                tooltip(tip == null ? new String[0] : new String[] {tip});
            }
            d.textFit(label, this.x + SWATCH + 6, this.y + 2, room, Ink.on(tp, under));
            if (set) {
                d.fill(this.x + this.w - 5, this.y + 4, this.x + this.w - 2, this.y + 7, tp.accent() | 0xFF000000);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == 0 && isOver(mx, my) && row() != null) {
                BaseComponent.click();
                this.editor.pick(row());
                return true;
            }
            return false;
        }
    }

    static KeyBinding triggerBinding(Words words) {
        return new KeyBinding() {
            @Override
            public String keyName() {
                KeyPress t = trigger();
                String name = t.kind() == KeyPress.Kind.MOUSE ? words.get("minuit.colours.mouse." + t.code())
                        : keyNames.apply(t.code());
                return KeyPress.prefix(t.mods()) + name;
            }

            @Override
            public int mouseButton() {
                KeyPress t = trigger();
                return t.kind() == KeyPress.Kind.MOUSE ? t.code() : -1;
            }

            @Override
            public boolean isDefault() {
                return HostState.colors().trigger() == null;
            }

            @Override
            public List<String> conflicts() {
                return List.of();
            }

            @Override
            public boolean supportsModifiers() {
                return true;
            }

            @Override
            public boolean supportsMultipleModifiers() {
                return true;
            }

            @Override
            public void bind(KeyPress key) {
                int mods = key.mods() & (KeyPress.Modifier.CONTROL.bit() | KeyPress.Modifier.SHIFT.bit());
                HostState.colors().trigger(key.kind() == KeyPress.Kind.MOUSE, key.code(), mods);
            }

            @Override
            public void unbind() {
                reset();
            }

            @Override
            public void reset() {
                HostState.colors().defaultTrigger();
            }
        };
    }
}
