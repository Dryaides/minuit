package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Accent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * One {@link Product} as a small cell for a grid of six or more columns: a 16 px item over its price with the
 * currency's glyph. A locked cell ({@link #locked}) dims the item and wears a lock; a sold out product dims it and
 * writes "Sold out" in place of the price. The hover tip gives the name, the price and, when locked, why.
 * {@link ProductCardComponent} is the bigger card with a buy button.
 *
 * <pre>{@code
 * Box[] places = CardComponent.grid(new Box("shop", 8, 30, 228, 0), 6, 4, 34, products.size());
 * for (int i = 0; i < places.length; i++) {
 *     add(new ProductCellComponent(places[i], products.get(i), coins).onPick(cart::add1));
 * }
 * }</pre>
 */
@Incubating
public class ProductCellComponent extends BaseComponent {
    private static final int ITEM = 16;
    private static final int PAD = 3;

    /** What the cell shows. */
    public enum State { AVAILABLE, LOCKED, SOLD_OUT }

    private final Currency currency;
    private Product product;
    private String[] lockedWhy;
    private boolean selected;
    private Mark mark = Mark.TINT;
    private Consumer<Product> onPick;
    private BiConsumer<Product, Integer> onPickMany;
    private int many;
    private Words words;
    private Theme lastTheme;

    public ProductCellComponent(Box box, Product product, Currency currency) {
        super(box);
        this.product = product == null ? Product.of("", "", null, 0) : product;
        this.currency = currency == null ? Currency.of("", null) : currency;
    }

    public ProductCellComponent product(Product product) {
        this.product = product == null ? Product.of("", "", null, 0) : product;
        return this;
    }

    public Product product() {
        return product;
    }

    /** Locks the cell; {@code why} shows in the tip ("Reach level 5"). Call with no argument to lock without a reason. */
    public ProductCellComponent locked(String... why) {
        this.lockedWhy = why == null ? new String[0] : why;
        return this;
    }

    public ProductCellComponent unlocked() {
        this.lockedWhy = null;
        return this;
    }

    /** Runs with the product when an available cell is clicked. */
    public ProductCellComponent onPick(Consumer<Product> onPick) {
        this.onPick = onPick;
        return this;
    }

    /** Runs with the product and {@code count} when an available cell is clicked with Shift held. */
    public ProductCellComponent onPickMany(int count, BiConsumer<Product, Integer> onPickMany) {
        this.many = count;
        this.onPickMany = onPickMany;
        return this;
    }

    /** How a selected cell shows: the family's ring, a square one-pixel outline, or the cell face tinted with the primary (default). */
    public enum Mark { RING, OUTLINE, TINT }

    /** Picks how {@link #selected} shows; the default is {@link Mark#TINT}, {@link Mark#RING} follows the family's corners. */
    public ProductCellComponent mark(Mark mark) {
        this.mark = mark == null ? Mark.TINT : mark;
        return this;
    }

    /** Draws the cell with the primary ring, for the product in the cart or being looked at. */
    public ProductCellComponent selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public State state() {
        if (product.soldOut()) {
            return State.SOLD_OUT;
        }
        return lockedWhy != null ? State.LOCKED : State.AVAILABLE;
    }

    @Override
    void words(Words words) {
        this.words = words;
    }

    private String soldOutText() {
        return BaseComponent.text(null, words, "minuit.shop.sold_out", "Sold out");
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        lastTheme = t;
        Palette p = t.palette();
        FrameStyle frame = t.frame();
        State state = state();
        boolean live = active() && state == State.AVAILABLE;
        boolean over = active() && isOver(mx, my);
        frame.well(d, p, x, y, w, h, false, over && live);
        boolean raised = bedrock(frame);
        int face = raised && over && live ? litWell(p) : p.well();
        boolean tinted = selected && mark == Mark.TINT;
        if (tinted) {
            int color = live ? p.primary() : p.disabledText();
            face = Shapes.mix(p.well() | 0xFF000000, color | 0xFF000000, 0.3F);
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, face);
        } else if (raised && over && live) {
            d.fill(x + 1, y + 1, x + w - 1, y + h - 1, face);
        }
        if (raised) {
            relief(d, p, face);
        }
        if (selected && !tinted) {
            int color = live ? p.primary() : p.disabledText();
            if (mark == Mark.OUTLINE) {
                Shapes.ring(d, x, y, w, h, 0, color);
            } else {
                frame.panelEdge(d, p, x, y, w, h, 1, color);
                if (raised && h >= 5) {
                    lip(d, color | 0xFF000000);
                }
            }
        }
        IconArt art = product.picture() == null ? null : product.picture().art();
        ItemArt.fit(d, p, art, x + (w - ITEM) / 2, y + PAD, ITEM, p.text(), live);
        int band = y + PAD + ITEM + 1;
        int room = y + h - band - 1;
        if (state == State.SOLD_OUT) {
            String text = soldOutText();
            d.textShrink(text, x + 2, band, w - 4, room, 0.6F, p.disabledText());
        } else {
            int priceFace = p.well() | 0xFF000000;
            boolean dim = !active() || state == State.LOCKED;
            int ink = dim ? p.disabledText() : Shapes.readable(p.accent(), priceFace);
            int glyph = dim ? ink : SeriesColors.reach(p.accent(), priceFace, 0D, 3D);
            long price = product.unitPrice();
            int width = PriceTag.width(t, currency, price);
            if (width <= w - 4) {
                PriceTag.draw(d, t, currency, price, x + (w - width) / 2, band, room, ink, glyph);
            } else {
                d.textShrink(AmountFormat.compact(price), x + 2, band, w - 4, room, 0.5F, ink);
            }
        }
        if (state == State.LOCKED) {
            IconArt lock = t.mark(Icon.LOCK);
            int lx = x + w - lock.width() - 2;
            d.nextLayer();
            lock.draw(d, lx, y + 2, p.text(), 1F);
        }
    }

    /**
     * Bedrock's well is sunken (shaded top, lit bottom) for slots; a product tile stands up instead, so its edge rows
     * swap: lit top, shaded bottom, both taken from {@code face} so a tinted cell keeps the same relief in its hue.
     */
    private void relief(Draw d, Palette p, int face) {
        if (h < 5) {
            return;
        }
        int rows = h >= 10 ? 2 : 1;
        boolean dark = Accent.dark(p);
        d.fill(x + 1, y + 1, x + w - 1, y + 1 + rows, Shapes.mix(face, 0xFFFFFFFF, dark ? 0.12F : 0.25F));
        d.fill(x + 1, y + h - 1 - rows, x + w - 1, y + h - 1, Shapes.mix(face, p.wellEdge(), 0.45F));
    }

    /**
     * The ring's thick bottom on a raised tile. Bedrock's panelEdge leaves the trim ledge it repaints in the surface
     * colour at (1, h-5), (1..2, h-4) and their mirrors, between the side lines and the lip: those take the mark too.
     * Row h-2 starts at x+2 because the ring's chamfer does there.
     */
    private void lip(Draw d, int color) {
        int rows = h >= 10 ? 2 : 1;
        if (rows == 2) {
            d.fill(x + 1, y + h - 3, x + w - 1, y + h - 2, color);
        }
        d.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, color);
        if (w >= 8 && h >= 9) {
            d.fill(x + 1, y + h - 5, x + 2, y + h - 4, color);
            d.fill(x + w - 2, y + h - 5, x + w - 1, y + h - 4, color);
            d.fill(x + 1, y + h - 4, x + 3, y + h - 3, color);
            d.fill(x + w - 3, y + h - 4, x + w - 1, y + h - 3, color);
        }
    }

    /** The product tile's fill under the mouse: 10 percent above the shared Bedrock well's hover (0.07 / 0.08). */
    private static int litWell(Palette p) {
        boolean dark = Accent.dark(p);
        return Shapes.mix(p.well(), dark ? 0xFFFFFFFF : 0xFF000000, dark ? 0.077F : 0.088F);
    }

    private static boolean bedrock(FrameStyle style) {
        FrameStyle shape = style instanceof GlassFrame glass ? glass.base() : style;
        return FrameStyles.isBedrock(shape);
    }

    @Override
    public Tip tipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (tipCard != null || tooltipLines() != null) {
            return super.tipAt(mx, my);
        }
        Tip.Builder tip = Tip.card().title(product.name());
        if (state() == State.SOLD_OUT) {
            tip.line(soldOutText());
            return tip.build();
        }
        if (product.limited()) {
            tip.line(ShopWords.stock(words, product.stock()));
        }
        String name = currency.name().isEmpty() ? "" : " " + currency.name();
        tip.line(currency.icon(lastTheme), Span.of(currency.text(product.unitPrice()) + name, Palette.Role.ACCENT));
        if (lockedWhy != null) {
            for (String why : lockedWhy) {
                tip.line(why);
            }
        } else if (onPick != null || onPickMany != null) {
            tip.rule();
            if (onPick != null) {
                tip.hint(ShopWords.add(words, "{mouse:left}", 1));
            }
            if (onPickMany != null) {
                tip.hint(ShopWords.add(words, "{Shift}", many));
            }
        }
        return tip.build();
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        lines.add(product.name());
        if (state() == State.SOLD_OUT) {
            lines.add(soldOutText());
        } else {
            lines.add(currency.text(product.unitPrice()) + (currency.name().isEmpty() ? "" : " " + currency.name()));
            if (lockedWhy != null) {
                lines.addAll(List.of(lockedWhy));
            }
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible() || !active() || button != 0 || !isOver(mx, my) || state() != State.AVAILABLE) {
            return false;
        }
        pick();
        return true;
    }

    private void pick() {
        if (onPickMany != null && heldKeys().shift()) {
            onPickMany.accept(product, many);
        } else if (onPick != null) {
            onPick.accept(product);
        }
    }

    @Override
    protected boolean navigable() {
        return visible() && active() && state() == State.AVAILABLE && (onPick != null || onPickMany != null);
    }

    @Override
    protected boolean activate() {
        if (!navigable()) {
            return false;
        }
        pick();
        return true;
    }
}
