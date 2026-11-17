package dev.dryaides.minuit;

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
        boolean live = active && state == State.AVAILABLE;
        boolean over = active && isOver(mx, my);
        frame.well(d, p, x, y, w, h, false, over && live);
        if (selected) {
            frame.panelEdge(d, p, x, y, w, h, 1, live ? p.primary() : p.disabledText());
        }
        IconArt art = product.picture() == null ? null : product.picture().art();
        ItemArt.fit(d, p, art, x + (w - ITEM) / 2, y + PAD, ITEM, p.text(), live);
        int band = y + PAD + ITEM + 1;
        int room = y + h - band - 1;
        if (state == State.SOLD_OUT) {
            String text = soldOutText();
            d.textShrink(text, x + 2, band, w - 4, room, 0.6F, p.disabledText());
        } else {
            int face = p.well() | 0xFF000000;
            boolean dim = !active || state == State.LOCKED;
            int ink = dim ? p.disabledText() : Shapes.readable(p.accent(), face);
            int glyph = dim ? ink : SeriesColors.reach(p.accent(), face, 0D, 3D);
            long price = product.unitPrice();
            int width = PriceTag.width(t, currency, price);
            if (width <= w - 4) {
                PriceTag.draw(d, t, currency, price, x + (w - width) / 2, band, room, ink, glyph);
            } else {
                d.textShrink(AmountFormat.compact(price), x + 2, band, w - 4, room, 0.5F, ink);
            }
        }
        if (state == State.LOCKED) {
            IconArt lock = t.icon(Icon.LOCK);
            int lx = x + w - lock.width() - 2;
            d.nextLayer();
            lock.draw(d, lx, y + 2, p.text(), 1F);
        }
    }

    @Override
    public Tip tipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (tipCard != null || tooltip != null) {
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
        if (!visible || !active || button != 0 || !isOver(mx, my) || state() != State.AVAILABLE) {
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
        return visible && active && state() == State.AVAILABLE && (onPick != null || onPickMany != null);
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
