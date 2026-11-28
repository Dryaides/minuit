package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Named pages shown one at a time in one box, with a history: an app's screens on a phone, a wizard's steps, a
 * settings tree. Each page is a group of widgets placed in screen coordinates, or one container widget. Only the
 * shown page draws, takes clicks, keys and scrolls, lists keyboard stops and gives tips; a switch closes the popups
 * the page left open and takes the keyboard from its widgets. The first page added is the home page and shows first.
 *
 * <pre>{@code
 * PageStackComponent pages = add(new PageStackComponent(new Box("screen", 10, 20, 140, 180)));
 * pages.add("spawn", new TextFieldComponent(new Box("name", 14, 30, 120, 16), "", t -> { }));
 * pages.add("settings", new CheckboxComponent(new Box("silent", 14, 30, 120, 14), "Silent mode", true, on -> { }));
 * pages.show("settings");
 * pages.back(); // "spawn"
 * }</pre>
 */
public class PageStackComponent extends BaseComponent {

    private final Map<String, List<BaseComponent>> pages = new LinkedHashMap<>();
    private final List<String> history = new ArrayList<>();
    private final List<String> ahead = new ArrayList<>();
    private String current;
    private List<OverlayLayer.Entry> popups = List.of();
    private Consumer<String> onChange = name -> {
    };
    private Words words;

    @Incubating
    public PageStackComponent(Box box) {
        super(box);
    }

    /** Adds {@code widget} to the page {@code page}, which is made when new; the first page made is home. */
    @Incubating
    public <W extends BaseComponent> W add(String page, W widget) {
        List<BaseComponent> on = this.pages.computeIfAbsent(page, name -> new ArrayList<>());
        on.add(widget);
        if (this.words != null) {
            widget.words(this.words);
        }
        if (this.current == null) {
            this.current = page;
        }
        return widget;
    }

    /** Adds every widget of {@code widgets} to the page {@code page}. */
    @Incubating
    public PageStackComponent page(String page, BaseComponent... widgets) {
        this.pages.computeIfAbsent(page, name -> new ArrayList<>());
        if (this.current == null) {
            this.current = page;
        }
        for (BaseComponent widget : widgets) {
            add(page, widget);
        }
        return this;
    }

    /** Called with the page's name after every switch. */
    @Incubating
    public PageStackComponent onChange(Consumer<String> onChange) {
        this.onChange = onChange == null ? name -> {
        } : onChange;
        return this;
    }

    /** The page names in the order they were made. */
    @Incubating
    public List<String> pages() {
        return List.copyOf(this.pages.keySet());
    }

    /** The widgets of the page {@code page}, empty for an unknown name. */
    @Incubating
    public List<BaseComponent> widgets(String page) {
        List<BaseComponent> on = this.pages.get(page);
        return on == null ? List.of() : List.copyOf(on);
    }

    /** The page shown, null before any page is added. */
    @Incubating
    public String current() {
        return this.current;
    }

    /** The first page made. */
    @Incubating
    public String homePage() {
        return this.pages.isEmpty() ? null : this.pages.keySet().iterator().next();
    }

    /**
     * Shows the page {@code page}, the page left going into the history and the forward list emptied, as a browser
     * link does. False for an unknown page or the page already shown.
     */
    @Incubating
    public boolean show(String page) {
        if (!this.pages.containsKey(page) || page.equals(this.current)) {
            return false;
        }
        this.history.add(this.current);
        this.ahead.clear();
        switchTo(page);
        return true;
    }

    /** True while {@link #back} has a page to go to. */
    @Incubating
    public boolean canBack() {
        return !this.history.isEmpty();
    }

    /** True while {@link #forward} has a page to go to: after a {@link #back}, until the next {@link #show}. */
    @Incubating
    public boolean canForward() {
        return !this.ahead.isEmpty();
    }

    /** Goes to the page shown before; false with no history. */
    @Incubating
    public boolean back() {
        if (this.history.isEmpty()) {
            return false;
        }
        this.ahead.add(this.current);
        switchTo(this.history.remove(this.history.size() - 1));
        return true;
    }

    /** Goes again to the page {@link #back} left; false when there is none. */
    @Incubating
    public boolean forward() {
        if (this.ahead.isEmpty()) {
            return false;
        }
        this.history.add(this.current);
        switchTo(this.ahead.remove(this.ahead.size() - 1));
        return true;
    }

    /** Shows the {@link #homePage} like {@link #show}, so {@link #back} returns to the page left. */
    @Incubating
    public boolean home() {
        String home = homePage();
        return home != null && show(home);
    }

    private void switchTo(String page) {
        for (BaseComponent widget : shown()) {
            widget.focused(false);
        }
        for (OverlayLayer.Entry popup : this.popups) {
            OverlayLayer.close(popup);
        }
        this.popups = List.of();
        this.current = page;
        this.onChange.accept(page);
    }

    private List<BaseComponent> shown() {
        List<BaseComponent> on = this.current == null ? null : this.pages.get(this.current);
        return on == null ? List.of() : on;
    }

    @Override
    void words(Words words) {
        this.words = words;
        this.pages.values().forEach(on -> on.forEach(widget -> widget.words(words)));
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (!this.focused()) {
            shown().forEach(widget -> widget.focused(false));
        }
        OverlayLayer layer = d.layer();
        int from = layer == null ? 0 : layer.queuedCount();
        for (BaseComponent widget : shown()) {
            widget.draw(d, theme, mx, my, this.delta);
        }
        this.popups = layer == null ? List.of() : layer.queuedSince(from);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        BaseComponent widget = tipChild(mx, my);
        if (widget != null) {
            return widget.tooltipAt(mx, my);
        }
        return this.tooltipLines() != null && isOver(mx, my) ? this.tooltipLines() : null;
    }

    @Override
    public Box tooltipAvoids(double mx, double my) {
        return tipBox(mx, my, false);
    }

    @Override
    public Box tooltipRoom(double mx, double my) {
        return tipBox(mx, my, true);
    }

    private Box tipBox(double mx, double my, boolean room) {
        BaseComponent widget = tipChild(mx, my);
        return widget != null ? widget.tooltipBox(mx, my, room) : null;
    }

    private BaseComponent tipChild(double mx, double my) {
        List<BaseComponent> on = shown();
        for (int i = on.size() - 1; i >= 0; i--) {
            BaseComponent widget = on.get(i);
            if (widget.visible() && widget.tooltipAt(mx, my) != null) {
                return widget;
            }
        }
        return null;
    }

    @Override
    public Tip tipAt(double mx, double my) {
        List<BaseComponent> on = shown();
        for (int i = on.size() - 1; i >= 0; i--) {
            BaseComponent widget = on.get(i);
            Tip tip = widget.visible() ? widget.tipAt(mx, my) : null;
            if (tip != null) {
                return tip;
            }
        }
        return super.tipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.visible() || !this.active() || !isOver(mx, my)) {
            return false;
        }
        List<BaseComponent> on = shown();
        for (BaseComponent widget : on) {
            widget.focused(this.focused() && widget.visible() && widget.active() && widget.takesFocus() && widget.isOver(mx, my));
        }
        for (BaseComponent widget : List.copyOf(on)) {
            if (widget.visible() && widget.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean any = false;
        for (List<BaseComponent> on : this.pages.values()) {
            for (BaseComponent widget : on) {
                any |= widget.mouseReleased(mx, my, button);
            }
        }
        return any;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        for (BaseComponent widget : shown()) {
            if (widget.visible() && widget.mouseDragged(mx, my, button, dx, dy)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!isOver(mx, my)) {
            return false;
        }
        for (BaseComponent widget : shown()) {
            if (widget.visible() && widget.mouseScrolled(mx, my, amount)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        if (!this.active()) {
            return List.of();
        }
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent widget : PanelComponent.readingOrder(shown())) {
            if (widget.visible() && widget.active()) {
                stops.addAll(widget.stops());
            }
        }
        return stops;
    }

    @Override
    protected boolean takesFocus() {
        return shown().stream().anyMatch(BaseComponent::takesFocus);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        for (BaseComponent widget : shown()) {
            if (widget.focused() && widget.keyPressed(key, shift)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean charTyped(int codepoint) {
        for (BaseComponent widget : shown()) {
            if (widget.focused() && widget.charTyped(codepoint)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        for (List<BaseComponent> on : List.copyOf(this.pages.values())) {
            for (BaseComponent widget : List.copyOf(on)) {
                widget.tick();
            }
        }
    }

    @Override
    protected void panelClosed() {
        for (List<BaseComponent> on : List.copyOf(this.pages.values())) {
            for (BaseComponent widget : List.copyOf(on)) {
                widget.panelClosed();
            }
        }
    }
}
