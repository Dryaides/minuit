package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Theme;
import java.util.Arrays;
import java.util.List;

/**
 * A crafting recipe as the crafting table lays it out: a 3 by 3 grid of ingredients, the arrow, the result in a
 * large slot. It takes {@link #WIDTH} by {@link #HEIGHT} from the box's top left and only shows; on a screen an
 * ingredient's name is its tooltip and a recipe viewer reads the item under the mouse.
 *
 * <pre>{@code
 * ItemView c = ItemView.of("minecraft:cobblestone");
 * RecipeComponent furnace = new RecipeComponent(new Box("furnace", 0, 0, 0, 0))
 *         .ingredients(c, c, c, c, null, c, c, c, c).result(ItemView.of("minecraft:furnace"));
 * ItemTipRules.item("minecraft:furnace", item -> Tip.card().component(furnace).build(), ItemTipRules.Mode.APPEND);
 * }</pre>
 */
@Incubating
public class RecipeComponent extends BaseComponent implements ItemSource {

    private static final int GRID = 3 * SlotLayout.PITCH;
    private static final int GAP = 4;
    private static final int ARROW_W = 22;
    private static final int ARROW_H = 15;
    public static final int WIDTH = GRID + GAP + ARROW_W + GAP + SlotComponent.LARGE;
    public static final int HEIGHT = GRID;

    private final ItemView[] ingredients = new ItemView[9];
    private ItemView result;

    public RecipeComponent(Box box) {
        super(box.x(), box.y(), WIDTH, HEIGHT);
    }

    /** The ingredients in reading order, three to a row, null for an empty cell; cells past the list stay empty. */
    @Incubating
    public RecipeComponent ingredients(ItemView... items) {
        return ingredients(Arrays.asList(items));
    }

    @Incubating
    public RecipeComponent ingredients(List<ItemView> items) {
        for (int i = 0; i < this.ingredients.length; i++) {
            this.ingredients[i] = i < items.size() ? items.get(i) : null;
        }
        return this;
    }

    /** The crafted item, its count from the view. */
    @Incubating
    public RecipeComponent result(ItemView item) {
        this.result = item;
        return this;
    }

    @Incubating
    public ItemView result() {
        return this.result;
    }

    @Incubating
    public ItemView ingredient(int index) {
        return this.ingredients[index];
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int over = hovered ? cellAt(mx, my) : -1;
        for (int i = 0; i < 9; i++) {
            ItemView item = this.ingredients[i];
            SlotComponent.cell(d, theme, cellX(i), cellY(i), item, item == null ? 0 : item.count(), null, i == over,
                    false);
        }
        ProcessComponent.arrow(d, arrowX(), this.y + (HEIGHT - ARROW_H) / 2, ARROW_W, ARROW_H,
                theme.palette().track(), 0, ARROW_W);
        SlotComponent.largeCell(d, theme, resultX(), resultY(), this.result,
                this.result == null ? 0 : this.result.count(), over == 9);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        int cell = cellAt(mx, my);
        return cell < 0 ? null : cell == 9 ? this.result : this.ingredients[cell];
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        List<String> name = SlotComponent.nameTip(itemAt(mx, my));
        return name != null ? name : super.tooltipAt(mx, my);
    }

    /** 0 to 8 for an ingredient cell, 9 for the result, -1 elsewhere. */
    private int cellAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return -1;
        }
        int rx = resultX();
        int ry = resultY();
        if (mx >= rx && mx < rx + SlotComponent.LARGE && my >= ry && my < ry + SlotComponent.LARGE) {
            return 9;
        }
        int col = (int) Math.floor((mx - this.x) / SlotLayout.PITCH);
        int row = (int) Math.floor((my - this.y) / SlotLayout.PITCH);
        return col >= 0 && col < 3 && row >= 0 && row < 3 ? row * 3 + col : -1;
    }

    private int cellX(int i) {
        return this.x + i % 3 * SlotLayout.PITCH;
    }

    private int cellY(int i) {
        return this.y + i / 3 * SlotLayout.PITCH;
    }

    private int arrowX() {
        return this.x + GRID + GAP;
    }

    private int resultX() {
        return arrowX() + ARROW_W + GAP;
    }

    private int resultY() {
        return this.y + (HEIGHT - SlotComponent.LARGE) / 2;
    }
}
