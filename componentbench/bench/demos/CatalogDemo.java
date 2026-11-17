package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.AsyncImage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.CheckboxComponent;
import dev.dryaides.minuit.DescriptionListComponent;
import dev.dryaides.minuit.DrawerComponent;
import dev.dryaides.minuit.DropdownComponent;
import dev.dryaides.minuit.GridComponent;
import dev.dryaides.minuit.Icon;
import dev.dryaides.minuit.RichText;
import dev.dryaides.minuit.RichTextComponent;
import dev.dryaides.minuit.ScrollComponent;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.StackComponent;
import dev.dryaides.minuit.SurfaceSide;
import dev.dryaides.minuit.TextFieldComponent;
import dev.dryaides.minuit.TextMeasure;
import dev.dryaides.minuit.ToggleGroupComponent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * An online catalogue screen to copy: Installed/Online tabs, search, sort, filters, a scrolling card grid and
 * a side sheet with the facts, an Install button that goes busy, then fills, then reads Installed, and votes.
 * The data is invented; a real mod swaps {@link World} for its own rows and the button callbacks for its network.
 */
public final class CatalogDemo implements Demo {
    private static final int W = 408;
    private static final int H = 248;
    private static final int PAD = 8;
    private static final int INNER = W - 2 * PAD;
    private static final int ROW_A = 8;
    private static final int ROW_B = 30;
    private static final int LIST_TOP = 54;
    private static final int CARD_H = 76;
    private static final int GAP = 4;
    private static final int SHEET_W = 168;
    private static final int ICON = 18;

    private static final String[] SORTS = {"Newest", "Top", "Name", "Size", "Players"};
    private static final String[] PLAYERS = {"Any players", "2 players", "4 players", "6 players", "8 players"};
    private static final int[] PLAYER_STEPS = {0, 2, 4, 6, 8};

    /** One catalogue row. {@code installed}, {@code installing} and {@code progress} change while the demo runs. */
    private static final class World {
        final String id;
        final String name;
        final int size; // 0 small, 1 medium, 2 large
        final String dims;
        final int minPlayers;
        final int maxPlayers;
        final int up;
        final int down;
        final String shot;
        final String about;
        boolean installed;
        boolean installing;
        float progress = -1F;
        int myVote;

        World(String id, String name, int size, String dims, int minPlayers, int maxPlayers,
              int up, int down, String shot, String about, boolean installed) {
            this.id = id;
            this.name = name;
            this.size = size;
            this.dims = dims;
            this.minPlayers = minPlayers;
            this.maxPlayers = maxPlayers;
            this.up = up;
            this.down = down;
            this.shot = shot;
            this.about = about;
            this.installed = installed;
        }
    }

    private static List<World> worlds() {
        return List.of(
                new World("airship", "Airship", 1, "128x64x128", 2, 8, 42, 3, "airship.png",
                        "A long hull under two balloons, decks open to the sky.", true),
                new World("castle", "Castle", 2, "256x96x256", 4, 12, 31, 5, "castle.png",
                        "Walled keep with towers, a courtyard and a great hall.", false),
                new World("cottage", "Cottage", 0, "64x32x64", 2, 4, 18, 1, "cottage.png",
                        "A small house with a garden, built for two.", true),
                new World("estuary", "Estuary", 1, "160x48x160", 2, 6, 57, 2, "estuary.png",
                        "River mouth with reed banks and a wooden pier.", false),
                new World("factory", "Factory", 2, "320x96x320", 6, 16, 24, 9, "factory.png",
                        "Halls, conveyors and catwalks over three floors.", true),
                new World("galleon", "Galleon", 1, "144x72x144", 2, 8, 12, 0, "galleon.png",
                        "A three-masted ship at anchor, holds included.", false),
                new World("spacebase", "Space base", 1, "192x64x192", 2, 8, 9, 4, "spacebase.png",
                        "Domes and corridors on a grey plain.", false),
                new World("trainstation", "Train station", 2, "224x56x224", 8, 20, 36, 7, "trainstation.png",
                        "Platforms under a glass roof, made for team matches.", false));
    }

    // ---- the screen ----

    private static final class Catalog {
        final Scene s;
        final List<World> all = worlds();
        List<World> view = List.of();
        World open;

        boolean installedTab;
        String query = "";
        int sort;
        boolean reversed;
        int sizeFilter; // 0 any, 1 small, 2 medium, 3 large
        int playerStep;
        boolean hideInstalled;

        ToggleGroupComponent tabs;
        TextFieldComponent search;
        ButtonComponent orderBtn;
        ScrollComponent scroll;
        GridComponent<World> grid;
        DrawerComponent sheet;
        ButtonComponent installBtn;
        ButtonComponent upBtn;
        ButtonComponent downBtn;

        Catalog(Scene s) {
            this.s = s;
            tabsAndSearch();
            filters();
            cards();
            sideSheet();
            sync();
        }

        void tabsAndSearch() {
            tabs = s.add(new ToggleGroupComponent(new Box("tabs", PAD, ROW_A, 130, ICON), List.of("Installed", "Online"),
                    ToggleGroupComponent.Mode.SINGLE, Set.of(1), on -> {
                installedTab = on.contains(0);
                changed();
            }).required(true));
            search = s.add(new TextFieldComponent(new Box("search", PAD + 138, ROW_A, INNER - 138, ICON), "", q -> {
                query = q;
                changed();
            }).placeholder("Search worlds").maxLength(48).leadingIcon(Icon.SEARCH).clearButton(true));
        }

        void filters() {
            s.add(DropdownComponent.of(new Box("sort", PAD, ROW_B, 74, ICON), List.of(SORTS), 0, i -> {
                sort = i;
                changed();
            }));
            orderBtn = s.add(new ButtonComponent(new Box("order", PAD + 76, ROW_B, ICON, ICON), "", () -> {
                reversed = !reversed;
                changed();
            }).role(ButtonComponent.Role.SECONDARY));
            s.add(new ToggleGroupComponent(new Box("size", PAD + 102, ROW_B, 84, ICON), List.of("S", "M", "L", "Any"),
                    ToggleGroupComponent.Mode.SINGLE, Set.of(3), on -> {
                int i = on.isEmpty() ? 3 : on.iterator().next();
                sizeFilter = i == 3 ? 0 : i + 1;
                changed();
            }).required(true));
            s.add(DropdownComponent.of(new Box("players", PAD + 194, ROW_B, 78, ICON), List.of(PLAYERS), 0, i -> {
                playerStep = i;
                changed();
            }));
            String hide = "Hide installed";
            s.add(new CheckboxComponent(new Box("hide", PAD + 280, ROW_B, CheckboxComponent.chipWidth(hide, ICON), ICON),
                    hide, false, on -> {
                hideInstalled = on;
                changed();
            }).chip(true));
        }

        void cards() {
            scroll = s.add(new ScrollComponent(new Box("worlds", PAD, LIST_TOP, INNER, H - PAD - LIST_TOP)));
            scroll.bottomRoom = 4;
            scroll.fit = false;
            int cols = 3;
            int gridW = INNER - ScrollComponent.BAR - 8;
            GridComponent.CellRenderer<World> thumbnails = GridComponent.thumbnails(Catalog::picture, w -> w.name);
            grid = scroll.add(new GridComponent<World>(new Box("cards", PAD + 4, LIST_TOP + 4, gridW, 0), cols, CARD_H, GAP, GAP,
                    List.of(), (d, th, w, cell, hovered, selected) -> {
                thumbnails.draw(d, th, w, cell, hovered, selected);
                String votes = "+" + w.up;
                int tw = d.width(votes) + 4;
                Shapes.rounded(d, cell.x() + 6, cell.y() + 5, tw, 11, 2, th.palette().well());
                d.text(votes, cell.x() + 8, cell.y() + 7, th.palette().textSoft());
                if (w.installed) {
                    Shapes.rounded(d, cell.right() - 17, cell.y() + 5, 11, 11, 2, th.palette().well());
                    th.icon(Icon.CHECK).draw(d, cell.right() - 15, cell.y() + 7, th.palette().good(), 1F);
                }
            }, w -> {
                if (w == open) {
                    sheet.close();
                } else {
                    choose(w);
                }
            }));
            grid.onDeselect(() -> sheet.close());
            int cellW = (gridW - GAP * (cols - 1)) / cols;
            grid.minCellWidth(Math.min(cellW, (gridW - SHEET_W - 12 - GAP) / 2));
        }

        static AsyncImage picture(World w) {
            return Shots.image("maps/" + w.shot, 320, 180);
        }

        /** A fresh sheet with its footer; {@link #choose} builds one per card. */
        void sideSheet() {
            StackComponent foot = new StackComponent(new Box("sheet_foot", 0, 0, 0, 0)).gap(GAP);
            installBtn = foot.add(new ButtonComponent(new Box("install", 0, 0, 0, ICON), "Install", this::install));
            StackComponent row = foot.add(new StackComponent(new Box("sheet_row", 0, 0, 0, ICON)).vertical(false).gap(GAP));
            upBtn = row.add(new ButtonComponent(new Box("up", 0, 0, ICON, ICON), "", () -> vote(1)).icon(Icon.ARROW_UP));
            downBtn = row.add(new ButtonComponent(new Box("down", 0, 0, ICON, ICON), "", () -> vote(-1)).icon(Icon.ARROW_DOWN));
            row.add(new ButtonComponent(new Box("report", 0, 0, 0, ICON), "Report", () -> { }).relief(0F));
            sheet = s.add(new DrawerComponent(new Box("sheet", PAD, LIST_TOP, INNER, H - PAD - LIST_TOP), SurfaceSide.RIGHT, SHEET_W)
                    .modal(false).push(grid).footer(foot).onClose(() -> {
                open = null;
                grid.selected = null;
            }));
        }

        void choose(World w) {
            open = w;
            grid.selected = w;
            sheet.push(null);
            s.panel().remove(sheet);
            sideSheet();
            sheet.title(w.name).content(sheetBody(w));
            sync();
            sheet.open(s.panel());
        }

        StackComponent sheetBody(World w) {
            int width = SHEET_W - 20;
            StackComponent stack = new StackComponent(new Box("sheet_body", 0, 0, width, 0)).gap(4);
            // Rich text turns the URL into a short link. The line break puts it on its own line: the last-line rule
            // works per paragraph, so it takes no word from the sentence above.
            String about = w.about + "\nhttps://example.org/worlds/" + w.id;
            int lines = RichText.parse(w.about).wrap(TextMeasure.draw(), width).size() + 1;
            stack.add(new RichTextComponent(new Box("about", 0, 0, 0, lines * 10), about).lines(lines)
                    .color(s.palette().textSoft()));
            DescriptionListComponent facts = new DescriptionListComponent(new Box("facts", 0, 0, width, 0))
                    .row("Players", w.minPlayers + " to " + w.maxPlayers)
                    .row("Size", w.dims)
                    .row("Class", new String[] {"Small", "Medium", "Large"}[w.size]);
            facts.h = facts.naturalHeight();
            stack.add(facts);
            stack.add(new RichTextComponent(new Box("votes", 0, 0, 0, 9), w.up + " up, " + w.down + " down")
                    .color(s.palette().textSoft()));
            return stack;
        }

        void install() {
            if (open == null || open.installed || open.installing) {
                return;
            }
            open.installing = true;
            open.progress = -1F;
            sync();
        }

        void vote(int v) {
            open.myVote = open.myVote == v ? 0 : v;
            sync();
        }

        /** A filter or the query changed: back to the top of the grid, then rebuild the list. */
        void changed() {
            scroll.setScroll(0);
            sync();
        }

        void sync() {
            view = filtered();
            grid.setItems(view);
            orderBtn.icon(reversed ? Icon.ARROW_UP : Icon.ARROW_DOWN);
            orderBtn.tooltip(reversed ? "Reversed order" : "Default order");
            if (open != null && !view.contains(open)) {
                sheet.close();
            }
            if (open != null) {
                syncFooter(open);
            }
        }

        void syncFooter(World w) {
            if (w.installed) {
                installBtn.done("Installed", 0);
            } else if (w.installing) {
                installBtn.label = w.progress < 0F ? "Installing" : "Installing " + Math.round(w.progress * 100) + "%";
                if (w.progress < 0F) {
                    if (!installBtn.filling()) {
                        installBtn.busy(true);
                    }
                } else {
                    installBtn.progress(w.progress);
                }
            } else {
                installBtn.clearProgress();
                installBtn.label = "Install";
            }
            upBtn.selected(w.myVote == 1);
            downBtn.selected(w.myVote == -1);
        }

        /** What the server would report: the download advanced to {@code fraction}. */
        void progress(World w, float fraction) {
            w.progress = fraction;
            sync();
        }

        void finish(World w) {
            w.installing = false;
            w.installed = true;
            sync();
        }

        List<World> filtered() {
            List<World> out = new ArrayList<>();
            String q = query.trim().toLowerCase(Locale.ROOT);
            for (World w : all) {
                boolean fits = PLAYER_STEPS[playerStep] == 0
                        || w.minPlayers <= PLAYER_STEPS[playerStep] && PLAYER_STEPS[playerStep] <= w.maxPlayers;
                if ((installedTab && !w.installed) || (hideInstalled && w.installed)
                        || (sizeFilter != 0 && w.size != sizeFilter - 1) || !fits
                        || (!q.isEmpty() && !w.name.toLowerCase(Locale.ROOT).contains(q)
                        )) {
                    continue;
                }
                out.add(w);
            }
            Comparator<World> order = switch (sort) {
                case 1 -> Comparator.comparingInt((World w) -> w.up).reversed();
                case 2 -> Comparator.comparing((World w) -> w.name);
                case 3 -> Comparator.comparingInt((World w) -> w.size);
                case 4 -> Comparator.comparingInt((World w) -> w.maxPlayers);
                default -> (a, b) -> 0;
            };
            out.sort(reversed ? order.reversed() : order);
            return out;
        }

        World named(String name) {
            return all.stream().filter(w -> w.name.equals(name)).findFirst().orElseThrow();
        }

        void clickCard(String name) {
            s.move(0, 0);
            Box cell = grid.cell(view.indexOf(named(name)));
            s.click(cell.x() + cell.w() / 2, cell.y() + cell.h() / 2);
            s.waitMs(400);
        }

        void clickInstall() {
            s.move(0, 0);
            s.click(installBtn.x + installBtn.w / 2, installBtn.y + installBtn.h / 2);
        }
    }

    @Override
    public void states(Stage stage) {
        stage.state("online grid", W, H, s -> new Catalog(s));

        stage.state("card chosen", W, H, s -> {
            Catalog c = new Catalog(s);
            c.clickCard("Estuary");
        });

        stage.state("search narrows the grid", W, H, s -> {
            Catalog c = new Catalog(s);
            s.focus(c.search);
            s.type("house");
        });

        stage.state("installed only", W, H, s -> {
            Catalog c = new Catalog(s);
            s.move(0, 0);
            s.click(c.tabs.x + 20, c.tabs.y + c.tabs.h / 2);
        });

        stage.state("installing", W, H, s -> {
            Catalog c = new Catalog(s);
            c.clickCard("Estuary");
            c.clickInstall();
            c.progress(c.named("Estuary"), 0.6F);
            s.waitMs(300);
        });

        stage.state("installed", W, H, s -> {
            Catalog c = new Catalog(s);
            c.clickCard("Estuary");
            c.clickInstall();
            c.finish(c.named("Estuary"));
            s.waitMs(300);
        });
    }
}
