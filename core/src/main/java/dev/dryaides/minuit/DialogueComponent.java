package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * A character speaking in a screen: the speaker's name on a plate, an optional portrait, the words, then the
 * answers the player can pick. Drawn by the theme, so it follows the family like any panel.
 *
 * <pre>{@code
 * DialogueComponent talk = add(new DialogueComponent(at(new Box("talk", 40, 150, 300, 80))))
 *         .speaker("Smith").picture(ItemView.of("minecraft:anvil"))
 *         .text(words.get("mymod.smith.greet"))
 *         .reveal(40);
 * talk.choice(words.get("mymod.smith.trade"), this::openTrade);
 * talk.choice(ItemView.of("minecraft:iron_ingot"), words.get("mymod.smith.bring"), this::giveIron);
 * talk.choice(words.get("mymod.bye"), this::onClose).seen(2, true);
 * talk.disabled(1, true, words.get("mymod.smith.need_iron"));
 * }</pre>
 *
 * <p>Words longer than the box go on pages; a "\n" starts a new line. With {@link #reveal} the letters come in at
 * that many a second (at once with reduced motion). A click in the box, Enter or Space first shows the whole page,
 * then turns to the next one, and on the last page with no answers calls {@link #onContinue}; a blinking mark says
 * there is more. The answers show once the last page is whole: a click, the arrows then Enter or Space, or the
 * digit keys 1 to 9 pick one. An answer already {@link #seen} is faint; a {@link #disabled(int, boolean, String...)}
 * one is skipped, its reason as the tip.
 */
@Incubating
public class DialogueComponent extends BaseComponent {

    /** The height of an answer row; 18 when an answer shows an item, so the item keeps its 16 px. */
    public static final int CHOICE_H = 12;
    /** Pixels between two lines of words. */
    public static final int LINE = 10;
    /** Incubating. Rows the {@link #tail} takes past the panel, inside the box. */
    public static final int TAIL = 4;

    static final int PAD = 6;
    static final int PORTRAIT = 20;
    static final int NAME_H = 11;
    private static final int NAME_GAP = 3;
    private static final int CHOICE_GAP = 3;
    /** Columns of an answer row from its left: the selection arrow, the key digit, then the icons and the words. */
    private static final int ARROW_W = 7;
    private static final int KEY_W = 6;
    private static final int COLUMN_GAP = 3;
    private static final int BLINK_MS = 400;

    private static final class Choice {
        final IconArt icon;
        final String label;
        final Runnable action;
        boolean seen;
        boolean off;
        List<String> reason = List.of();

        Choice(IconArt icon, String label, Runnable action) {
            this.icon = icon;
            this.label = label == null ? "" : label;
            this.action = action;
        }
    }

    private String speaker = "";
    private IconArt portrait;
    private AsyncImage portraitSkin;
    private String text = "";
    private int charsPerSecond;
    private Runnable onContinue;
    private final List<Choice> choices = new ArrayList<>();

    private List<List<String>> pages = List.of(List.of());
    private String laidText;
    private int laidWidth = -1;
    private int laidPerPage = -1;
    private int laidFont = -1;
    private Class<?> laidBy;
    /** The Draw of the last frame: words are measured in the font they are drawn in; the kit's measure before that. */
    private Draw measure;
    private int page;
    private long revealAt;
    private boolean revealDone = true;
    private int cursor = -1;
    private int hoverChoice = -1;
    private SurfaceSide tailEdge;
    private int tailX;
    private boolean speakerRight;

    @Incubating
    public DialogueComponent(Box box) {
        super(box);
    }

    /** The speaker's name, on a plate at the top; empty for none. */
    @Incubating
    public DialogueComponent speaker(String name) {
        this.speaker = name == null ? "" : name;
        return this;
    }

    /** A picture of the speaker beside the words: an item, a sprite, a glyph. Null for none. */
    @Incubating
    public DialogueComponent picture(IconArt art) {
        this.portrait = art;
        this.portraitSkin = null;
        return this;
    }

    /** A player's face beside the words, from a skin as {@link PlayerHeadComponent} takes it. */
    @Incubating
    public DialogueComponent skin(AsyncImage skin) {
        this.portraitSkin = skin;
        this.portrait = null;
        return this;
    }

    /**
     * A tail on the panel's {@code edge} ({@link SurfaceSide#TOP} or {@link SurfaceSide#BOTTOM}) pointing at screen
     * x {@code anchorX}, toward the speaker standing above or below the box, as {@link BubbleComponent#anchorX}
     * does. The panel gives up {@link #TAIL} rows of the box to it. Null or a side edge removes it.
     */
    @Incubating
    public DialogueComponent tail(SurfaceSide edge, int anchorX) {
        this.tailEdge = edge == SurfaceSide.TOP || edge == SurfaceSide.BOTTOM ? edge : null;
        this.tailX = anchorX;
        return this;
    }

    /**
     * Which side the speaker stands on: {@link SurfaceSide#RIGHT} puts the name plate and the picture on the right
     * and the words on the left, for the other party in a talk; anything else keeps them on the left.
     */
    @Incubating
    public DialogueComponent speakerSide(SurfaceSide side) {
        this.speakerRight = side == SurfaceSide.RIGHT;
        return this;
    }

    /** New words: back to the first page, revealed again when {@link #reveal} is on. */
    @Incubating
    public DialogueComponent text(String text) {
        String next = text == null ? "" : text;
        if (next.equals(this.text)) {
            return this;
        }
        this.text = next;
        return restart();
    }

    /** Back to the first page of the same words, revealed again when {@link #reveal} is on. */
    @Incubating
    public DialogueComponent restart() {
        this.page = 0;
        restartReveal();
        return this;
    }

    @Incubating
    public String text() {
        return text;
    }

    /** Letters a second as the words come in; 0, the default, shows them at once. */
    @Incubating
    public DialogueComponent reveal(int charsPerSecond) {
        this.charsPerSecond = Math.max(0, charsPerSecond);
        restartReveal();
        return this;
    }

    /** Called when the player goes on past the last page of words that have no answers. */
    @Incubating
    public DialogueComponent onContinue(Runnable onContinue) {
        this.onContinue = onContinue;
        return this;
    }

    /** Adds an answer; its digit key is its place, from 1. */
    @Incubating
    public DialogueComponent choice(String label, Runnable action) {
        return choice(null, label, action);
    }

    /** Adds an answer after an icon: an item, a sprite, or a glyph in the row's ink. */
    @Incubating
    public DialogueComponent choice(IconArt icon, String label, Runnable action) {
        choices.add(new Choice(icon, label, action));
        return this;
    }

    /** Removes every answer, for the next line of the talk. */
    @Incubating
    public DialogueComponent clearChoices() {
        choices.clear();
        cursor = -1;
        return this;
    }

    @Incubating
    public int choiceCount() {
        return choices.size();
    }

    /** An answer the player has picked before, drawn faint; it can still be picked. */
    @Incubating
    public DialogueComponent seen(int index, boolean seen) {
        if (index >= 0 && index < choices.size()) {
            choices.get(index).seen = seen;
        }
        return this;
    }

    /** Takes one answer out: drawn faint, skipped by the keys, {@code reason} as its tip. */
    @Incubating
    public DialogueComponent disabled(int index, boolean on, String... reason) {
        if (index >= 0 && index < choices.size()) {
            Choice c = choices.get(index);
            c.off = on;
            c.reason = on && reason != null ? List.of(reason) : List.of();
        }
        return this;
    }

    public DialogueComponent active(boolean active) {
        this.active = active;
        return this;
    }

    @Override
    public DialogueComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /** The page shown, from 0. */
    @Incubating
    public int page() {
        lay();
        return page;
    }

    @Incubating
    public int pageCount() {
        lay();
        return pages.size();
    }

    /** True while the letters of the page are still coming in. */
    @Incubating
    public boolean revealing() {
        lay();
        if (revealDone) {
            return false;
        }
        if (charsPerSecond <= 0 || still()) {
            revealDone = true;
            return false;
        }
        long shown = (BaseComponent.clock().getAsLong() - revealAt) * charsPerSecond / 1000L;
        if (shown >= pageChars()) {
            revealDone = true;
        }
        return !revealDone;
    }

    /** True once the answers show: the last page, whole. */
    @Incubating
    public boolean choosing() {
        lay();
        return !choices.isEmpty() && page == pages.size() - 1 && !revealing();
    }

    /** The answer under the keyboard, -1 for none. */
    @Incubating
    public int cursor() {
        return cursor;
    }

    /**
     * What a click in the box, Enter or Space does when no answer is picked: shows the whole page, else turns to the
     * next, else calls {@link #onContinue}. False when there was nothing to do.
     */
    @Incubating
    public boolean advance() {
        lay();
        if (revealing()) {
            revealDone = true;
            return true;
        }
        if (page < pages.size() - 1) {
            page++;
            restartReveal();
            return true;
        }
        if (choices.isEmpty() && onContinue != null) {
            onContinue.run();
            return true;
        }
        return false;
    }

    /** Picks answer {@code index} as a click would; false when the answers are not showing or it is disabled. */
    @Incubating
    public boolean choose(int index) {
        if (!active || !choosing() || index < 0 || index >= choices.size() || choices.get(index).off) {
            return false;
        }
        cursor = index;
        BaseComponent.click();
        Runnable action = choices.get(index).action;
        if (action != null) {
            action.run();
        }
        return true;
    }

    private void restartReveal() {
        revealAt = BaseComponent.clock().getAsLong();
        revealDone = charsPerSecond <= 0 || still();
    }

    /** True when nothing may move: reduced motion, or the motion style "none". */
    private boolean still() {
        return BaseComponent.reducedMotion() || motion() == MotionStyle.NONE;
    }

    private int pageChars() {
        int n = 0;
        for (String line : pages.get(Math.min(page, pages.size() - 1))) {
            n += line.length();
        }
        return n;
    }

    // --- layout -------------------------------------------------------------------------------

    private boolean hasPortrait() {
        return portrait != null || portraitSkin != null;
    }

    private int portraitRoom() {
        return hasPortrait() ? PORTRAIT + PAD - 1 : 0;
    }

    private int textLeft() {
        return x + PAD + (speakerRight ? 0 : portraitRoom());
    }

    private int textRight() {
        return x + w - PAD - (speakerRight ? portraitRoom() : 0);
    }

    /** The panel's top: below the tail when it points up. */
    private int bodyY() {
        return y + (tailEdge == SurfaceSide.TOP ? TAIL : 0);
    }

    /** The panel's bottom edge, past its last row: above the tail when it points down. */
    private int bodyBottom() {
        return y + h - (tailEdge == SurfaceSide.BOTTOM ? TAIL : 0);
    }

    private int textTop() {
        return bodyY() + PAD + (speaker.isEmpty() ? 0 : NAME_H + NAME_GAP);
    }

    /** The answers fill the box's bottom, but never start above the portrait's bottom edge plus the gap. */
    private int choicesTop() {
        int fromBottom = bodyBottom() - PAD - choices.size() * choiceH();
        return hasPortrait() && !rowsBeside() ? Math.max(fromBottom, textTop() + PORTRAIT + CHOICE_GAP) : fromBottom;
    }

    /**
     * True when answers pushed below the portrait would run past the panel's bottom edge: they then stand at the
     * bottom beside the portrait's column instead.
     */
    private boolean rowsBeside() {
        return hasPortrait() && textTop() + PORTRAIT + CHOICE_GAP + choices.size() * choiceH() > bodyBottom();
    }

    /** The left of an answer row. */
    private int rowX() {
        return x + PAD + (rowsBeside() && !speakerRight ? portraitRoom() : 0);
    }

    /** The width of an answer row. */
    private int rowW() {
        return w - 2 * PAD - (rowsBeside() ? portraitRoom() : 0);
    }

    private int textBottom() {
        return choices.isEmpty() ? bodyBottom() - PAD : choicesTop() - CHOICE_GAP;
    }

    /** The height of every answer row: {@link #CHOICE_H}, or 18 when one of the answers shows an item. */
    int choiceH() {
        for (Choice c : choices) {
            if (c.icon != null && ItemArt.isItem(c.icon)) {
                return ItemArt.ITEM_ROW;
            }
        }
        return CHOICE_H;
    }

    private int iconSide(IconArt icon) {
        return Math.min(icon.height(), choiceH() - 2);
    }

    /** The width of the icon column with its gap, the widest answer icon's; 0 when no answer has one. */
    private int iconColumn() {
        int widest = 0;
        for (Choice c : choices) {
            if (c.icon != null) {
                widest = Math.max(widest, iconSide(c.icon));
            }
        }
        return widest == 0 ? 0 : widest + COLUMN_GAP;
    }

    /** Where the words of an answer start, from the row's left. */
    private int wordsX() {
        return ARROW_W + KEY_W + COLUMN_GAP + iconColumn();
    }

    int linesPerPage() {
        return Math.max(1, (textBottom() - textTop() + LINE - RowLook.FONT_H) / LINE);
    }

    /** The words cut into pages of {@code perPage} lines of {@code width} pixels; "\n" breaks a line. */
    static List<List<String>> paginate(String text, int width, int perPage) {
        return paginate(TextMeasure.draw(), text, width, perPage);
    }

    /** As {@link #paginate(String, int, int)}, measured by {@code measure}'s font. */
    static List<List<String>> paginate(Draw measure, String text, int width, int perPage) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            lines.addAll(measure.wrapAll(paragraph, Math.max(1, width)));
        }
        List<List<String>> out = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += perPage) {
            out.add(List.copyOf(lines.subList(i, Math.min(lines.size(), i + perPage))));
        }
        if (out.isEmpty()) {
            out.add(List.of());
        }
        return out;
    }

    private void lay() {
        int width = textRight() - textLeft();
        int perPage = linesPerPage();
        Draw m = measure != null ? measure : TextMeasure.draw();
        if (text.equals(laidText) && width == laidWidth && perPage == laidPerPage && laidFont == TextMeasure.fontGeneration()
                && laidBy == m.getClass()) {
            return;
        }
        laidBy = m.getClass();
        laidText = text;
        laidWidth = width;
        laidPerPage = perPage;
        laidFont = TextMeasure.fontGeneration();
        pages = paginate(m, text, width, perPage);
        page = Math.min(page, pages.size() - 1);
    }

    private int choiceAt(double mx, double my) {
        if (!choosing() || mx < rowX() || mx >= rowX() + rowW()) {
            return -1;
        }
        int top = choicesTop();
        if (my < top) {
            return -1;
        }
        int i = (int) ((my - top) / choiceH());
        return i < choices.size() ? i : -1;
    }

    // --- drawing ------------------------------------------------------------------------------

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        measure = d;
        lay();
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        int top = bodyY();
        frame.panel(d, p, x, top, w, bodyBottom() - top);
        if (tailEdge != null) {
            int tip = Math.max(x + PAD + TAIL, Math.min(x + w - PAD - TAIL - 1, tailX));
            boolean down = tailEdge == SurfaceSide.BOTTOM;
            frame.tail(d, p, tip, down ? bodyBottom() - 1 : top, TAIL, down);
        }
        int ink = active ? p.text() : p.textFaint();
        int faint = p.textFaint();

        if (!speaker.isEmpty()) {
            int room = w - 2 * PAD - 8;
            String name = d.ellipsize(speaker, Math.max(0, room));
            int nw = d.width(name) + 7;
            int nx = speakerRight ? x + w - PAD - nw : x + PAD;
            frame.plate(d, p, nx, top + PAD, nw, NAME_H, active ? p.primary() : FormLook.disabledFace(p), 0);
            d.text(name, nx + 4, top + PAD + (NAME_H - RowLook.FONT_H) / 2 + 1, active ? p.primaryText() : p.disabledText());
        }
        if (hasPortrait()) {
            int px = speakerRight ? x + w - PAD - PORTRAIT : x + PAD;
            int py = textTop();
            frame.well(d, p, px, py, PORTRAIT, PORTRAIT, false);
            if (portraitSkin != null) {
                AvatarComponent.paint(d, theme, AvatarComponent.initialsOf(speaker), AvatarComponent.faceOf(p, speaker),
                        portraitSkin, active, px + 2, py + 2, PORTRAIT - 4);
            } else {
                ItemArt.fit(d, p, portrait, px + 2, py + 2, PORTRAIT - 4, ink, active);
            }
        }

        boolean still = revealing();
        long shown = still ? (BaseComponent.clock().getAsLong() - revealAt) * charsPerSecond / 1000L : Long.MAX_VALUE;
        List<String> lines = pages.get(page);
        int tx = textLeft();
        int ty = textTop();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (shown <= 0) {
                break;
            }
            String part = shown >= line.length() ? line : line.substring(0, (int) shown);
            d.text(part, tx, ty + i * LINE, ink);
            shown -= line.length();
        }

        boolean more = page < pages.size() - 1 || choices.isEmpty() && onContinue != null;
        if (!still && more && active) {
            long now = BaseComponent.clock().getAsLong();
            if (still() || (now / BLINK_MS) % 2 == 0) {
                IconArt mark = theme.icon(Icon.CARET);
                mark.draw(d, textRight() - mark.width(), textBottom() - mark.height(), p.markInk(), 1F);
            }
        }

        hoverChoice = hovered ? choiceAt(mx, my) : -1;
        if (!choosing()) {
            return;
        }
        int rowsTop = choicesTop();
        int rx = rowX();
        int rw = rowW();
        int rowH = choiceH();
        int iconX = rx + ARROW_W + KEY_W + COLUMN_GAP;
        int wordsX = rx + wordsX();
        IconArt arrow = theme.icon(Icon.NEXT);
        for (int i = 0; i < choices.size(); i++) {
            Choice c = choices.get(i);
            int ry = rowsTop + i * rowH;
            boolean live = active && !c.off;
            boolean lit = live && (i == hoverChoice || keyboardOn() && i == cursor);
            if (lit) {
                frame.row(d, p, rx, ry, rw, rowH, RowLook.tint(p, 1F));
                arrow.draw(d, rx + 1 + (ARROW_W - 1 - arrow.width()) / 2, ry + (rowH - arrow.height()) / 2, p.markInk(), 1F);
            }
            // Seen answers stay readable in the secondary text; only an answer that cannot be picked goes faint.
            int rowInk = !live ? faint : c.seen ? p.textSoft() : ink;
            int textY = RowLook.textY(ry, rowH);
            if (i < 9) {
                String key = Integer.toString(i + 1);
                d.text(key, rx + ARROW_W + (KEY_W - (d.width(key) - 1)) / 2, textY, faint);
            }
            if (c.icon != null) {
                int side = iconSide(c.icon);
                ItemArt.fit(d, p, c.icon, iconX, ry + (rowH - side) / 2, side, rowInk, live);
            }
            d.text(d.ellipsize(c.label, Math.max(0, rx + rw - 2 - wordsX)), wordsX, textY, rowInk);
        }
    }

    // --- input --------------------------------------------------------------------------------

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!visible || !isOver(mx, my)) {
            return null;
        }
        int i = choiceAt(mx, my);
        if (i >= 0) {
            Choice c = choices.get(i);
            if (c.off && !c.reason.isEmpty()) {
                return c.reason;
            }
            int room = rowW() - wordsX() - 2;
            if (TextMeasure.width(c.label) > room) {
                return List.of(c.label);
            }
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible || !active || button != 0 || !isOver(mx, my)) {
            return false;
        }
        int i = choiceAt(mx, my);
        if (i >= 0) {
            choose(i);
            return true;
        }
        advance();
        return true;
    }

    @Override
    protected boolean navigable() {
        return active;
    }

    @Override
    protected void enter(boolean forward) {
        if (choosing() && !enabled(cursor)) {
            cursor = step(forward ? -1 : choices.size(), forward ? 1 : -1);
        }
    }

    private boolean enabled(int i) {
        return i >= 0 && i < choices.size() && !choices.get(i).off;
    }

    /** The next answer that can be picked from {@code from} in direction {@code dir}, wrapping; -1 when none can. */
    int step(int from, int dir) {
        int n = choices.size();
        for (int k = 1; k <= n; k++) {
            int i = Math.floorMod(from + dir * k, n);
            if (enabled(i)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected boolean activate() {
        if (!active) {
            return false;
        }
        if (choosing() && enabled(cursor)) {
            return choose(cursor);
        }
        if (choosing()) {
            // the answers just came in under the keyboard: the key puts it on the first one, the next key picks
            int first = step(-1, 1);
            if (first >= 0) {
                cursor = first;
                return true;
            }
        }
        return advance();
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!visible || !active) {
            return false;
        }
        switch (key) {
            case UP, DOWN -> {
                if (!choosing()) {
                    // answers are on the way: the arrows wait for them rather than leave the dialogue
                    return !choices.isEmpty();
                }
                int from = cursor < 0 ? (key == InputKey.DOWN ? -1 : choices.size()) : cursor;
                int next = step(from, key == InputKey.DOWN ? 1 : -1);
                if (next < 0) {
                    return false;
                }
                cursor = next;
                return true;
            }
            case ENTER, SPACE -> {
                return activate();
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean charTyped(int codepoint) {
        if (!visible || !active || codepoint < '1' || codepoint > '9') {
            return false;
        }
        return choose(codepoint - '1');
    }

    @Override
    protected Box focusBox() {
        if (choosing() && cursor >= 0 && cursor < choices.size()) {
            return new Box("choice", rowX(), choicesTop() + cursor * choiceH(), rowW(), choiceH());
        }
        return super.focusBox();
    }
}
