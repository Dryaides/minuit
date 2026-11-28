package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Ease;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A node graph in a box: nodes at free positions, links between them, each node in a state the theme inks. Quest
 * chapters, skill trees, research trees, machine diagrams. The mod owns its data and pushes ids, positions and states.
 *
 * <pre>{@code
 * NodeGraphComponent g = add(new NodeGraphComponent(new Box("chapter", 120, 24, 250, 200)));
 * for (Quest q : chapter.quests()) {
 *     g.node(q.id(), q.x(), q.y()).icon(IconArt.item(q.icon())).label(q.title()).state(stateOf(q));
 *     for (String dep : q.dependencies()) g.link(dep, q.id());
 * }
 * }</pre>
 *
 * <p>Graph units: one unit is one GUI pixel at zoom 1; a node's position is its centre and its size is in units, so a
 * chapter keeps its layout at every interface scale. Until {@link #view(View)} or {@link #jumpTo} sets a view, the
 * graph fits its nodes in the box ({@link #fit()}) whenever they change. An icon takes a picture of any resolution:
 * the place rule draws it in the node's room at screen resolution, never enlarged past its own size.
 *
 * <p>Level of detail by a node's side on screen: under {@value #DETAIL_PX} GUI px a node is its shape in its state
 * ink with no icon; under {@value #DOT_PX} GUI px it is a dot.
 */
@Incubating
public class NodeGraphComponent extends BaseComponent {

    /** A node's side on screen, in GUI px, under which it draws without its icon and ring. */
    public static final int DETAIL_PX = 10;
    /** A node's side on screen, in GUI px, under which it draws as a dot. */
    public static final int DOT_PX = 4;
    static final int CELL = 64;
    private static final int ARROW = 3;
    private static final int SMOOTH_SS = 4;
    private static final int SMOOTH_KEPT = 256;
    private static final int VEIL = 0x8C;
    private static final int DRAG_START = 3;
    private static final long DOUBLE_CLICK_MS = 300L;
    private static final float PAN_STEP = 0.25F;
    static final int CURVE_LEGS = 12;
    private static final int DASH_ON = 3;
    private static final int DASH_OFF = 2;
    private static final float FLOW_PX_S = 12F;
    private static final int EASE_MS = 180;

    /** How a link runs between its two nodes. */
    @Incubating
    public enum LinkStyle {
        /**
         * Axis legs: along the major axis to half way, across, then on to the target, as the game's advancement
         * screen draws its lines. One fill per leg.
         */
        ELBOW,
        /** One straight segment from border to border. */
        STRAIGHT,
        /**
         * A cubic from the same border points as {@link #ELBOW}, its two handles on the elbow's corners, sampled into
         * {@value NodeGraphComponent#CURVE_LEGS} straight legs.
         */
        CURVE
    }

    /** Where a link carries its arrow head: at its end on the dependent's border, or half way along it. */
    @Incubating
    public enum Arrow { NONE, END, MIDDLE }

    /** When node labels show. */
    @Incubating
    public enum Labels { NONE, HOVER, BELOW }

    /** The face a node wears inside its state ring. */
    @Incubating
    public enum Look {
        /** A tile with a dark outline and a lit bevel, its face tinted by the state, like the game's advancements. */
        ADVANCEMENT,
        /** The family's slot well. */
        SLOT
    }

    /** The view: zoom (screen GUI px per graph unit) and the graph point at the box's centre. */
    @Incubating
    public record View(float zoom, float x, float y) {
    }

    /** A node's outline. */
    @Incubating
    public static final class Shape {
        public static final Shape SQUARE = new Shape("square");
        public static final Shape CIRCLE = new Shape("circle");
        /** A square with corners cut round, a sixth of its side. */
        public static final Shape ROUNDED = new Shape("rounded");
        /** Flat top and bottom, points left and right, a quarter of the side deep. */
        public static final Shape HEXAGON = new Shape("hexagon");
        public static final Shape DIAMOND = new Shape("diamond");
        private final String name;
        private final int maskW;
        private final int maskH;
        private final boolean[] solid;
        private final Picture face;
        private final Picture edge;

        private Shape(String name) {
            this(name, 0, 0, null, null, null);
        }

        private Shape(String name, int maskW, int maskH, boolean[] solid, Picture face, Picture edge) {
            this.name = name;
            this.maskW = maskW;
            this.maskH = maskH;
            this.solid = solid;
            this.face = face;
            this.edge = edge;
        }

        /**
         * Any outline from an alpha picture, given as its ARGB pixels row by row ({@code width * height}): a texel of
         * alpha 128 or more is inside. The node draws and answers clicks by it, stretched over its side.
         */
        public static Shape mask(String name, int width, int height, int[] argb) {
            if (width <= 0 || height <= 0 || argb == null || argb.length < width * height) {
                throw new IllegalArgumentException("mask needs width * height pixels");
            }
            boolean[] in = new boolean[width * height];
            for (int i = 0; i < in.length; i++) {
                in[i] = (argb[i] >>> 24) >= 0x80;
            }
            return new Shape(name, width, height, in, null, null);
        }

        /**
         * A node drawn from pictures: {@code face} tinted with the state's ink ({@link Picture#tint} FACE to take it
         * whole), {@code edge} drawn over it as it is (null for none). The node answers clicks on its whole box.
         */
        public static Shape picture(String name, Picture face, Picture edge) {
            return new Shape(name, 0, 0, null, face, edge);
        }

        public String name() {
            return name;
        }

        int runs(int side, int row, int[] out) {
            if (side <= 0 || row < 0 || row >= side) {
                return 0;
            }
            float half = side / 2F;
            float dy = Math.abs(row + 0.5F - half);
            int inset;
            if (this == CIRCLE) {
                int span = Math.round((float) Math.sqrt(Math.max(0F, half * half - dy * dy)));
                inset = Math.round(half) - span;
            } else if (this == DIAMOND) {
                inset = Math.round(dy - 0.5F);
            } else if (this == HEXAGON) {
                inset = Math.round(side / 4F * dy / half);
            } else if (this == ROUNDED) {
                int r = Math.max(2, side / 6);
                float from = half - r;
                if (dy <= from) {
                    inset = 0;
                } else {
                    float ry = dy - from;
                    inset = r - Math.round((float) Math.sqrt(Math.max(0F, r * r - ry * ry)));
                }
            } else if (solid != null) {
                int n = 0;
                int my = Math.min(maskH - 1, row * maskH / side);
                int start = -1;
                for (int col = 0; col <= side; col++) {
                    boolean in = col < side && solid[my * maskW + Math.min(maskW - 1, col * maskW / side)];
                    if (in && start < 0) {
                        start = col;
                    } else if (!in && start >= 0) {
                        if (2 * n + 1 < out.length) {
                            out[2 * n] = start;
                            out[2 * n + 1] = col;
                            n++;
                        }
                        start = -1;
                    }
                }
                return n;
            } else {
                inset = 0;
            }
            if (2 * inset >= side) {
                return 0;
            }
            out[0] = inset;
            out[1] = side - inset;
            return 1;
        }

        boolean covers(int side, int col, int row, int[] scratch) {
            if (face != null) {
                return col >= 0 && col < side && row >= 0 && row < side;
            }
            int n = runs(side, row, scratch);
            for (int i = 0; i < n; i++) {
                if (col >= scratch[2 * i] && col < scratch[2 * i + 1]) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * A node state: an open set, the kit's constants plus the mod's own ({@code State.of("failed", Role.BAD)}). The
     * ring and the links into the node take its ink.
     */
    @Incubating
    public static final class State {
        /** Disabled face under a veil with the lock badge; no outline, nothing to do there yet. */
        public static final State LOCKED = new State("locked", Palette.Role.DISABLED).veil(true);
        /** The plain raised face; no outline. */
        public static final State AVAILABLE = new State("available", Palette.Role.RAISED);
        /** The warning ink, outlined: under way. */
        public static final State ACTIVE = new State("active", Palette.Role.WARN).outline(true);
        /** The success ink; no outline. */
        public static final State DONE = new State("done", Palette.Role.GOOD);
        /**
         * The value ink, else the link ink, the first set that stands apart from the success, warning and raised
         * colours, else the game's aqua; outlined and pulsing: a reward waits. The accent is left out: in most families
         * it is the success green.
         */
        public static final State CLAIMABLE = new State("claimable", Palette.Role.VALUE).outline(true).pulse(true);

        private static final int APART = 120;
        private static final int AQUA = 0xFF55FFFF;

        private final String name;
        private final Palette.Role role;
        private int argb;
        private boolean pulse;
        private boolean veil;
        private boolean outline;

        private State(String name, Palette.Role role) {
            this.name = Objects.requireNonNull(name, "name");
            this.role = role;
        }

        public static State of(String name, Palette.Role ink) {
            return new State(name, ink);
        }

        /** A fixed colour over the palette role. */
        public State ink(int argb) {
            this.argb = argb;
            return this;
        }

        /** The ring breathes, unless the player's motion setting is reduced. */
        public State pulse(boolean on) {
            this.pulse = on;
            return this;
        }

        /** A veil over the icon and the palette's disabled face: what cannot be reached yet. */
        public State veil(boolean on) {
            this.veil = on;
            return this;
        }

        /** An outline round the node: the player has something to do there. */
        public State outline(boolean on) {
            this.outline = on;
            return this;
        }

        public String name() {
            return name;
        }

        int ink(Palette p) {
            if (argb != 0) {
                return argb;
            }
            if (role == Palette.Role.MARK) {
                return p.markInk() | 0xFF000000;
            }
            if (role == Palette.Role.VALUE) {
                int[] taken = {p.good(), p.warn(), p.raised()};
                for (int c : new int[] {p.get(Palette.Role.VALUE), p.get(Palette.Role.LINK)}) {
                    if (c != 0 && apart(c, taken)) {
                        return c | 0xFF000000;
                    }
                }
                return AQUA;
            }
            return p.get(role) | 0xFF000000;
        }

        private static boolean apart(int c, int[] taken) {
            for (int t : taken) {
                int dist = Math.abs((c >> 16 & 0xFF) - (t >> 16 & 0xFF)) + Math.abs((c >> 8 & 0xFF) - (t >> 8 & 0xFF))
                        + Math.abs((c & 0xFF) - (t & 0xFF));
                if (dist < APART) {
                    return false;
                }
            }
            return true;
        }
    }

    /** A node: position (its centre), size, shape, icon, label and state. */
    @Incubating
    public static final class Node {
        private final NodeGraphComponent owner;
        private final String id;
        private float x;
        private float y;
        private int size = 24;
        private Shape shape = Shape.SQUARE;
        private IconArt icon;
        private String label;
        private State state = State.AVAILABLE;
        private String badge;
        private float progress = Float.NaN;
        private boolean free;

        private Node(NodeGraphComponent owner, String id, float x, float y) {
            this.owner = owner;
            this.id = id;
            this.x = x;
            this.y = y;
            this.free = Float.isNaN(x) || Float.isNaN(y);
        }

        public String id() {
            return id;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
        }

        public int size() {
            return size;
        }

        public State state() {
            return state;
        }

        /** Moves the node; NaN, NaN hands it to the graph's {@link GraphLayout}. */
        public Node at(float x, float y) {
            this.free = Float.isNaN(x) || Float.isNaN(y);
            this.x = x;
            this.y = y;
            owner.changed();
            return this;
        }

        /** Side in graph units, 24 by default; the icon never sets it. */
        public Node size(int units) {
            this.size = Math.max(1, units);
            owner.changed();
            return this;
        }

        public Node shape(Shape s) {
            this.shape = s == null ? Shape.SQUARE : s;
            return this;
        }

        /** A picture of any resolution, placed in the node's room by the place rule. */
        public Node icon(IconArt art) {
            this.icon = art;
            return this;
        }

        public Node label(String text) {
            this.label = text;
            return this;
        }

        public Node state(State s) {
            this.state = s == null ? State.AVAILABLE : s;
            return this;
        }

        /** A short word on the node's top right corner, as "3" or "!"; null for none. */
        public Node badge(String text) {
            this.badge = text;
            return this;
        }

        /** A bar along the node's foot, 0 to 1 done; NaN (the default) for none. */
        public Node progress(float done) {
            this.progress = Float.isNaN(done) ? Float.NaN : Math.max(0F, Math.min(1F, done));
            return this;
        }
    }

    /** A link from a prerequisite to a dependent. */
    @Incubating
    public static final class Link {
        private final String from;
        private final String to;
        private LinkStyle style;
        private State state;
        private Arrow arrow = Arrow.END;
        private boolean dashed;
        private int width = 1;
        private int[] sig = new int[0];
        private int[] shadowRuns;
        private int[] inkRuns;
        private int drawInk;
        private boolean chosen;

        private Link(String from, String to) {
            this.from = from;
            this.to = to;
        }

        public String from() {
            return from;
        }

        public String to() {
            return to;
        }

        /** Null follows the graph's {@link NodeGraphComponent#linkStyle(LinkStyle)}. */
        public Link style(LinkStyle s) {
            this.style = s;
            return this;
        }

        /** Null takes the {@code to} node's state. */
        public Link state(State s) {
            this.state = s;
            return this;
        }

        public Link arrow(Arrow a) {
            this.arrow = a == null ? Arrow.NONE : a;
            return this;
        }

        /** Dashes of 3 px on, 2 off, carried across the legs. */
        public Link dashed(boolean on) {
            this.dashed = on;
            return this;
        }

        /** Width in GUI px, 1 by default; a dark under-stroke 2 px wider keeps it readable on any backdrop. */
        public Link width(int px) {
            this.width = Math.max(1, px);
            return this;
        }
    }

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final List<Link> links = new ArrayList<>();
    private LinkStyle linkStyle = LinkStyle.ELBOW;
    private Look look = Look.ADVANCEMENT;
    private Labels labels = Labels.HOVER;
    private float zoomMin = 0.25F;
    private float zoomMax = 4F;
    private int margin = 24;
    private Picture backdrop;
    private GraphLayout layout = GraphLayout.layered(GraphLayout.Direction.RIGHT, 16, 32);
    private int grid;
    private MapViewComponent.Corner miniCorner;
    private boolean miniHeld;
    private int mmX;
    private int mmY;
    private int mmW;
    private int mmH;
    private float mmScale;
    private float mmGx;
    private float mmGy;
    private String selected;

    private float bx0;
    private float by0;
    private float bx1;
    private float by1;
    private int pixelScale = 2;

    private Consumer<String> onSelect;
    private Consumer<String> onActivate;
    private BiConsumer<String, String> onLinkClick;
    private Consumer<String> onHover;
    private Function<String, Tip> tip;
    private boolean holding;
    private boolean dragged;
    private double pressX;
    private double pressY;
    private String hoverId;
    private String focusId;
    private String lastClickId;
    private long lastClickAt;

    private boolean autoFit = true;
    private boolean dirty = true;
    private float zoom = 1F;
    private float cx;
    private float cy;

    private final Map<Long, List<Node>> cells = new HashMap<>();
    private int maxSize;
    private final List<Node> shown = new ArrayList<>();
    int drawnNodes;
    int drawnLinks;

    private final float[] px = new float[CURVE_LEGS + 1];
    private final float[] py = new float[CURVE_LEGS + 1];
    private final int[] sx = new int[CURVE_LEGS + 1];
    private final int[] sy = new int[CURVE_LEGS + 1];
    private int[] sigScratch = new int[2 * (CURVE_LEGS + 1) + 4];
    private final Runs runs = new Runs();
    private int[] group = new int[5 * 64];
    private final List<Link> cachedShown = new ArrayList<>();
    private final List<Link> flowShown = new ArrayList<>();
    private final List<Link> segShown = new ArrayList<>();
    private float[] segCoords = new float[0];
    private int[] segInks = new int[0];
    private boolean chosenPath;
    private final java.util.Set<String> chosenFrom = new java.util.HashSet<>();
    private final List<String> chosenQueue = new ArrayList<>();
    private int headX;
    private int headY;
    private float headU;
    private float headV;
    int linkRunsBuilt;

    private boolean flow = true;
    private boolean smooth;
    private final Smooth smoothLayer = new Smooth();
    private final Map<SmoothKey, int[]> smoothParts = new HashMap<>();
    private float[] smoothAcc = new float[0];

    private boolean easing;
    private long easeAt;
    private float z0;
    private float x0;
    private float y0;
    private float z1;
    private float x1;
    private float y1;
    private boolean anchored;
    private float au;
    private float av;
    private float aox;
    private float aoy;

    private String followFrom;
    private boolean followBack;
    private int followIndex;
    private String followTo;

    @Incubating
    public NodeGraphComponent(Box box) {
        super(box);
    }


    /** Adds the node, or moves the one with this id. */
    @Incubating
    public Node node(String id, float x, float y) {
        Objects.requireNonNull(id, "id");
        Node n = nodes.get(id);
        if (n == null) {
            n = new Node(this, id, x, y);
            nodes.put(id, n);
            changed();
        } else {
            n.at(x, y);
        }
        return n;
    }

    /** The node with this id, or null. */
    @Incubating
    public Node node(String id) {
        return nodes.get(id);
    }

    /** Links {@code from} (the prerequisite) to {@code to} (the dependent); the same pair twice gives the same link. */
    @Incubating
    public Link link(String from, String to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        for (Link l : links) {
            if (l.from.equals(from) && l.to.equals(to)) {
                return l;
            }
        }
        Link l = new Link(from, to);
        links.add(l);
        changed();
        return l;
    }

    /** Removes a node with its links. */
    @Incubating
    public NodeGraphComponent remove(String id) {
        if (nodes.remove(id) != null) {
            links.removeIf(l -> l.from.equals(id) || l.to.equals(id));
            if (id.equals(selected)) {
                selected = null;
            }
            changed();
        }
        return this;
    }

    @Incubating
    public NodeGraphComponent unlink(String from, String to) {
        if (links.removeIf(l -> l.from.equals(from) && l.to.equals(to))) {
            changed();
        }
        return this;
    }

    @Incubating
    public NodeGraphComponent clear() {
        nodes.clear();
        links.clear();
        selected = null;
        changed();
        return this;
    }

    @Incubating
    public Collection<Node> nodes() {
        return Collections.unmodifiableCollection(nodes.values());
    }

    @Incubating
    public Collection<Link> links() {
        return Collections.unmodifiableList(links);
    }

    private void changed() {
        dirty = true;
    }


    /** How links without their own style run; {@link LinkStyle#ELBOW} by default. */
    @Incubating
    public NodeGraphComponent linkStyle(LinkStyle style) {
        this.linkStyle = style == null ? LinkStyle.ELBOW : style;
        return this;
    }

    /** The node face; {@link Look#ADVANCEMENT} by default. */
    @Incubating
    public NodeGraphComponent look(Look look) {
        this.look = look == null ? Look.ADVANCEMENT : look;
        return this;
    }

    @Incubating
    public NodeGraphComponent labels(Labels mode) {
        this.labels = mode == null ? Labels.NONE : mode;
        return this;
    }

    /**
     * Dashes running from prerequisite to dependent on the links of the hovered and the selected node; on by
     * default. Under {@link #reducedMotion()} or {@link MotionStyle#NONE} the dashes stand still.
     */
    @Incubating
    public NodeGraphComponent flow(boolean on) {
        this.flow = on;
        return this;
    }

    /**
     * The links leading to the selected node, from every root through each prerequisite, drawn in the accent over
     * the others: the path a skill tree or quest line took to get there. Off by default.
     */
    @Incubating
    public NodeGraphComponent chosenPath(boolean on) {
        this.chosenPath = on;
        return this;
    }

    @Incubating
    public NodeGraphComponent smooth(boolean on) {
        this.smooth = on;
        smoothParts.clear();
        return this;
    }

    /**
     * A picture under the nodes, moving and zooming with them: it covers every view from the fit zoom in (the
     * nodes' bounds grown by half the box at that zoom), drawn by its {@link Picture.Fit}, COVER for a sky. Null
     * (the default) shows the theme's well; a skin part {@code graph.backdrop} also sets it.
     */
    public NodeGraphComponent backdrop(Picture picture) {
        this.backdrop = picture;
        return this;
    }

    /**
     * How nodes given NaN, NaN as their position are placed; {@code GraphLayout.layered(RIGHT, 16, 32)} by default.
     * Nodes given a position keep it, and placed nodes keep clear of them.
     */
    public NodeGraphComponent layout(GraphLayout layout) {
        if (layout != null) {
            this.layout = layout;
            changed();
        }
        return this;
    }

    /**
     * A small map of the whole graph in a corner of the box: each node a dot in its state's ink, the view as a
     * rectangle; a click or a drag there moves the view. Null (the default) for none.
     */
    public NodeGraphComponent miniMap(MapViewComponent.Corner corner) {
        this.miniCorner = corner;
        return this;
    }

    private boolean miniLayout() {
        if (miniCorner == null || nodes.isEmpty() || w < 40 || h < 40) {
            return false;
        }
        float m = margin + maxSize / 2F;
        float gw = bx1 - bx0 + 2 * m;
        float gh = by1 - by0 + 2 * m;
        mmW = Math.max(16, w / 4);
        mmH = Math.max(12, Math.min(Math.round(h * 0.4F), Math.round(mmW * gh / gw)));
        mmScale = Math.min((mmW - 4) / gw, (mmH - 4) / gh);
        mmGx = (bx0 + bx1) / 2F - (mmW / 2F) / mmScale;
        mmGy = (by0 + by1) / 2F - (mmH / 2F) / mmScale;
        boolean right = miniCorner == MapViewComponent.Corner.TOP_RIGHT
                || miniCorner == MapViewComponent.Corner.BOTTOM_RIGHT;
        boolean bottom = miniCorner == MapViewComponent.Corner.BOTTOM_LEFT
                || miniCorner == MapViewComponent.Corner.BOTTOM_RIGHT;
        mmX = right ? x + w - 4 - mmW : x + 4;
        mmY = bottom ? y + h - 4 - mmH : y + 4;
        return true;
    }

    private boolean overMini(double mx, double my) {
        return miniLayout() && mx >= mmX && mx < mmX + mmW && my >= mmY && my < mmY + mmH;
    }

    private void miniPan(double mx, double my) {
        float gx = mmGx + (float) ((mx - mmX) / mmScale);
        float gy = mmGy + (float) ((my - mmY) / mmScale);
        jumpTo(zoom, gx, gy);
    }

    private void drawMini(Draw d, Theme t, Palette p) {
        if (!miniLayout()) {
            return;
        }
        d.push(0F, 0F, 1F);
        d.nextLayer();
        t.frame().well(d, p, mmX, mmY, mmW, mmH, false);
        d.scissor(mmX + 1, mmY + 1, mmX + mmW - 1, mmY + mmH - 1);
        for (Node n : nodes.values()) {
            int dx = mmX + Math.round((n.x - mmGx) * mmScale) - 1;
            int dy = mmY + Math.round((n.y - mmGy) * mmScale) - 1;
            d.fill(dx, dy, dx + 2, dy + 2, n.state.ink(p));
        }
        int vx0 = mmX + Math.round((toGraphX(x) - mmGx) * mmScale);
        int vy0 = mmY + Math.round((toGraphY(y) - mmGy) * mmScale);
        int vx1 = mmX + Math.round((toGraphX(x + w) - mmGx) * mmScale);
        int vy1 = mmY + Math.round((toGraphY(y + h) - mmGy) * mmScale);
        Shapes.band(d, vx0, vy0, Math.max(2, vx1 - vx0), Math.max(2, vy1 - vy0), 0, 1, p.text() | 0xFF000000);
        d.endScissor();
        d.pop();
    }

    /** A dot every {@code units} graph units under the nodes, in the line ink; 0 (the default) for none. */
    public NodeGraphComponent grid(int units) {
        this.grid = Math.max(0, units);
        return this;
    }

    /** Zoom range, 0.25 to 4 by default. */
    @Incubating
    public NodeGraphComponent zoomLimits(float min, float max) {
        this.zoomMin = Math.max(0.01F, Math.min(min, max));
        this.zoomMax = Math.max(min, max);
        this.zoom = clampZoom(zoom);
        return this;
    }

    /** Room kept round the nodes' bounds by {@link #fit()}, in graph units; 24 by default. */
    @Incubating
    public NodeGraphComponent margin(int units) {
        this.margin = Math.max(0, units);
        return this;
    }

    /** Marks a node as selected (null for none). */
    @Incubating
    public NodeGraphComponent select(String id) {
        this.selected = id;
        return this;
    }

    @Incubating
    public String selected() {
        return selected;
    }


    /**
     * Fits every node in the box: the nodes' bounds plus {@link #margin(int)} on each side fill the box on the
     * tighter axis, centred, within the zoom limits; never so far out that the smallest node draws under 16 pixels,
     * the view then scrolls.
     */
    @Incubating
    public NodeGraphComponent fit() {
        if (nodes.isEmpty()) {
            zoom = clampZoom(1F);
            cx = 0;
            cy = 0;
            return this;
        }
        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;
        int smallest = Integer.MAX_VALUE;
        for (Node n : nodes.values()) {
            float half = n.size / 2F;
            smallest = Math.min(smallest, n.size);
            x0 = Math.min(x0, n.x - half);
            y0 = Math.min(y0, n.y - half);
            x1 = Math.max(x1, n.x + half);
            y1 = Math.max(y1, n.y + half);
        }
        float bw = x1 - x0 + 2F * margin;
        float bh = y1 - y0 + 2F * margin;
        easing = false;
        float fitted = Math.min(w / Math.max(1F, bw), h / Math.max(1F, bh));
        zoom = clampZoom(Math.max(fitted, 16F / Math.max(1, smallest)));
        cx = (x0 + x1) / 2F;
        cy = (y0 + y1) / 2F;
        return this;
    }

    /** Sets the view at once: zoom and the graph point at the box's centre. Stops the automatic fit. */
    @Incubating
    public NodeGraphComponent jumpTo(float zoom, float x, float y) {
        this.autoFit = false;
        settleView();
        this.easing = false;
        this.zoom = clampZoom(zoom);
        this.cx = keep(x, bx0, bx1);
        this.cy = keep(y, by0, by1);
        return this;
    }

    /** Centres a node at its current zoom, or zoom 1 when the view is wider than that; eases there. */
    @Incubating
    public NodeGraphComponent zoomTo(String id) {
        Node n = nodes.get(id);
        if (n != null) {
            glideTo(Math.max(zoom(), clampZoom(1F)), n.x, n.y);
        }
        return this;
    }

    private void glideTo(float z, float gx, float gy) {
        settleView();
        float fz = zoom;
        float fx = cx;
        float fy = cy;
        jumpTo(z, gx, gy);
        easeFrom(fz, fx, fy);
    }

    private void home() {
        settleView();
        float fz = zoom;
        float fx = cx;
        float fy = cy;
        autoFit = true;
        dirty = true;
        settleView();
        easeFrom(fz, fx, fy);
    }

    private boolean still() {
        return reducedMotion() || motion() == MotionStyle.NONE;
    }

    private void easeFrom(float fz, float fx, float fy) {
        anchored = false;
        if (still() || fz == zoom && fx == cx && fy == cy) {
            easing = false;
            return;
        }
        z0 = fz;
        x0 = fx;
        y0 = fy;
        z1 = zoom;
        x1 = cx;
        y1 = cy;
        zoom = fz;
        cx = fx;
        cy = fy;
        easing = true;
        easeAt = clock().getAsLong();
    }

    private void easeStep() {
        if (!easing) {
            return;
        }
        float t = (clock().getAsLong() - easeAt) / (float) EASE_MS;
        if (t >= 1F) {
            zoom = z1;
            cx = x1;
            cy = y1;
            easing = false;
            return;
        }
        float e = (float) Ease.outCubic(t);
        zoom = (float) (z0 * Math.pow(z1 / z0, e));
        if (anchored) {
            cx = au - aox / zoom;
            cy = av - aoy / zoom;
        } else {
            cx = x0 + (x1 - x0) * e;
            cy = y0 + (y1 - y0) * e;
        }
    }

    private float keep(float c, float lo, float hi) {
        if (nodes.isEmpty()) {
            return c;
        }
        return Math.max(lo - margin, Math.min(hi + margin, c));
    }

    static float[] steps(float min, float max, int gs) {
        List<Float> out = new ArrayList<>();
        float base = 1F / Math.max(1, gs);
        for (float z = base / 2F; z >= min - 1e-6F; z /= 2F) {
            out.add(0, z);
        }
        for (int k = 1; k / (float) gs <= max + 1e-6F; k++) {
            float z = k / (float) gs;
            if (z >= min - 1e-6F) {
                out.add(z);
            }
        }
        float[] a = new float[out.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = out.get(i);
        }
        return a;
    }

    private float step(float z, int dir) {
        float[] s = steps(zoomMin, zoomMax, pixelScale);
        if (dir > 0) {
            for (float v : s) {
                if (v > z + 1e-4F) {
                    return v;
                }
            }
        } else {
            for (int i = s.length - 1; i >= 0; i--) {
                if (s[i] < z - 1e-4F) {
                    return s[i];
                }
            }
        }
        return z;
    }

    void zoomAt(double sx, double sy, float target) {
        float z = clampZoom(target);
        float ox = (float) (sx - (x + w / 2D));
        float oy = (float) (sy - (y + h / 2D));
        float u = toGraphX(sx);
        float v = toGraphY(sy);
        float fz = zoom;
        float fx = cx;
        float fy = cy;
        autoFit = false;
        easing = false;
        zoom = z;
        cx = keep(u - ox / z, bx0, bx1);
        cy = keep(v - oy / z, by0, by1);
        boolean free = cx == u - ox / z && cy == v - oy / z;
        easeFrom(fz, fx, fy);
        if (easing && free) {
            anchored = true;
            au = u;
            av = v;
            aox = ox;
            aoy = oy;
        }
    }

    /** The view, or the one it is easing to. */
    @Incubating
    public View view() {
        settleView();
        return easing ? new View(z1, x1, y1) : new View(zoom, cx, cy);
    }

    /** Restores a view at once; null goes back to fitting the nodes. */
    @Incubating
    public NodeGraphComponent view(View v) {
        if (v == null) {
            autoFit = true;
            dirty = true;
        } else {
            jumpTo(v.zoom(), v.x(), v.y());
        }
        return this;
    }

    /** The zoom, or the one the view is easing to. */
    @Incubating
    public float zoom() {
        settleView();
        return easing ? z1 : zoom;
    }

    @Incubating
    public float toScreenX(float gx) {
        settleView();
        return x + w / 2F + (gx - cx) * zoom;
    }

    @Incubating
    public float toScreenY(float gy) {
        settleView();
        return y + h / 2F + (gy - cy) * zoom;
    }

    @Incubating
    public float toGraphX(double screenX) {
        settleView();
        return cx + (float) ((screenX - (x + w / 2D)) / zoom);
    }

    @Incubating
    public float toGraphY(double screenY) {
        settleView();
        return cy + (float) ((screenY - (y + h / 2D)) / zoom);
    }

    private float clampZoom(float z) {
        return Math.max(zoomMin, Math.min(zoomMax, z));
    }

    private void settleView() {
        if (dirty) {
            rebuildCells();
            if (autoFit) {
                fit();
            }
            dirty = false;
        }
        easeStep();
    }

    private void rebuildCells() {
        placeFree();
        cells.clear();
        maxSize = 0;
        bx0 = Float.MAX_VALUE;
        by0 = Float.MAX_VALUE;
        bx1 = -Float.MAX_VALUE;
        by1 = -Float.MAX_VALUE;
        for (Node n : nodes.values()) {
            cells.computeIfAbsent(cellKey(cell(n.x), cell(n.y)), k -> new ArrayList<>()).add(n);
            maxSize = Math.max(maxSize, n.size);
            bx0 = Math.min(bx0, n.x);
            by0 = Math.min(by0, n.y);
            bx1 = Math.max(bx1, n.x);
            by1 = Math.max(by1, n.y);
        }
    }

    private void placeFree() {
        boolean any = false;
        for (Node n : nodes.values()) {
            any |= n.free;
        }
        if (!any) {
            return;
        }
        List<GraphLayout.Item> items = new ArrayList<>();
        for (Node n : nodes.values()) {
            items.add(new GraphLayout.Item(n.id, n.free ? Float.NaN : n.x, n.free ? Float.NaN : n.y, n.size));
        }
        List<String[]> pairs = new ArrayList<>();
        for (Link l : links) {
            pairs.add(new String[] {l.from, l.to});
        }
        layout.place(items, pairs, null);
        for (GraphLayout.Item it : items) {
            Node n = nodes.get(it.id);
            if (n.free) {
                n.x = it.x;
                n.y = it.y;
            }
        }
    }

    private static int cell(float v) {
        return (int) Math.floor(v / CELL);
    }

    private static long cellKey(int cx, int cy) {
        return ((long) cx << 32) ^ (cy & 0xFFFFFFFFL);
    }


    static int path(Node a, Node b, LinkStyle style, float[] xs, float[] ys) {
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        if (style == LinkStyle.STRAIGHT || dx == 0F || dy == 0F) {
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len == 0F) {
                return 0;
            }
            float ux = dx / len;
            float uy = dy / len;
            float ra = reach(a, ux, uy);
            float rb = reach(b, ux, uy);
            xs[0] = a.x + ux * ra;
            ys[0] = a.y + uy * ra;
            xs[1] = b.x - ux * rb;
            ys[1] = b.y - uy * rb;
            return 2;
        }
        float ha = a.size / 2F;
        float hb = b.size / 2F;
        if (Math.abs(dx) >= Math.abs(dy)) {
            float sign = Math.signum(dx);
            float mid = (a.x + b.x) / 2F;
            xs[0] = a.x + sign * ha;
            ys[0] = a.y;
            xs[1] = mid;
            ys[1] = a.y;
            xs[2] = mid;
            ys[2] = b.y;
            xs[3] = b.x - sign * hb;
            ys[3] = b.y;
        } else {
            float sign = Math.signum(dy);
            float mid = (a.y + b.y) / 2F;
            xs[0] = a.x;
            ys[0] = a.y + sign * ha;
            xs[1] = a.x;
            ys[1] = mid;
            xs[2] = b.x;
            ys[2] = mid;
            xs[3] = b.x;
            ys[3] = b.y - sign * hb;
        }
        if (style != LinkStyle.CURVE) {
            return 4;
        }
        float ax = xs[0];
        float ay = ys[0];
        float hx1 = xs[1];
        float hy1 = ys[1];
        float hx2 = xs[2];
        float hy2 = ys[2];
        float bx = xs[3];
        float by = ys[3];
        for (int i = 0; i <= CURVE_LEGS; i++) {
            float t = i / (float) CURVE_LEGS;
            float r = 1F - t;
            float k0 = r * r * r;
            float k1 = 3F * r * r * t;
            float k2 = 3F * r * t * t;
            float k3 = t * t * t;
            xs[i] = k0 * ax + k1 * hx1 + k2 * hx2 + k3 * bx;
            ys[i] = k0 * ay + k1 * hy1 + k2 * hy2 + k3 * by;
        }
        return CURVE_LEGS + 1;
    }

    private static float reach(Node n, float ux, float uy) {
        float half = n.size / 2F;
        float ax = Math.abs(ux);
        float ay = Math.abs(uy);
        if (n.shape == Shape.CIRCLE) {
            return half;
        }
        if (n.shape == Shape.DIAMOND) {
            return half / Math.max(1e-4F, ax + ay);
        }
        if (n.shape == Shape.HEXAGON) {
            return Math.min(half / Math.max(1e-4F, ay), half / Math.max(1e-4F, ax + ay / 2F));
        }
        return half / Math.max(ax, ay);
    }


    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        settleView();
        Palette p = t.palette();
        t.frame().well(d, p, x, y, w, h, false);
        d.scissor(x + 1, y + 1, x + w - 1, y + h - 1);
        pixelScale = Math.max(1, d.pixelScale());
        drawGround(d, t, p);
        collectShown();
        String nowOver = hovered && !dragged ? nodeAt(mx, my) : null;
        if (!Objects.equals(nowOver, hoverId)) {
            hoverId = nowOver;
            if (onHover != null) {
                onHover.accept(nowOver);
            }
        }
        boolean moving = drawLinks(d, p) | easing;
        Node hover = labels == Labels.HOVER && hoverId != null ? nodes.get(hoverId) : null;
        long now = clock().getAsLong();
        boolean anyPulse = false;
        for (Node n : shown) {
            anyPulse |= drawNode(d, t, p, n, now);
        }
        Node focus = keyboardOn() && focusId != null ? nodes.get(focusId) : null;
        if (focus != null && hover == null && labels == Labels.HOVER) {
            hover = focus;
        }
        if (labels == Labels.BELOW && zoom >= 1F) {
            for (Node n : shown) {
                drawLabel(d, p, n);
            }
        } else if (hover != null) {
            drawLabel(d, p, hover);
        }
        drawMini(d, t, p);
        d.endScissor();
        if (anyPulse || moving) {
            Redraw.ask();
        }
    }

    private void drawGround(Draw d, Theme t, Palette p) {
        Picture back = backdrop != null ? backdrop : skinPart(t, "graph.backdrop");
        if (back != null && !nodes.isEmpty()) {
            float m = margin + maxSize / 2F;
            float fz = clampZoom(Math.min(w / Math.max(1F, bx1 - bx0 + 2 * m), h / Math.max(1F, by1 - by0 + 2 * m)));
            float rx = Math.max(m, w / 2F / fz);
            float ry = Math.max(m, h / 2F / fz);
            int l = Math.round(toScreenX(bx0 - rx));
            int tp = Math.round(toScreenY(by0 - ry));
            int r = Math.round(toScreenX(bx1 + rx));
            int b = Math.round(toScreenY(by1 + ry));
            PictureLook.paintBare(d, back, l, tp, r - l, b - tp, 0xFFFFFFFF, 1F);
        }
        if (grid <= 0 || grid * zoom < 4F) {
            return;
        }
        int ink = Shapes.alpha(p.line() | 0xFF000000, 0x90);
        int i0 = (int) Math.ceil(toGraphX(x) / grid);
        int i1 = (int) Math.floor(toGraphX(x + w) / grid);
        int j0 = (int) Math.ceil(toGraphY(y) / grid);
        int j1 = (int) Math.floor(toGraphY(y + h) / grid);
        int dot = 1;
        for (int j = j0; j <= j1; j++) {
            int sy = Math.round(toScreenY(j * grid));
            for (int i = i0; i <= i1; i++) {
                int sxp = Math.round(toScreenX(i * grid));
                d.fill(sxp, sy, sxp + dot, sy + dot, ink);
            }
        }
    }

    private void collectShown() {
        shown.clear();
        float pad = maxSize / 2F;
        float gx0 = toGraphX(x) - pad;
        float gx1 = toGraphX(x + w) + pad;
        float gy0 = toGraphY(y) - pad;
        float gy1 = toGraphY(y + h) + pad;
        int c0 = cell(gx0);
        int c1 = cell(gx1);
        int r0 = cell(gy0);
        int r1 = cell(gy1);
        if ((long) (c1 - c0 + 1) * (r1 - r0 + 1) > cells.size()) {
            for (List<Node> list : cells.values()) {
                addVisible(list);
            }
        } else {
            for (int r = r0; r <= r1; r++) {
                for (int c = c0; c <= c1; c++) {
                    List<Node> list = cells.get(cellKey(c, r));
                    if (list != null) {
                        addVisible(list);
                    }
                }
            }
        }
        drawnNodes = shown.size();
    }

    private void addVisible(List<Node> list) {
        for (Node n : list) {
            int side = side(n);
            int left = left(n, side);
            int top = top(n, side);
            if (left < x + w && left + side > x && top < y + h && top + side > y) {
                shown.add(n);
            }
        }
    }

    private int side(Node n) {
        return Math.max(1, Math.round(n.size * zoom));
    }

    private static int ring(int side) {
        return side >= 32 ? 3 : 2;
    }

    private int outset(Node n) {
        int side = side(n);
        if (side < DETAIL_PX) {
            return 0;
        }
        if (n.id.equals(selected)) {
            return ring(side) + 3;
        }
        return n.state.outline ? ring(side) : 0;
    }

    private int left(Node n, int side) {
        return Math.round(toScreenX(n.x) - side / 2F);
    }

    private int top(Node n, int side) {
        return Math.round(toScreenY(n.y) - side / 2F);
    }

    private boolean drawLinks(Draw d, Palette p) {
        int count = 0;
        int shadow = p.shadow() | 0xFF000000;
        float ox = x + w / 2F - cx * zoom;
        float oy = y + h / 2F - cy * zoom;
        int oi = (int) Math.floor(ox);
        int oj = (int) Math.floor(oy);
        boolean still = still();
        int period = DASH_ON + DASH_OFF;
        float flowPhase = still ? 0F : period - (clock().getAsLong() * FLOW_PX_S / 1000F) % period;
        boolean moving = false;
        cachedShown.clear();
        flowShown.clear();
        segShown.clear();
        markChosen();
        for (Link l : links) {
            Node a = nodes.get(l.from);
            Node b = nodes.get(l.to);
            if (a == null || b == null) {
                continue;
            }
            float lx0 = toScreenX(Math.min(a.x, b.x));
            float lx1 = toScreenX(Math.max(a.x, b.x));
            float ly0 = toScreenY(Math.min(a.y, b.y));
            float ly1 = toScreenY(Math.max(a.y, b.y));
            if (lx1 + l.width < x || lx0 - l.width > x + w || ly1 + l.width < y || ly0 - l.width > y + h) {
                continue;
            }
            int n = screenPath(l, a, b, ox, oy, oi, oj);
            if (n < 2) {
                continue;
            }
            State s = l.state != null ? l.state : b.state;
            l.drawInk = l.chosen ? p.accent() | 0xFF000000 : s.veil ? p.track() | 0xFF000000 : s.ink(p);
            count++;
            if (flow && (touches(l, hoverId) || touches(l, selected))) {
                flowShown.add(l);
                continue;
            }
            boolean lod = side(b) < DETAIL_PX;
            LinkStyle style = l.style != null ? l.style : linkStyle;
            if (style != LinkStyle.ELBOW && !l.dashed && !lod && d.drawsSegments()) {
                segShown.add(l);
                continue;
            }
            cacheRuns(l, n, lod ? 1 : l.width, lod);
            cachedShown.add(l);
        }
        int k = 0;
        for (Link l : cachedShown) {
            k = append(l.shadowRuns, oi, oj, shadow, k);
        }
        if (k > 0) {
            d.fills(group, k);
        }
        k = 0;
        for (int chosen = 0; chosen < 2; chosen++) {
            for (Link l : cachedShown) {
                if (l.chosen == (chosen == 1)) {
                    k = append(l.inkRuns, oi, oj, l.drawInk, k);
                }
            }
        }
        if (k > 0) {
            d.fills(group, k);
        }
        for (int pass = 0; pass < 3 && !segShown.isEmpty(); pass++) {
            int m = 0;
            for (Link l : segShown) {
                if (pass > 0 && l.chosen != (pass == 2)) {
                    continue;
                }
                int n = screenPath(l, nodes.get(l.from), nodes.get(l.to), ox, oy, oi, oj);
                int ink = pass == 0 ? shadow : l.drawInk;
                float width = pass == 0 ? l.width + 2 : l.width;
                for (int i = 0; i + 1 < n; i++) {
                    if (segInks.length <= m) {
                        segInks = Arrays.copyOf(segInks, Math.max(64, m * 2));
                        segCoords = Arrays.copyOf(segCoords, segInks.length * 5);
                    }
                    int at = m * 5;
                    segCoords[at] = ox + px[i] * zoom;
                    segCoords[at + 1] = oy + py[i] * zoom;
                    segCoords[at + 2] = ox + px[i + 1] * zoom;
                    segCoords[at + 3] = oy + py[i + 1] * zoom;
                    segCoords[at + 4] = width;
                    segInks[m++] = ink;
                }
            }
            if (m > 0) {
                d.segments(segCoords, segInks, m);
            }
            if (pass == 0) {
                continue;
            }
            for (Link l : segShown) {
                if (l.chosen == (pass == 2) && l.arrow != Arrow.NONE) {
                    screenPath(l, nodes.get(l.from), nodes.get(l.to), ox, oy, oi, oj);
                    head(d, headX + oi, headY + oj, headU, headV, l.drawInk);
                }
            }
        }
        for (Link l : flowShown) {
            Node b = nodes.get(l.to);
            int n = screenPath(l, nodes.get(l.from), b, ox, oy, oi, oj);
            boolean lod = side(b) < DETAIL_PX;
            int width = lod ? 1 : l.width;
            for (int i = 0; i < n; i++) {
                sx[i] += oi;
                sy[i] += oj;
            }
            if (!lod) {
                d.polyline(sx, sy, n, false, width + 2, shadow);
            }
            ink(d, l, n, width, lod, true, flowPhase, l.drawInk, oi, oj);
            moving |= !still;
        }
        drawnLinks = count;
        return moving;
    }

    private void markChosen() {
        chosenFrom.clear();
        if (chosenPath && selected != null && nodes.containsKey(selected)) {
            chosenQueue.clear();
            chosenQueue.add(selected);
            chosenFrom.add(selected);
            for (int i = 0; i < chosenQueue.size(); i++) {
                String to = chosenQueue.get(i);
                for (Link l : links) {
                    if (l.to.equals(to) && chosenFrom.add(l.from)) {
                        chosenQueue.add(l.from);
                    }
                }
            }
        }
        for (Link l : links) {
            l.chosen = chosenFrom.contains(l.to) && chosenFrom.contains(l.from);
        }
    }

    private static boolean touches(Link l, String id) {
        return id != null && (id.equals(l.from) || id.equals(l.to));
    }

    private int screenPath(Link l, Node a, Node b, float ox, float oy, int oi, int oj) {
        int n = path(a, b, l.style != null ? l.style : linkStyle, px, py);
        for (int i = 0; i < n; i++) {
            sx[i] = Math.round(ox + px[i] * zoom) - oi;
            sy[i] = Math.round(oy + py[i] * zoom) - oj;
        }
        if (n < 2) {
            return n;
        }
        int leg = n - 2;
        float f = 1F;
        if (l.arrow == Arrow.MIDDLE) {
            float total = 0F;
            for (int i = 0; i + 1 < n; i++) {
                total += (float) Math.hypot(px[i + 1] - px[i], py[i + 1] - py[i]);
            }
            float left = total / 2F;
            for (int i = 0; i + 1 < n; i++) {
                float len = (float) Math.hypot(px[i + 1] - px[i], py[i + 1] - py[i]);
                if (left <= len || i + 2 == n) {
                    leg = i;
                    f = len == 0F ? 0F : Math.min(1F, left / len);
                    break;
                }
                left -= len;
            }
        }
        float gx = px[leg] + (px[leg + 1] - px[leg]) * f;
        float gy = py[leg] + (py[leg + 1] - py[leg]) * f;
        headU = px[leg + 1] - px[leg];
        headV = py[leg + 1] - py[leg];
        float back = 0F;
        if (l.arrow == Arrow.END) {
            float hl = (float) Math.hypot(headU, headV);
            back = hl == 0F ? 0F : outset(b) / hl;
        }
        headX = Math.round(ox + gx * zoom - headU * back) - oi;
        headY = Math.round(oy + gy * zoom - headV * back) - oj;
        return n;
    }

    private void cacheRuns(Link l, int n, int width, boolean lod) {
        int len = 2 * n + 7;
        if (sigScratch.length < len) {
            sigScratch = new int[len];
        }
        float hl = (float) Math.hypot(headU, headV);
        sigScratch[0] = n;
        sigScratch[1] = width;
        sigScratch[2] = (lod ? 1 : 0) | (l.dashed ? 2 : 0) | l.arrow.ordinal() << 2;
        sigScratch[3] = headX;
        sigScratch[4] = headY;
        sigScratch[5] = hl == 0F ? 0 : Math.round(headU / hl * 4096F);
        sigScratch[6] = hl == 0F ? 0 : Math.round(headV / hl * 4096F);
        for (int i = 0; i < n; i++) {
            sigScratch[7 + 2 * i] = sx[i];
            sigScratch[8 + 2 * i] = sy[i];
        }
        if (l.sig.length == len && Arrays.equals(l.sig, 0, len, sigScratch, 0, len)) {
            return;
        }
        l.sig = Arrays.copyOf(sigScratch, len);
        runs.reset();
        if (!lod) {
            runs.polyline(sx, sy, n, false, width + 2, 0xFF000000);
        }
        l.shadowRuns = runs.take();
        runs.reset();
        ink(runs, l, n, width, lod, l.dashed, 0F, 0xFF000000, 0, 0);
        l.inkRuns = runs.take();
        linkRunsBuilt++;
    }

    private void ink(Draw d, Link l, int n, int width, boolean lod, boolean dashed, float phase, int ink, int dx,
                     int dy) {
        if (dashed) {
            float at = phase;
            for (int i = 0; i + 1 < n; i++) {
                d.dashedLine(sx[i], sy[i], sx[i + 1], sy[i + 1], width, DASH_ON, DASH_OFF, at, ink);
                at += (float) Math.hypot(sx[i + 1] - sx[i], sy[i + 1] - sy[i]);
            }
        } else {
            d.polyline(sx, sy, n, false, width, ink);
        }
        if (l.arrow != Arrow.NONE && !lod) {
            head(d, headX + dx, headY + dy, headU, headV, ink);
        }
    }

    private int append(int[] r, int dx, int dy, int argb, int k) {
        int n = r[0];
        int need = (k + n) * 5;
        if (group.length < need) {
            group = Arrays.copyOf(group, Math.max(need, group.length * 2));
        }
        for (int i = 0, at = 1; i < n; i++, at += 4) {
            int to = (k + i) * 5;
            group[to] = r[at] + dx;
            group[to + 1] = r[at + 1] + dy;
            group[to + 2] = r[at + 2] + dx;
            group[to + 3] = r[at + 3] + dy;
            group[to + 4] = argb;
        }
        return k + n;
    }

    static void head(Draw d, int tipX, int tipY, float ux, float uy, int ink) {
        float len = (float) Math.hypot(ux, uy);
        if (len == 0F) {
            return;
        }
        ux /= len;
        uy /= len;
        if (Math.abs(ux) < 1e-3F) {
            Shapes.arrow(d, tipX, tipY, ARROW, uy > 0 ? Shapes.Point.DOWN : Shapes.Point.UP, ink);
            return;
        }
        if (Math.abs(uy) < 1e-3F) {
            Shapes.arrow(d, tipX, tipY, ARROW, ux > 0 ? Shapes.Point.RIGHT : Shapes.Point.LEFT, ink);
            return;
        }
        float depth = ARROW - 0.5F;
        float half = ARROW - 0.5F;
        float ax = tipX + 0.5F;
        float ay = tipY + 0.5F;
        float bx = ax - ux * depth - uy * half;
        float by = ay - uy * depth + ux * half;
        float cx = ax - ux * depth + uy * half;
        float cy = ay - uy * depth - ux * half;
        int j0 = (int) Math.floor(Math.min(ay, Math.min(by, cy)));
        int j1 = (int) Math.floor(Math.max(ay, Math.max(by, cy)));
        float[] span = new float[2];
        for (int j = j0; j <= j1; j++) {
            float yc = j + 0.5F;
            span[0] = Float.MAX_VALUE;
            span[1] = -Float.MAX_VALUE;
            cross(ax, ay, bx, by, yc, span);
            cross(bx, by, cx, cy, yc, span);
            cross(cx, cy, ax, ay, yc, span);
            if (span[0] > span[1]) {
                continue;
            }
            int i0 = (int) Math.ceil(span[0] - 0.5F - HEAD_EPS);
            int i1 = (int) Math.floor(span[1] - 0.5F + HEAD_EPS);
            if (i1 >= i0) {
                d.fill(i0, j, i1 + 1, j + 1, ink);
            }
        }
    }

    private static final float HEAD_EPS = 0.05F;

    private static void cross(float x0, float y0, float x1, float y1, float yc, float[] span) {
        float lo = Math.min(y0, y1);
        float hi = Math.max(y0, y1);
        if (yc < lo - HEAD_EPS || yc > hi + HEAD_EPS) {
            return;
        }
        if (hi - lo < 1e-6F) {
            span[0] = Math.min(span[0], Math.min(x0, x1));
            span[1] = Math.max(span[1], Math.max(x0, x1));
            return;
        }
        float t = Math.max(0F, Math.min(1F, (yc - y0) / (y1 - y0)));
        float xc = x0 + (x1 - x0) * t;
        span[0] = Math.min(span[0], xc);
        span[1] = Math.max(span[1], xc);
    }

    private static final class Runs extends Draw {
        private int[] r = new int[1 + 4 * 32];

        void reset() {
            r[0] = 0;
        }

        int[] take() {
            return Arrays.copyOf(r, 1 + 4 * r[0]);
        }

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            int at = 1 + 4 * r[0];
            if (at + 4 > r.length) {
                r = Arrays.copyOf(r, r.length * 2);
            }
            r[at] = x0;
            r[at + 1] = y0;
            r[at + 2] = x1;
            r[at + 3] = y1;
            r[0]++;
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 0;
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text;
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

    private boolean drawNode(Draw d, Theme t, Palette p, Node n, long now) {
        int side = side(n);
        int left = left(n, side);
        int top = top(n, side);
        State s = n.state;
        int ink = s.ink(p);
        Shape shape = n.shape;
        if (side < DOT_PX) {
            int dot = Math.max(2, side);
            int dx = Math.round(toScreenX(n.x) - dot / 2F);
            int dy = Math.round(toScreenY(n.y) - dot / 2F);
            d.fill(dx, dy, dx + dot, dy + dot, ink);
            return false;
        }
        if (side < DETAIL_PX) {
            fillShape(d, left, top, side, shape, ink);
            return false;
        }
        int ring = ring(side);
        boolean pulsing = s.outline && s.pulse && !reducedMotion();
        if (n.id.equals(selected)) {
            int out = ring + 2;
            outline(d, left - out, top - out, side + 2 * out, shape, 1, p.text() | 0xFF000000);
        }
        if (s.outline) {
            int ringInk = Shapes.mix(ink, 0xFFFFFFFF, 0.35F);
            if (pulsing) {
                double phase = (now % 1600L) / 1600D * Math.PI * 2D;
                int a = (int) Math.round(255 * (0.55D + 0.45D * (0.5D + 0.5D * Math.cos(phase))));
                ringInk = Shapes.alpha(ringInk, a);
            }
            outline(d, left - ring, top - ring, side + 2 * ring, shape, ring, ringInk);
        }
        face(d, t, p, left, top, side, shape, s);
        int pad = Math.max(2, shape == Shape.DIAMOND ? side / 5 : side / 8);
        if (n.icon != null) {
            icon(d, p, n.icon, left + pad, top + pad, side - 2 * pad);
        }
        if (s.veil) {
            int veil = (VEIL << 24) | (p.surface() & 0xFFFFFF);
            fillShape(d, left + 1, top + 1, side - 2, shape, veil);
            if (side >= 16) {
                IconArt lock = t.icon(Icon.LOCK);
                if (lock != null) {
                    int room = Math.min(9, side / 2);
                    ItemArt.fit(d, p, lock, left + side - room, top + side - room, room, p.text() | 0xFF000000,
                            true);
                }
            }
        }
        if (!Float.isNaN(n.progress) && side >= 16) {
            int by1 = top + side - Math.max(1, pad / 2);
            int bx0 = left + pad;
            int bx1 = left + side - pad;
            if (shape != Shape.SQUARE && shape.face == null && shape.runs(side, by1 - 3 - top, rowRuns) > 0) {
                bx0 = Math.max(bx0, left + rowRuns[0] + 2);
                bx1 = Math.min(bx1, left + rowRuns[1] - 2);
            }
            if (bx1 - bx0 > 2) {
                d.fill(bx0, by1 - 3, bx1, by1, p.shadow() | 0xFF000000);
            }
            int done = Math.round((bx1 - bx0 - 2) * n.progress);
            if (bx1 - bx0 > 2 && done > 0) {
                d.fill(bx0 + 1, by1 - 2, bx0 + 1 + done, by1 - 1, State.DONE.ink(p));
            }
        }
        if (n.badge != null && !n.badge.isEmpty() && side >= 16) {
            BadgeComponent.drawLabel(d, t, n.badge, left + side + 2, top - 3);
        }
        return pulsing;
    }

    private void icon(Draw d, Palette p, IconArt art, int left, int top, int room) {
        int extent = Math.max(art.width(), art.height());
        float want = Math.min(extent * zoom, room);
        if (extent <= 0 || want <= extent) {
            ItemArt.fit(d, p, art, left, top, room, 0xFFFFFFFF, true);
            return;
        }
        int gs = Math.max(1, d.pixelScale());
        float s = Math.max(1F, (float) Math.floor(want / extent * gs) / gs);
        int iw = Math.round(art.width() * s);
        int ih = Math.round(art.height() * s);
        d.push(left + (room - iw) / 2, top + (room - ih) / 2, s);
        art.draw(d, 0, 0, 0xFFFFFFFF, 1F);
        d.pop();
    }

    private void face(Draw d, Theme t, Palette p, int left, int top, int side, Shape shape, State s) {
        int base = Shapes.mix(s.ink(p), 0xFF000000, 0.2F);
        Picture skin = skinPart(t, "graph.node." + s.name());
        if (skin == null) {
            skin = skinPart(t, "graph.node." + shape.name());
        }
        if (skin == null) {
            skin = skinPart(t, "graph.node");
        }
        if (skin != null) {
            PictureLook.fill(d, skin, left, top, side, side, base);
            return;
        }
        if (shape.face != null) {
            PictureLook.fill(d, shape.face, left, top, side, side, base);
            if (shape.edge != null) {
                PictureLook.fill(d, shape.edge, left, top, side, side, 0xFFFFFFFF);
            }
            return;
        }
        if (look == Look.SLOT) {
            if (shape == Shape.SQUARE) {
                t.frame().well(d, p, left, top, side, side, false);
            } else {
                fillShape(d, left, top, side, shape, p.wellEdge() | 0xFF000000);
                fillShape(d, left + 1, top + 1, side - 2, shape, p.slotFace() | 0xFF000000);
            }
            fillShape(d, left + 1, top + 1, side - 2, shape, Shapes.alpha(base, 0xB0));
            return;
        }
        int edge = Shapes.mix(p.frameDark() | 0xFF000000, 0xFF000000, 0.6F);
        fillShape(d, left, top, side, shape, edge);
        if (shape == Shape.SQUARE) {
            Shapes.rounded(d, left + 1, top + 1, side - 2, side - 2, 1, base);
            Shapes.bevel(d, left + 1, top + 1, side - 2, side - 2, 1, base, Shapes.Relief.RAISED);
        } else {
            fillShape(d, left + 1, top + 1, side - 2, shape, base);
            outlineTop(d, left + 1, top + 1, side - 2, shape, Shapes.mix(base, 0xFFFFFFFF, 0.3F));
        }
    }

    private static Picture skinPart(Theme t, String name) {
        return t.frame() instanceof SkinStyle s ? s.skin.exact(name) : null;
    }

    private final int[] rowRuns = new int[16];
    private final int[] innerRuns = new int[16];
    private final int[] partA = new int[16];

    private void fillShape(Draw d, int left, int top, int side, Shape shape, int argb) {
        if (side <= 0) {
            return;
        }
        if (shape == Shape.SQUARE || shape.face != null) {
            d.fill(left, top, left + side, top + side, argb);
            return;
        }
        drawPart(d, left, top, side, shape, 0, argb);
    }

    private void outline(Draw d, int left, int top, int side, Shape shape, int t, int argb) {
        if (shape == Shape.SQUARE || shape.face != null) {
            Shapes.band(d, left, top, side, side, 0, t, argb);
            return;
        }
        drawPart(d, left, top, side, shape, t, argb);
    }

    private void outlineTop(Draw d, int left, int top, int side, Shape shape, int argb) {
        drawPart(d, left, top, side, shape, -1, argb);
    }

    private static final class SmoothKey {
        Shape shape;
        int side;
        int t;
        int sub;
        int rgb;

        SmoothKey set(Shape shape, int side, int t, int sub, int rgb) {
            this.shape = shape;
            this.side = side;
            this.t = t;
            this.sub = sub;
            this.rgb = rgb;
            return this;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof SmoothKey k && k.shape == shape && k.side == side && k.t == t && k.sub == sub
                    && k.rgb == rgb;
        }

        @Override
        public int hashCode() {
            return (((shape.hashCode() * 31 + side) * 31 + t) * 31 + sub) * 31 + rgb;
        }
    }

    private final SmoothKey smoothProbe = new SmoothKey();

    private void drawPart(Draw d, int left, int top, int side, Shape shape, int t, int argb) {
        if (side <= 0) {
            return;
        }
        int sub = Smooth.scale(d);
        if (smooth && sub > 1 && shape != Shape.SQUARE && shape.face == null
                && (long) side * sub * side * sub <= Smooth.MAX_CELLS) {
            int[] r = smoothParts.get(smoothProbe.set(shape, side, t, sub, argb & 0xFFFFFF));
            if (r == null) {
                if (smoothParts.size() >= SMOOTH_KEPT) {
                    smoothParts.clear();
                }
                r = smoothPart(shape, side, t, sub, argb | 0xFF000000);
                smoothParts.put(new SmoothKey().set(shape, side, t, sub, argb & 0xFFFFFF), r);
            }
            Smooth.emitRuns(d, r, r.length / 5, left, top, sub, argb >>> 24);
            return;
        }
        for (int row = 0; row < side; row++) {
            int n = partRuns(shape, side, t, row, rowRuns);
            for (int i = 0; i < n; i++) {
                d.fill(left + rowRuns[2 * i], top + row, left + rowRuns[2 * i + 1], top + row + 1, argb);
            }
        }
    }

    private int[] smoothPart(Shape shape, int side, int t, int sub, int argb) {
        int fs = side * sub;
        int ss = SMOOTH_SS;
        int fine = fs * ss;
        if (smoothAcc.length < fs * fs) {
            smoothAcc = new float[fs * fs];
        }
        float[] acc = smoothAcc;
        Arrays.fill(acc, 0, fs * fs, 0F);
        int ft = t * sub * ss;
        for (int row = 0; row < fine; row++) {
            int n = partRuns(shape, fine, ft, row, rowRuns);
            int at = row / ss * fs;
            for (int i = 0; i < n; i++) {
                int a = rowRuns[2 * i];
                int b = rowRuns[2 * i + 1];
                for (int c = a / ss; c * ss < b; c++) {
                    acc[at + c] += Math.min(b, (c + 1) * ss) - Math.max(a, c * ss);
                }
            }
        }
        smoothLayer.begin(fs, fs, sub, 6);
        float unit = 1F / (ss * ss);
        for (int cy = 0; cy < fs; cy++) {
            for (int cx = 0; cx < fs; cx++) {
                smoothLayer.cover(cx, cy, acc[cy * fs + cx] * unit);
            }
        }
        smoothLayer.paint(argb);
        int[] r = smoothLayer.copyRuns();
        smoothLayer.clear();
        return r;
    }

    private int partRuns(Shape shape, int side, int t, int row, int[] out) {
        if (t == 0) {
            return shape.runs(side, row, out);
        }
        int n = shape.runs(side, row, partA);
        int m;
        int shift;
        if (t > 0) {
            int inner = side - 2 * t;
            m = inner > 0 ? shape.runs(inner, row - t, innerRuns) : 0;
            shift = t;
        } else {
            if (row >= side / 2) {
                return 0;
            }
            m = row < -t ? 0 : shape.runs(side, row + t, innerRuns);
            if (m > 1) {
                innerRuns[1] = innerRuns[2 * m - 1];
                m = 1;
            }
            shift = 0;
        }
        int k = 0;
        for (int i = 0; i < n; i++) {
            int a = partA[2 * i];
            int b = partA[2 * i + 1];
            for (int j = 0; j < m && a < b; j++) {
                int c = innerRuns[2 * j] + shift;
                int e = innerRuns[2 * j + 1] + shift;
                if (e <= a || c >= b) {
                    continue;
                }
                if (c > a && 2 * k + 1 < out.length) {
                    out[2 * k] = a;
                    out[2 * k + 1] = c;
                    k++;
                }
                a = Math.max(a, e);
            }
            if (a < b && 2 * k + 1 < out.length) {
                out[2 * k] = a;
                out[2 * k + 1] = b;
                k++;
            }
        }
        return k;
    }

    private void drawLabel(Draw d, Palette p, Node n) {
        if (n.label == null || n.label.isEmpty() || side(n) < DETAIL_PX) {
            return;
        }
        int side = side(n);
        int tw = d.width(n.label);
        int cxs = Math.round(toScreenX(n.x));
        int ty = top(n, side) + side + 3;
        int lx = cxs - tw / 2;
        d.fill(lx - 2, ty - 1, lx + tw + 2, ty + 9, Shapes.alpha(p.section() | 0xFF000000, 0xD0));
        d.text(n.label, lx, ty, p.text() | 0xFF000000);
    }


    /** A node picked by a click or the arrows; null when a click on empty space clears the pick. */
    @Incubating
    public NodeGraphComponent onSelect(Consumer<String> id) {
        this.onSelect = id;
        return this;
    }

    /** A node opened by a double click, Enter or Space. */
    @Incubating
    public NodeGraphComponent onActivate(Consumer<String> id) {
        this.onActivate = id;
        return this;
    }

    /** A click on a link, away from any node: its from and to ids. */
    @Incubating
    public NodeGraphComponent onLinkClick(BiConsumer<String, String> fromTo) {
        this.onLinkClick = fromTo;
        return this;
    }

    /** The node under the pointer as it changes; null when the pointer leaves the nodes. */
    @Incubating
    public NodeGraphComponent onHover(Consumer<String> id) {
        this.onHover = id;
        return this;
    }

    /** The card shown over a node; without it a node shows its label and its state's name. */
    @Incubating
    public NodeGraphComponent tip(Function<String, Tip> tip) {
        this.tip = tip;
        return this;
    }


    private final int[] hitRuns = new int[16];

    /** The node under a screen point, the last drawn first; a shaped node answers only inside its outline. */
    @Incubating
    public String nodeAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        settleView();
        if (overMini(mx, my)) {
            return null;
        }
        List<Node> all = new ArrayList<>(nodes.values());
        for (int i = all.size() - 1; i >= 0; i--) {
            Node n = all.get(i);
            int side = side(n);
            if (side < DOT_PX) {
                continue;
            }
            int left = left(n, side);
            int top = top(n, side);
            if (mx < left || mx >= left + side || my < top || my >= top + side) {
                continue;
            }
            if (n.shape != Shape.SQUARE
                    && !n.shape.covers(side, (int) Math.floor(mx - left), (int) Math.floor(my - top), hitRuns)) {
                continue;
            }
            return n.id;
        }
        return null;
    }

    /** The link whose drawn path passes within 3 GUI px of a screen point, or null. */
    @Incubating
    public Link linkAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        settleView();
        if (overMini(mx, my)) {
            return null;
        }
        for (int k = links.size() - 1; k >= 0; k--) {
            Link l = links.get(k);
            Node a = nodes.get(l.from);
            Node b = nodes.get(l.to);
            if (a == null || b == null) {
                continue;
            }
            int n = path(a, b, l.style != null ? l.style : linkStyle, px, py);
            double reach = 3D + l.width / 2D;
            for (int i = 0; i + 1 < n; i++) {
                if (segment(mx, my, toScreenX(px[i]), toScreenY(py[i]), toScreenX(px[i + 1]),
                        toScreenY(py[i + 1])) <= reach) {
                    return l;
                }
            }
        }
        return null;
    }

    private static double segment(double qx, double qy, double ax, double ay, double bx, double by) {
        double vx = bx - ax;
        double vy = by - ay;
        double len = vx * vx + vy * vy;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((qx - ax) * vx + (qy - ay) * vy) / len));
        double ex = ax + t * vx - qx;
        double ey = ay + t * vy - qy;
        return Math.sqrt(ex * ex + ey * ey);
    }

    @Override
    public Tip tipAt(double mx, double my) {
        String id = holding ? null : nodeAt(mx, my);
        if (id == null) {
            return super.tipAt(mx, my);
        }
        if (tip != null) {
            return tip.apply(id);
        }
        Node n = nodes.get(id);
        String title = n.label != null ? n.label : n.id;
        Tip.Builder card = Tip.card();
        if (n.icon != null) {
            card.icon(n.icon);
        }
        return card.title(title).badge(n.state.name()).build();
    }


    @Override
    protected boolean navigable() {
        return visible() && active() && !nodes.isEmpty();
    }

    /**
     * The kit's keyboard ring (the panel's, {@link Shapes#ring} 2 px out in text ink) round the focused node instead of
     * the whole graph, kept inside the box.
     */
    @Override
    protected boolean drawFocus(Draw d, Theme theme) {
        Node n = focusId == null ? null : nodes.get(focusId);
        if (n == null) {
            return false;
        }
        settleView();
        int side = side(n);
        int r = n.shape == Shape.CIRCLE ? side / 2 + 2 : 2;
        d.scissor(x + 1, y + 1, x + w - 1, y + h - 1);
        Shapes.ring(d, left(n, side) - 2, top(n, side) - 2, side + 4, side + 4, r, theme.palette().text());
        d.endScissor();
        return true;
    }

    @Override
    protected boolean activate() {
        String id = focusId != null ? focusId : selected;
        if (id == null || onActivate == null) {
            return false;
        }
        BaseComponent.click();
        onActivate.accept(id);
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible() || !active() || button != 0 || !isOver(mx, my)) {
            return false;
        }
        settleView();
        if (overMini(mx, my)) {
            miniHeld = true;
            miniPan(mx, my);
            return true;
        }
        holding = true;
        dragged = false;
        pressX = mx;
        pressY = my;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (miniHeld) {
            miniLayout();
            miniPan(Math.max(mmX, Math.min(mmX + mmW - 1, mx)), Math.max(mmY, Math.min(mmY + mmH - 1, my)));
            return true;
        }
        if (!holding) {
            return false;
        }
        if (!dragged && Math.abs(mx - pressX) + Math.abs(my - pressY) >= DRAG_START) {
            dragged = true;
        }
        if (dragged) {
            settleView();
            jumpTo(zoom, cx - (float) (dx / zoom), cy - (float) (dy / zoom));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (miniHeld) {
            miniHeld = false;
            return true;
        }
        if (!holding) {
            return false;
        }
        holding = false;
        if (dragged || !visible() || !active() || !isOver(mx, my)) {
            dragged = false;
            return true;
        }
        String id = nodeAt(mx, my);
        if (id != null) {
            long now = clock().getAsLong();
            boolean twice = id.equals(lastClickId) && now - lastClickAt <= DOUBLE_CLICK_MS;
            lastClickId = twice ? null : id;
            lastClickAt = now;
            focusId = id;
            pick(id);
            if (twice && onActivate != null) {
                onActivate.accept(id);
            }
            return true;
        }
        Link l = linkAt(mx, my);
        if (l != null) {
            if (onLinkClick != null) {
                BaseComponent.click();
                onLinkClick.accept(l.from, l.to);
            }
            return true;
        }
        if (selected != null) {
            pick(null);
        }
        return true;
    }

    private void pick(String id) {
        selected = id;
        if (onSelect != null) {
            BaseComponent.click();
            onSelect.accept(id);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!visible() || !active() || !isOver(mx, my) || amount == 0) {
            return false;
        }
        float z = zoom();
        float target = step(z, amount > 0 ? 1 : -1);
        if (target == z) {
            return false;
        }
        zoomAt(mx, my, target);
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!visible() || !active() || !keyboardOn() || nodes.isEmpty()) {
            return false;
        }
        View v = view();
        if (shift) {
            float sx = w * PAN_STEP / v.zoom();
            float sy = h * PAN_STEP / v.zoom();
            switch (key) {
                case LEFT -> glideTo(v.zoom(), v.x() - sx, v.y());
                case RIGHT -> glideTo(v.zoom(), v.x() + sx, v.y());
                case UP -> glideTo(v.zoom(), v.x(), v.y() - sy);
                case DOWN -> glideTo(v.zoom(), v.x(), v.y() + sy);
                default -> {
                    return false;
                }
            }
            return true;
        }
        switch (key) {
            case LEFT -> travel(-1, 0);
            case RIGHT -> travel(1, 0);
            case UP -> travel(0, -1);
            case DOWN -> travel(0, 1);
            case HOME -> home();
            case ENTER, SPACE -> {
                enterFocus();
                return activate();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(int codePoint) {
        if (!visible() || !active() || !keyboardOn() || nodes.isEmpty()) {
            return false;
        }
        switch (codePoint) {
            case '+', '=' -> zoomAt(x + w / 2D, y + h / 2D, step(zoom(), 1));
            case '-' -> zoomAt(x + w / 2D, y + h / 2D, step(zoom(), -1));
            case '0' -> home();
            case '[' -> follow(true);
            case ']' -> follow(false);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void enterFocus() {
        if (focusId != null && nodes.containsKey(focusId)) {
            return;
        }
        if (selected != null && nodes.containsKey(selected)) {
            focusId = selected;
            return;
        }
        settleView();
        double best = Double.MAX_VALUE;
        for (Node n : nodes.values()) {
            double dd = (n.x - cx) * (n.x - cx) + (n.y - cy) * (n.y - cy);
            if (dd < best) {
                best = dd;
                focusId = n.id;
            }
        }
    }

    void travel(int dx, int dy) {
        if (focusId != null && !nodes.containsKey(focusId)) {
            focusId = null;
        }
        enterFocus();
        Node f = nodes.get(focusId);
        Node best = null;
        double score = Double.MAX_VALUE;
        for (Node n : nodes.values()) {
            if (n == f) {
                continue;
            }
            double ax = (n.x - f.x) * dx + (n.y - f.y) * dy;
            double across = Math.abs((n.x - f.x) * dy - (n.y - f.y) * dx);
            if (ax <= 0 || across > ax) {
                continue;
            }
            double dist = Math.hypot(n.x - f.x, n.y - f.y);
            if (linked(f.id, n.id)) {
                dist /= 2;
            }
            if (dist < score) {
                score = dist;
                best = n;
            }
        }
        if (best != null) {
            moveTo(best.id);
        }
    }

    private boolean linked(String a, String b) {
        for (Link l : links) {
            if (l.from.equals(a) && l.to.equals(b) || l.from.equals(b) && l.to.equals(a)) {
                return true;
            }
        }
        return false;
    }

    void follow(boolean back) {
        enterFocus();
        String from = focusId;
        int start = 0;
        if (followTo != null && followTo.equals(focusId) && followFrom != null) {
            if (followBack == back) {
                from = followFrom;
                start = followIndex + 1;
            }
        }
        List<String> found = candidates(from, back);
        if (found.isEmpty()) {
            return;
        }
        if (from.equals(focusId) && followTo != null && followTo.equals(focusId) && followBack != back) {
            int i = found.indexOf(followFrom);
            start = Math.max(0, i);
        }
        if (found.size() == 1 && start > 0) {
            from = focusId;
            found = candidates(from, back);
            if (found.isEmpty()) {
                return;
            }
            start = 0;
        }
        int i = start % found.size();
        followFrom = from;
        followBack = back;
        followIndex = i;
        followTo = found.get(i);
        moveTo(followTo);
    }

    private List<String> candidates(String id, boolean back) {
        List<String> found = new ArrayList<>();
        for (Link l : links) {
            if (back ? l.to.equals(id) : l.from.equals(id)) {
                found.add(back ? l.from : l.to);
            }
        }
        return found;
    }

    private void moveTo(String id) {
        Node n = id == null ? null : nodes.get(id);
        if (n == null) {
            return;
        }
        focusId = id;
        pick(id);
        int side = side(n);
        int left = left(n, side);
        int top = top(n, side);
        if (left < x || top < y || left + side > x + w || top + side > y + h) {
            glideTo(zoom(), n.x, n.y);
        }
    }
}
