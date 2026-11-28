package dev.dryaides.minuit.internal.formui;

import dev.dryaides.minuit.widget.BalanceComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.Cart;
import dev.dryaides.minuit.widget.CheckoutComponent;
import dev.dryaides.minuit.widget.ShopToast;
import dev.dryaides.minuit.widget.CartComponent;
import dev.dryaides.minuit.widget.DialogComponent;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.widget.Product;
import dev.dryaides.minuit.widget.ProductCardComponent;
import dev.dryaides.minuit.widget.ShopFilter;
import dev.dryaides.minuit.widget.ShopFilterBar;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.TextLayout;
import dev.dryaides.minuit.widget.TextStyle;
import dev.dryaides.minuit.widget.DropdownComponent;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.ProgressComponent;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.widget.SliderComponent;
import dev.dryaides.minuit.widget.TabsComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.widget.ToggleComponent;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.form.CloseReason;
import dev.dryaides.minuit.form.Form;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Role;
import dev.dryaides.minuit.form.Size;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.internal.Maths;
import dev.dryaides.minuit.wire.Fields;
import dev.dryaides.minuit.wire.FootprintWire;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.widget.Rarity;
import dev.dryaides.minuit.footprint.Outcome;
import java.util.IdentityHashMap;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.Limits;
import dev.dryaides.minuit.wire.ScreenMessage;
import dev.dryaides.minuit.wire.WireException;
import dev.dryaides.minuit.wire.WireNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.function.ToIntFunction;

public final class FormPanel extends PanelComponent {

    public static final int NARROW = 260;
    public static final long SLIDER_MS = 100;
    public static final long FIELD_MS = 200;
    public static final long MOVE_MS = 5_000;

    private static final int PAD = 8;
    private static final int TITLE = 22;
    private static final int GAP = 4;
    private static final int LINE = 10;
    private static final int CONTROL = 20;
    private static final int SMALL = 16;
    private static final int TAB = ButtonComponent.CONTROL_HEIGHT;
    private static final int HEADER = 14;

    private final ScreenMessage.Open open;
    private final Live root;
    private final Live footer;
    private final ToIntFunction<String> font;
    private final Draw measure;
    private final Consumer<InputMessage> out;
    private int width;
    private int maxHeight;
    private int height;
    private int seq;
    private boolean quiet;
    private boolean building;
    private ScrollComponent scroll;
    private final Map<String, BaseComponent> byId = new HashMap<>();
    private final Map<String, Integer> pending = new HashMap<>();
    private final Map<String, Long> sentAt = new HashMap<>();
    private final Map<String, byte[]> confirmed = new HashMap<>();
    private final Map<String, Dirty> dirty = new LinkedHashMap<>();

    private record Dirty(Live node, byte[] value, long every) {
    }

    private FormPanel(Theme theme, Words words, ToIntFunction<String> font, ScreenMessage.Open open,
                      Consumer<InputMessage> out) {
        super(theme, words, 0, 0);
        this.open = open;
        this.font = font;
        this.measure = new Measure(font);
        this.out = out;
        this.root = new Live(open.root());
        Live last = this.root.children.isEmpty() ? null : this.root.children.get(this.root.children.size() - 1);
        this.footer = last != null && last.kind.equals("row") && last.id.equals(Form.FOOTER) ? last : null;
    }

    public static FormPanel of(Theme theme, Words words, ToIntFunction<String> font, int screenW, int screenH,
                               ScreenMessage.Open open, Consumer<InputMessage> out) {
        FormPanel panel = new FormPanel(theme, words, font, open, out);
        panel.fit(theme, screenW, screenH);
        return panel;
    }

    public void fit(Theme theme, int screenW, int screenH) {
        int wanted = this.open.size() == Size.NARROW ? 200 : this.open.size() == Size.WIDE ? 400 : 300;
        this.theme = theme;
        this.width = Math.min(wanted, screenW - 16);
        this.maxHeight = screenH - 16;
        this.left = 0;
        this.top = 0;
        rebuild();
        this.left = (screenW - this.width) / 2;
        this.top = Math.max(8, (screenH - this.height) / 2);
        rebuild();
    }

    public int session() {
        return this.open.session();
    }

    public String screenId() {
        return this.open.screenId();
    }

    public BaseComponent widget(String nodeId) {
        return this.byId.get(nodeId);
    }

    @Override
    public int width() {
        return this.width;
    }

    @Override
    public int height() {
        return this.height;
    }

    public void apply(ScreenMessage.Patch patch) {
        if (patch.session() != session()) {
            return;
        }
        boolean relayout = false;
        for (ScreenMessage.FieldSet set : patch.sets()) {
            Live node = set.nodeId().isEmpty() ? null : this.root.find(set.nodeId());
            if (node == null) {
                continue;
            }
            if (set.tag() == Fields.valueTag(node.kind)) {
                Integer mine = this.pending.get(set.nodeId());
                if (mine != null && mine > patch.ack()) {
                    this.confirmed.computeIfPresent(set.nodeId(), (k, old) -> set.value());
                    continue;
                }
                this.confirmed.remove(set.nodeId());
                this.pending.remove(set.nodeId());
                this.dirty.remove(set.nodeId());
            }
            if (set.tag() == Fields.CHILDREN) {
                try {
                    node.setChildren(WireNode.decodeChildren(set.value()));
                } catch (WireException e) {
                    continue;
                }
                relayout = true;
            } else {
                if (node.kind.equals("cart") && set.tag() == Fields.PURCHASES) {
                    bought(node, set.value(), patch.ack());
                }
                if (node.kind.equals("cart") && set.tag() == Fields.REFUSALS) {
                    refused(node, set.value(), patch.ack());
                }
                node.fields.put(set.tag(), set.value());
                relayout |= !inPlace(node, set.tag());
            }
        }
        this.confirmed.keySet().removeIf(id -> {
            Integer mine = this.pending.get(id);
            if (mine != null && mine > patch.ack()) {
                return false;
            }
            this.pending.remove(id);
            return true;
        });
        if (relayout) {
            rebuild();
        }
    }

    private boolean inPlace(Live node, int tag) {
        BaseComponent w = this.byId.get(node.id);
        if (w == null) {
            Live parent = this.root.parentOf(node.id);
            if (parent != null && this.byId.containsKey(parent.id) && parent.kind.equals("cart")) {
                return false;
            }
            return node.children.isEmpty() && tag != Fields.VISIBLE && !node.kind.equals("row")
                    && !node.kind.equals("column") && !node.kind.equals("text");
        }
        if (tag == Fields.FRACTION && w instanceof ProgressComponent bar) {
            int pm = node.svarint(Fields.FRACTION, -1);
            bar.fraction(pm < 0 ? -1 : Math.min(1000, pm) / 1000F);
            return true;
        }
        if (tag == Fields.VALUE) {
            if (w instanceof ToggleComponent t && node.kind.equals("toggle")) {
                t.value(node.bool(Fields.VALUE, false));
            } else if (w instanceof SliderComponent sl) {
                sl.value(node.svarint(Fields.VALUE, 0));
            } else if (w instanceof TextFieldComponent f) {
                f.setText(node.str(Fields.VALUE));
            } else {
                return false;
            }
            return true;
        }
        if (tag == Fields.LABEL) {
            if (w instanceof ToggleComponent t && node.kind.equals("toggle")) {
                t.label(say(node.text(Fields.LABEL)));
            } else if (w instanceof ButtonComponent b) {
                b.label(say(node.text(Fields.LABEL)));
            } else {
                return false;
            }
            return true;
        }
        if (tag == Fields.TOOLTIP) {
            Text tip = node.text(Fields.TOOLTIP);
            w.tooltip(tip == null ? null : List.of(say(tip)));
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        long now = BaseComponent.clock().getAsLong();
        for (Dirty d : List.copyOf(this.dirty.values())) {
            BaseComponent w = this.byId.get(d.node.id);
            boolean left = d.every == FIELD_MS && (w == null || !w.focused());
            if (left || now - this.sentAt.getOrDefault(d.node.id, Long.MIN_VALUE / 2) >= d.every) {
                this.dirty.remove(d.node.id);
                emit(d.node, d.value);
            }
        }
        boolean snapped = false;
        for (Map.Entry<String, byte[]> held : List.copyOf(this.confirmed.entrySet())) {
            if (now - this.sentAt.getOrDefault(held.getKey(), now) < MOVE_MS) {
                continue;
            }
            Live node = this.root.find(held.getKey());
            this.confirmed.remove(held.getKey());
            this.pending.remove(held.getKey());
            if (node != null) {
                node.fields.put(FootprintWire.PIECES, held.getValue());
                snapped = true;
            }
        }
        if (snapped) {
            rebuild();
        }
    }

    @Override
    public void closing() {
        leave(CloseReason.PLAYER);
    }

    void leave(CloseReason why) {
        if (this.quiet) {
            return;
        }
        for (Dirty d : List.copyOf(this.dirty.values())) {
            emit(d.node, d.value);
        }
        this.dirty.clear();
        this.quiet = true;
        this.out.accept(new InputMessage.Closed(session(), ++this.seq, why));
    }

    void silence() {
        this.quiet = true;
    }

    @Override
    public List<Box> textBoxes() {
        List<Box> boxes = new ArrayList<>(super.textBoxes());
        boxes.add(new Box("title", this.left + PAD, this.top + 6, this.width - 2 * PAD, 10));
        return boxes;
    }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        Palette p = this.theme.palette();
        this.theme.frame().panel(d, p, this.left, this.top, this.width, this.height);
        d.textFit(say(this.open.title()), this.left + PAD, this.top + 8, this.width - 2 * PAD, p.text());
        d.fill(this.left + PAD, this.top + TITLE - 3, this.left + this.width - PAD, this.top + TITLE - 2, p.surfaceEdge());
    }

    private void change(Live node, byte[] value, long every) {
        node.fields.put(Fields.valueTag(node.kind), value);
        if (this.building) {
            return;
        }
        long now = BaseComponent.clock().getAsLong();
        if (every > 0 && now - this.sentAt.getOrDefault(node.id, Long.MIN_VALUE / 2) < every) {
            this.dirty.put(node.id, new Dirty(node, value, every));
            return;
        }
        this.dirty.remove(node.id);
        emit(node, value);
    }

    private void flush(String nodeId) {
        Dirty d = this.dirty.remove(nodeId);
        if (d != null) {
            emit(d.node, d.value);
        }
    }

    private void emit(Live node, byte[] value) {
        int n = ++this.seq;
        this.pending.put(node.id, n);
        this.sentAt.put(node.id, BaseComponent.clock().getAsLong());
        this.out.accept(new InputMessage.Change(session(), n, node.id, value));
    }

    private void press(String nodeId) {
        press(nodeId, InputMessage.NONE);
    }

    private void press(String nodeId, long confirmed) {
        this.out.accept(new InputMessage.Press(session(), ++this.seq, nodeId, confirmed));
    }

    private void rebuild() {
        String focusId = null;
        for (Map.Entry<String, BaseComponent> e : this.byId.entrySet()) {
            if (e.getValue() == focus()) {
                focusId = e.getKey();
            }
        }
        int oldScroll = this.scroll == null ? 0 : this.scroll.scroll();
        this.building = true;
        this.widgets.clear();
        this.byId.clear();
        BaseComponent keptDialog = this.overlay != null && this.overlay == this.confirming ? this.overlay : null;
        this.overlay = null;
        focus(null);
        boolean narrow = this.width < NARROW;
        int innerW = this.width - 2 * PAD;
        int bodyTop = this.top + TITLE + 2;
        int footerH = this.footer == null || !this.footer.bool(Fields.VISIBLE, true) ? 0
                : build(this.footer, 0, 0, innerW, narrow, true, null);
        int chrome = TITLE + 2 + PAD + (footerH > 0 ? footerH + GAP : 0);
        int content = body(0, 0, innerW, narrow, null);
        int room = this.maxHeight - chrome;
        Consumer<BaseComponent> place = this::add;
        this.scroll = null;
        if (content > room) {
            this.scroll = new ScrollComponent(new Box("body", this.left + PAD, bodyTop, innerW, room));
            content = body(this.left + PAD, bodyTop, innerW - ScrollComponent.BAR - 2, narrow, null);
            this.scroll.bottomRoom(2);
            ScrollComponent target = this.scroll;
            place = target::add;
        }
        int shown = Math.min(content, room);
        if (this.scroll != null) {
            body(this.left + PAD, bodyTop, innerW - ScrollComponent.BAR - 2, narrow, place);
            add(this.scroll);
            this.scroll.setScroll(oldScroll);
        } else {
            body(this.left + PAD, bodyTop, innerW, narrow, place);
        }
        if (footerH > 0) {
            build(this.footer, this.left + PAD, bodyTop + shown + GAP, innerW, narrow, true, this::add);
        }
        this.height = chrome + shown;
        this.building = false;
        if (keptDialog != null) {
            Live cartNode = this.root.find(this.confirmingCart);
            if (cartNode != null && cartNode.kind.equals("cart")) {
                this.confirmingLines.clear();
                for (Cart.Line line : cartOf(cartNode).lines()) {
                    this.confirmingLines.set(line.product(), line.quantity());
                }
                this.overlay = keptDialog;
            } else {
                this.confirming = null;
            }
        }
        BaseComponent again = focusId == null ? null : this.byId.get(focusId);
        if (again != null && again instanceof TextFieldComponent) {
            focus(this.scroll != null ? this.scroll : again);
            again.focused(true);
        }
    }

    private int body(int x, int y, int w, boolean narrow, Consumer<BaseComponent> place) {
        List<Live> nodes = new ArrayList<>(this.root.children);
        nodes.remove(this.footer);
        return stack(nodes, x, y, w, narrow, true, place, gap(this.root));
    }

    private static int gap(Live node) {
        return Math.max(0, node.varint(Fields.GAP, GAP));
    }

    private int stack(List<Live> nodes, int x, int y, int w, boolean narrow, boolean enabled,
                      Consumer<BaseComponent> place, int gap) {
        int at = 0;
        for (Live child : nodes) {
            int h = build(child, x, y + at, w, narrow, enabled, place);
            if (h > 0) {
                at += h + gap;
            }
        }
        return Math.max(0, at - gap);
    }

    private int build(Live node, int x, int y, int w, boolean narrow, boolean enabled, Consumer<BaseComponent> place) {
        if (!node.bool(Fields.VISIBLE, true)) {
            return 0;
        }
        boolean on = enabled && node.bool(Fields.ENABLED, true);
        Text label = node.text(Fields.LABEL);
        return switch (node.kind) {
            case "column", "page" -> stack(node.children, x, y, w, narrow, on, place, gap(node));
            case "row" -> row(node, x, y, w, narrow, on, place);
            case "section" -> section(node, x, y, w, narrow, on, place);
            case "tabs" -> tabs(node, x, y, w, narrow, on, place);
            case "text" -> lines(node.id, label, x, y, w, node.varint(Fields.LINES, 0), place);
            case "toggle" -> put(place, node, new ToggleComponent(new Box("", x, y, w, SMALL), say(label),
                    node.bool(Fields.VALUE, false), v -> change(node, Fields.bool(v), 0)), on, SMALL);
            case "slider" -> slider(node, label, x, y, w, on, place);
            case "field" -> field(node, label, x, y, w, on, place);
            case "dropdown" -> dropdown(node, label, x, y, w, narrow, on, place);
            case "button" -> button(node, label, x, y, w, on, place);
            case "progress" -> {
                int top = label == null ? 0 : lines("", label, x, y, w, 1, place) + 2;
                ProgressComponent bar = new ProgressComponent(new Box("", x, y + top, w, 8));
                int pm = node.svarint(Fields.FRACTION, -1);
                bar.fraction(pm < 0 ? -1 : Math.min(1000, pm) / 1000F);
                yield top + put(place, node, bar, on, 8);
            }
            case "grid" -> grid(node, x, y, w, on, place);
            case "product" -> product(node, x, y, w, on, place);
            case "balance" -> {
                BalanceComponent wallet = new BalanceComponent(new Box("", x, y, w, SMALL), currency())
                        .amount(node.varlong(Fields.AMOUNT, 0));
                Live cart = this.root.first("cart");
                if (cart != null) {
                    wallet.cost(cartOf(cart).total());
                }
                yield put(place, node, wallet, on, SMALL);
            }
            case "cart" -> cart(node, x, y, w, on, place);
            case "footprints" -> footprints(node, x, y, w, on, place);
            default -> {
                Text fallback = node.text(Fields.FALLBACK);
                int top = fallback == null ? 0 : lines(node.id, fallback, x, y, w, 0, place);
                int below = stack(node.children, x, y + top + (top > 0 ? GAP : 0), w, narrow, on, place, GAP);
                yield top + (top > 0 && below > 0 ? GAP : 0) + below;
            }
        };
    }

    private int put(Consumer<BaseComponent> place, Live node, BaseComponent widget, boolean on, int h) {
        if (place != null) {
            widget.active(on);
            Text tip = node.text(Fields.TOOLTIP);
            if (tip != null) {
                widget.tooltip(say(tip));
            }
            place.accept(widget);
            if (!node.id.isEmpty()) {
                this.byId.put(node.id, widget);
            }
        }
        return h;
    }

    private int row(Live node, int x, int y, int w, boolean narrow, boolean on, Consumer<BaseComponent> place) {
        List<Live> shown = node.children.stream().filter(c -> c.bool(Fields.VISIBLE, true)).toList();
        if (narrow || shown.isEmpty()) {
            return stack(shown, x, y, w, narrow, on, place, gap(node));
        }
        int gap = gap(node);
        int total = 0;
        for (Live c : shown) {
            total += Math.max(1, c.varint(Fields.WEIGHT, 1));
        }
        int room = w - gap * (shown.size() - 1);
        int at = x;
        int used = 0;
        int h = 0;
        for (int i = 0; i < shown.size(); i++) {
            Live c = shown.get(i);
            used += Math.max(1, c.varint(Fields.WEIGHT, 1));
            int end = x + (int) ((long) room * used / total) + gap * i;
            h = Math.max(h, build(c, at, y, end - at, false, on, place));
            at = end + gap;
        }
        return h;
    }

    private int section(Live node, int x, int y, int w, boolean narrow, boolean on, Consumer<BaseComponent> place) {
        boolean open = node.bool(Fields.OPEN, true);
        put(place, node, new Fold(new Box("", x, y, w, HEADER), say(node.text(Fields.LABEL)), open, () -> {
            node.fields.put(Fields.OPEN, Fields.bool(!open));
            rebuild();
        }), on, HEADER);
        if (!open) {
            return HEADER;
        }
        int inner = stack(node.children, x + 6, y + HEADER + GAP, w - 6, narrow, on, place, gap(node));
        return HEADER + (inner > 0 ? GAP + inner : 0);
    }

    private int tabs(Live node, int x, int y, int w, boolean narrow, boolean on, Consumer<BaseComponent> place) {
        List<Live> pages = node.children.stream().filter(c -> c.bool(Fields.VISIBLE, true)).toList();
        if (pages.isEmpty()) {
            return 0;
        }
        int selected = Maths.clamp(node.varint(Fields.VALUE, 0), 0, pages.size() - 1);
        List<String> labels = pages.stream().map(p -> say(p.text(Fields.LABEL))).toList();
        int need = 0;
        for (String l : labels) {
            need += this.font.applyAsInt(l) + 12 + TabsComponent.GAP;
        }
        int bar;
        int tabs = this.theme.frame().tabHeight(TAB);
        if (narrow && need > w) {
            bar = put(place, node, choice(node, labels, selected, x, y, w, () -> rebuild()), on, CONTROL);
        } else {
            bar = put(place, node, new TabsComponent(new Box("", x, y, w, tabs), labels, selected, i -> {
                change(node, Fields.varint(i), 0);
                rebuild();
            }), on, tabs) + 3;
        }
        int page = build(pages.get(selected), x, y + bar + GAP + 2, w, narrow, on, place);
        return bar + GAP + 2 + page;
    }

    private int slider(Live node, Text label, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        int top = label == null ? 0 : lines("", label, x, y, w, 1, place);
        int min = node.svarint(Fields.MIN, 0);
        int max = Math.max(min, node.svarint(Fields.MAX, 0));
        int step = Math.max(1, node.svarint(Fields.STEP, 1));
        SliderComponent[] made = new SliderComponent[1];
        made[0] = new SliderComponent(new Box("", x, y + top, w, SMALL), min, max, node.svarint(Fields.VALUE, min), v -> {
            int snapped = Math.min(max, min + Math.round((v - min) / (float) step) * step);
            made[0].value(snapped);
            if (node.svarint(Fields.VALUE, min) != snapped) {
                change(node, Fields.svarint(snapped), SLIDER_MS);
            }
        });
        return top + put(place, node, made[0], on, SMALL);
    }

    private int field(Live node, Text label, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        int top = label == null ? 0 : lines("", label, x, y, w, 1, place);
        int max = Maths.clamp(node.varint(Fields.MAX_LENGTH, Limits.FIELD_LENGTH), 1, Limits.FIELD_LENGTH);
        IntPredicate allowed = switch (node.varint(Fields.CHARSET, 0)) {
            case 1 -> c -> c >= '0' && c <= '9';
            case 2 -> c -> (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.' || c == '-';
            default -> c -> !Character.isISOControl(c);
        };
        TextFieldComponent f = new TextFieldComponent(new Box("", x, y + top, w, 18), node.str(Fields.VALUE),
                s -> change(node, Fields.str(s, Limits.FIELD_LENGTH), FIELD_MS))
                .maxLength(max).filter(allowed).onSubmit(s -> flush(node.id));
        Text hint = node.text(Fields.PLACEHOLDER);
        if (hint != null) {
            f.placeholder(say(hint));
        }
        return top + put(place, node, f, on, 18);
    }

    private int dropdown(Live node, Text label, int x, int y, int w, boolean narrow, boolean on,
                         Consumer<BaseComponent> place) {
        int top = label == null ? 0 : lines("", label, x, y, w, 1, place);
        List<String> options = node.options().stream().map(this::say).toList();
        int selected = node.varint(Fields.VALUE, 0);
        if (narrow && options.size() <= 4) {
            for (int i = 0; i < options.size(); i++) {
                int index = i;
                ToggleComponent radio = new ToggleComponent(new Box("", x, y + top + i * SMALL, w, SMALL), options.get(i), i == selected,
                        v -> {
                            change(node, Fields.varint(index), 0);
                            rebuild();
                        });
                put(place, i == selected ? node : new Live(new WireNode("toggle", "", List.of(), List.of())), radio, on, SMALL);
            }
            return top + options.size() * SMALL;
        }
        return top + put(place, node, choice(node, options, selected, x, y + top, w, () -> rebuild()), on, CONTROL - 2);
    }

    private DropdownComponent choice(Live node, List<String> options, int selected, int x, int y, int w, Runnable after) {
        String shown = selected >= 0 && selected < options.size() ? options.get(selected) : "";
        DropdownComponent drop = new DropdownComponent(new Box("", x, y, w, CONTROL - 2), shown, x, w, o -> this.overlay = o);
        List<DropdownComponent.Line> lines = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            int index = i;
            lines.add(new DropdownComponent.Entry(options.get(i), "", "", "",
                    i == selected ? DropdownComponent.State.SELECTED : DropdownComponent.State.SELECTABLE, -1, List.of(), () -> {
                change(node, Fields.varint(index), 0);
                after.run();
            }));
        }
        drop.lines(lines);
        return drop;
    }

    private int button(Live node, Text label, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        Role role = Role.PRIMARY;
        byte[] raw = node.fields.get(Fields.ROLE);
        if (raw != null) {
            try {
                role = Fields.readRole(raw);
            } catch (WireException e) {
                role = Role.SECONDARY;
            }
        }
        ButtonComponent b = new ButtonComponent(new Box("", x, y, w, CONTROL), say(label), () -> press(node.id));
        b.role(switch (role) {
            case HERO -> ButtonComponent.Role.HERO;
            case PRIMARY -> ButtonComponent.Role.PRIMARY;
            case SECONDARY -> ButtonComponent.Role.SECONDARY;
            case DESTRUCTIVE -> ButtonComponent.Role.DESTRUCTIVE;
        });
        return put(place, node, b, on, CONTROL);
    }

    private int grid(Live node, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        List<Live> cells = node.children.stream().filter(c -> c.bool(Fields.VISIBLE, true)).toList();
        if (cells.stream().anyMatch(c -> c.kind.equals("product"))) {
            return cards(node, cells, x, y, w, on, place);
        }
        int columns = Math.max(1, node.varint(Fields.COLUMNS, 1));
        Box[] cols = new Box("", x, y, w, CONTROL).columns(columns, GAP);
        int rows = (cells.size() + columns - 1) / columns;
        for (int i = 0; i < cells.size(); i++) {
            Box c = cols[i % columns];
            build(cells.get(i), c.x(), y + (i / columns) * (CONTROL + GAP), c.w(), false, on, place);
        }
        return rows == 0 ? 0 : rows * (CONTROL + GAP) - GAP;
    }

    private int footprints(Live node, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        int cols = node.varint(FootprintWire.COLS, 0);
        int rows = node.varint(FootprintWire.ROWS, 0);
        List<FootprintWire.Piece> pieces;
        try {
            pieces = FootprintWire.readPieces(node.fields.get(FootprintWire.PIECES));
        } catch (WireException | NullPointerException e) {
            pieces = null;
        }
        if (pieces == null || cols < 1 || rows < 1 || cols * rows > FootprintWire.MAX_CELLS) {
            return lines(node.id, node.text(Fields.FALLBACK), x, y, w, 0, place);
        }
        Map<ItemView, FootprintWire.Piece> byItem = new IdentityHashMap<>();
        FootprintGridComponent grid = new FootprintGridComponent(new Box("", x, y, cols * 18, rows * 18), cols, rows)
                .rules(new dev.dryaides.minuit.footprint.FootprintRules<>() {
                    @Override
                    public dev.dryaides.minuit.footprint.Size size(ItemView item) {
                        FootprintWire.Piece p = byItem.get(item);
                        return p.turned() ? new dev.dryaides.minuit.footprint.Size(p.h(), p.w())
                                : new dev.dryaides.minuit.footprint.Size(p.w(), p.h());
                    }
                })
                .turning(node.bool(FootprintWire.TURNING, true))
                .exchanges(true);
        grid.rarity(item -> Rarity.values()[byItem.get(item).rarity()])
                .art(item -> byItem.get(item).image() instanceof Image.Item ? null : art(byItem.get(item).image()))
                .tips(item -> {
                    FootprintWire.Piece p = byItem.get(item);
                    List<String> tip = new ArrayList<>();
                    tip.add(say(p.name()));
                    p.lore().forEach(t -> tip.add(say(t)));
                    return tip;
                });
        byte[] blocked = node.fields.get(FootprintWire.BLOCKED);
        java.util.BitSet bad = java.util.BitSet.valueOf(blocked == null ? new byte[0] : blocked);
        for (int cell = bad.nextSetBit(0); cell >= 0 && cell < cols * rows; cell = bad.nextSetBit(cell + 1)) {
            grid.model().block(cell % cols, cell / cols, true);
        }
        for (FootprintWire.Piece p : pieces) {
            String id = p.image() instanceof Image.Item item ? item.id() : "minecraft:air";
            ItemView view = new ItemView(id, (int) Math.min(Integer.MAX_VALUE, p.count()), null);
            byItem.put(view, p);
            try {
                grid.place(view, p.col(), p.row(), p.turned());
            } catch (IllegalArgumentException | IllegalStateException e) {
            }
        }
        grid.onMove(m -> {
            if (m.from() == null) {
                return false;
            }
            FootprintWire.Piece moved = byItem.get(m.item());
            Outcome o = m.outcome();
            List<FootprintWire.Piece> after = new ArrayList<>();
            for (FootprintWire.Piece p : FootprintWire.readPieces(node.fields.get(FootprintWire.PIECES))) {
                if (p.id().equals(moved.id())) {
                    after.add(placed(p, o.col(), o.row(), m.turned()));
                } else if (o.kind() == Outcome.Kind.SWAP && p.col() + p.row() * cols == o.other()) {
                    after.add(placed(p, m.from().col(), m.from().row(), p.turned()));
                } else {
                    after.add(p);
                }
            }
            this.confirmed.putIfAbsent(node.id, node.fields.get(FootprintWire.PIECES));
            node.fields.put(FootprintWire.PIECES, FootprintWire.pieces(after));
            emit(node, FootprintWire.move(new FootprintWire.Move(moved.id(), "", o.col(), o.row(), m.turned(),
                    FootprintWire.Mode.MOVE)));
            return true;
        });
        return put(place, node, grid, on, rows * 18);
    }

    private static FootprintWire.Piece placed(FootprintWire.Piece p, int col, int row, boolean turned) {
        boolean flip = turned != p.turned();
        return new FootprintWire.Piece(p.id(), col, row, flip ? p.h() : p.w(), flip ? p.w() : p.h(), turned,
                p.image(), p.count(), p.rarity(), p.argb(), p.name(), p.lore());
    }

    private static final int CARD = 92;

    private int product(Live node, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        ProductCardComponent card = new ProductCardComponent(new Box("", x, y, w, CARD), productOf(node), currency())
                .balance(balance());
        card.onBuy(say(Text.tr("minuit.shop.add", "Add to cart")), p -> press(node.id));
        return put(place, node, card, on, CARD);
    }

    private int cart(Live node, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        Cart cart = cartOf(node);
        Currency currency = currency();
        int footer = GAP + priceH(currency) + 2 + LINE + GAP + SMALL;
        int h = CartComponent.ROW * Math.max(2, cart.lines().size()) + footer;
        CartComponent view = new CartComponent(new Box("", x, y, w, h), cart, currency).balance(balance());
        Text checkout = node.text(Fields.LABEL);
        if (checkout != null) {
            view.checkoutLabel(say(checkout));
        }
        view.onChange(() -> {
            for (Live line : node.children) {
                if (line.kind.equals("product") && line.fields.containsKey(Fields.QUANTITY)
                        && line.varint(Fields.QUANTITY, 0) != cart.quantity(line.id)) {
                    change(line, Fields.varint(cart.quantity(line.id)), 0);
                }
            }
            rebuild();
        });
        view.onCheckout(() -> confirm(node, currency));
        return put(place, node, view, on, h);
    }

    private Cart paying;
    private int payingSeq;

    private BaseComponent confirming;
    private String confirmingCart;
    private Cart confirmingLines;

    private void confirm(Live node, Currency currency) {
        Cart snapshot = cartOf(node);
        Text label = node.text(Fields.LABEL);
        this.confirmingCart = node.id;
        this.confirmingLines = snapshot;
        this.confirming = this.overlay = CheckoutComponent.dialog(new Box("", this.left, this.top, this.width, this.height),
                say(Text.tr("minuit.shop.confirm", "Buy these?")), snapshot, currency, this::balance,
                label == null ? say(Text.tr("minuit.shop.checkout", "Checkout")) : say(label),
                say(Text.tr("gui.cancel", "Cancel")), () -> {
                    this.overlay = null;
                    this.confirming = null;
                    press(node.id, snapshot.total());
                    this.paying = snapshot;
                    this.payingSeq = this.seq;
                }).onCancel(() -> {
                    this.overlay = null;
                    this.confirming = null;
                });
        ((DialogComponent) this.confirming).open(this);
    }

    private void bought(Live cart, byte[] value, int ack) {
        int before = cart.varint(Fields.PURCHASES, 0);
        int now;
        try {
            now = Fields.readVarint(value);
        } catch (WireException e) {
            return;
        }
        if (now > before && this.paying != null && ack >= this.payingSeq) {
            dev.dryaides.minuit.internal.port.Platform.toasts().show("minuit", ShopToast.bought(this.words,
                    say(Text.tr("minuit.shop.bought.title", "Purchase complete")), this.paying, currency()));
            this.paying = null;
        }
    }

    private void refused(Live cart, byte[] value, int ack) {
        int before = cart.varint(Fields.REFUSALS, 0);
        int now;
        try {
            now = Fields.readVarint(value);
        } catch (WireException e) {
            return;
        }
        if (now > before && this.paying != null && ack >= this.payingSeq) {
            Text reason = cart.text(Fields.REASON);
            dev.dryaides.minuit.internal.port.Platform.toasts().show("minuit", dev.dryaides.minuit.widget.ToastSpec.of(
                    say(Text.tr("minuit.shop.refused.title", "Purchase refused")),
                    reason == null ? "" : say(reason)).key(ShopToast.KEY));
            this.paying = null;
        }
    }

    private final Map<String, Integer> shelf = new HashMap<>();

    private final Map<String, ShopFilter> filters = new HashMap<>();

    private int cards(Live node, List<Live> cells, int x, int y, int w, boolean on, Consumer<BaseComponent> place) {
        List<String> categories = new ArrayList<>();
        for (Live c : cells) {
            String cat = productOf(c).category();
            if (!cat.isEmpty() && !categories.contains(cat)) {
                categories.add(cat);
            }
        }
        String key = node.id.isEmpty() ? "grid@" + System.identityHashCode(node) : node.id;
        ShopFilter filter = this.filters.computeIfAbsent(key, k -> new ShopFilter());
        int top = 0;
        if (place != null) {
            Consumer<BaseComponent> bar = part -> {
                part.active(on);
                if (part instanceof TextFieldComponent) {
                    this.byId.put(key + "#search", part);
                }
                place.accept(part);
            };
            ShopFilterBar.build(x, y, w, filter, this.words, bar, o -> this.overlay = o, this::rebuild);
        }
        top += ShopFilterBar.height() + GAP;
        List<Live> shown = cells;
        if (!categories.isEmpty()) {
            int picked = Maths.clamp(this.shelf.getOrDefault(key, 0), 0, categories.size());
            List<String> labels = new ArrayList<>();
            labels.add(say(Text.tr("minuit.shop.all", "All")));
            labels.addAll(categories);
            if (place != null) {
                TabsComponent tabs = new TabsComponent(new Box("", x, y + top, w, TAB), labels, picked, i -> {
                    this.shelf.put(key, i);
                    rebuild();
                });
                tabs.active(on);
                place.accept(tabs);
            }
            top += TAB + 3 + GAP + 2;
            if (picked > 0) {
                String cat = categories.get(picked - 1);
                shown = cells.stream().filter(c -> productOf(c).category().equals(cat)).toList();
            }
        }
        if (filter.active()) {
            Map<Product, Live> byProduct = new java.util.IdentityHashMap<>();
            List<Product> products = new ArrayList<>();
            for (Live c : shown) {
                Product p = productOf(c);
                byProduct.put(p, c);
                products.add(p);
            }
            shown = filter.apply(products, balance()).stream().map(byProduct::get).toList();
            if (shown.isEmpty() && place != null) {
                lines("", Text.tr("minuit.shop.none", "Nothing matches"), x, y + top, w, 1, place);
                return top + SMALL;
            } else if (shown.isEmpty()) {
                return top + SMALL;
            }
        }
        int columns = Math.max(1, node.varint(Fields.COLUMNS, 2));
        Box[] cols = new Box("", x, y, w, CARD).columns(columns, GAP);
        for (int i = 0; i < shown.size(); i++) {
            Box c = cols[i % columns];
            build(shown.get(i), c.x(), y + top + (i / columns) * (CARD + GAP), c.w(), false, on, place);
        }
        int rows = (shown.size() + columns - 1) / columns;
        return top + (rows == 0 ? 0 : rows * (CARD + GAP) - GAP);
    }

    private int priceH(Currency currency) {
        return dev.dryaides.minuit.widget.PriceTag.height(this.theme, currency);
    }

    private Cart cartOf(Live node) {
        Cart cart = new Cart();
        for (Live line : node.children) {
            int quantity = line.varint(Fields.QUANTITY, 0);
            if (line.kind.equals("product") && quantity > 0 && line.bool(Fields.VISIBLE, true)) {
                cart.set(productOf(line), quantity);
            }
        }
        return cart;
    }

    private Product productOf(Live node) {
        byte[] category = node.fields.get(Fields.CATEGORY);
        String cat = "";
        if (category != null) {
            try {
                cat = Fields.readStr(category, Limits.CATEGORY);
            } catch (WireException e) {
                cat = "";
            }
        }
        Image image = node.image(Fields.IMAGE);
        return new Product(node.id, say(node.text(Fields.LABEL)), image == null ? null : Picture.of(art(image)),
                node.varlong(Fields.PRICE, 0), node.varlong(Fields.SALE, Product.NO_SALE),
                node.svarint(Fields.STOCK, Product.UNLIMITED), cat);
    }

    private Currency currency() {
        Live wallet = this.root.first("balance");
        if (wallet == null) {
            return Currency.of("", null);
        }
        Image icon = wallet.image(Fields.IMAGE);
        return Currency.of(say(wallet.text(Fields.LABEL)), icon == null ? null : art(icon));
    }

    private long balance() {
        Live wallet = this.root.first("balance");
        return wallet == null ? Long.MAX_VALUE : wallet.varlong(Fields.AMOUNT, Long.MAX_VALUE);
    }

    private static IconArt art(Image image) {
        if (image instanceof Image.Item item) {
            return ItemView.of(item.id());
        }
        Image.Sprite sprite = (Image.Sprite) image;
        return SpriteIcon.gui(sprite.id(), sprite.w(), sprite.h());
    }

    private int lines(String id, Text text, int x, int y, int w, int cap, Consumer<BaseComponent> place) {
        if (text == null) {
            return 0;
        }
        List<String> wrapped = wrap(say(text), w, cap);
        int h = wrapped.size() * LINE;
        if (place != null) {
            Lines widget = new Lines(new Box("", x, y, w, h), wrapped, text);
            place.accept(widget);
            if (!id.isEmpty()) {
                this.byId.put(id, widget);
            }
        }
        return h;
    }

    private List<String> wrap(String text, int w, int cap) {
        TextStyle style = cap > 0 ? TextStyle.DEFAULT.withMaxLines(cap) : TextStyle.DEFAULT;
        List<String> out = new ArrayList<>();
        for (TextLayout.Line line : TextLayout.lay(this.measure, text, 0, Math.max(1, w), LINE, style).lines()) {
            out.add(line.plain());
        }
        return out;
    }

    private static final class Measure extends Draw {
        private final ToIntFunction<String> font;

        Measure(ToIntFunction<String> font) {
            this.font = font;
        }

        @Override
        public int width(String text) {
            return this.font.applyAsInt(text);
        }

        @Override
        public String cut(String text, int maxWidth) {
            int end = 0;
            while (end < text.length()) {
                int next = end + Character.charCount(text.codePointAt(end));
                if (this.font.applyAsInt(text.substring(0, next)) > maxWidth) {
                    break;
                }
                end = next;
            }
            return text.substring(0, end);
        }

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
        }

        @Override
        protected void popPose() {
        }

        @Override
        public void scissor(int x0, int y0, int x1, int y1) {
        }

        @Override
        public void endScissor() {
        }

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    String say(Text text) {
        if (text == null) {
            return "";
        }
        if (text instanceof Text.Lit lit) {
            return lit.text();
        }
        Text.Tr tr = (Text.Tr) text;
        Object[] args = tr.args().stream().map(this::say).toArray();
        String found = this.words.get(tr.key(), args);
        if (!found.equals(tr.key())) {
            return found;
        }
        try {
            return dev.dryaides.minuit.internal.Fmt.apply(tr.fallback(), args);
        } catch (RuntimeException e) {
            return tr.fallback();
        }
    }

    private int color(Text text, Palette p) {
        Text.Style style = text instanceof Text.Tr tr ? tr.style() : Text.Style.PLAIN;
        return switch (style) {
            case PLAIN -> p.text();
            case MUTED -> p.textSoft();
            case ACCENT -> p.accent();
            case WARN -> p.warn();
            case GOOD -> p.get(Palette.Role.GOOD);
            case BAD -> p.get(Palette.Role.BAD);
        };
    }

    private final class Lines extends BaseComponent {
        final List<String> lines;
        final Text text;

        Lines(Box box, List<String> lines, Text text) {
            super(box);
            this.lines = lines;
            this.text = text;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            int c = this.active() ? color(this.text, theme.palette()) : theme.palette().disabledText();
            for (int i = 0; i < this.lines.size(); i++) {
                d.text(this.lines.get(i), this.x, this.y + 1 + i * LINE, c);
            }
        }
    }

    private static final class Fold extends BaseComponent {
        final String title;
        final boolean open;
        final Runnable toggle;

        Fold(Box box, String title, boolean open, Runnable toggle) {
            super(box);
            this.title = title;
            this.open = open;
            this.toggle = toggle;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Palette p = theme.palette();
            int c = !this.active() ? p.disabledText() : hovered ? p.accent() : p.text();
            IconArt arrow = theme.mark(this.open ? Icon.CARET : Icon.NEXT);
            arrow.draw(d, this.x, Draw.iconTop(this.y + (this.h - 8) / 2, arrow.height()), c, 1F);
            int tx = this.x + arrow.width() + 4;
            d.textFit(this.title, tx, this.y + (this.h - 8) / 2, this.x + this.w - tx, c);
            d.fill(this.x, this.y + this.h - 1, this.x + this.w, this.y + this.h, p.surfaceEdge());
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            return button == 0 && this.active() && isOver(mx, my) && activate();
        }

        @Override
        protected boolean navigable() {
            return true;
        }

        @Override
        protected boolean activate() {
            if (!this.active()) {
                return false;
            }
            click();
            this.toggle.run();
            return true;
        }
    }
}
