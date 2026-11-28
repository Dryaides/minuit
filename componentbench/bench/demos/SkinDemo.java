package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.theme.Decor;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.widget.PictureComponent;
import dev.dryaides.minuit.theme.Skin;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.StackComponent;
import dev.dryaides.minuit.widget.TabsComponent;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import java.util.List;

/**
 * Skins and decorations: pixel-art pictures in place of the theme's button, slot, tab and panel, one greyscale
 * button worn in every role's colour, a corner badge, and a tinted icon. Every picture is drawn here in code.
 */
public final class SkinDemo implements Demo {
    private static final int OUTLINE = 0xFF1B1B24;

    /** A square of {@code n} texels, outline and bevel, rounded by its four corner texels left out. */
    private static int[] bevel(int n, int light, int body, int dark, boolean sunk) {
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                boolean edgeX = x == 0 || x == n - 1;
                boolean edgeY = y == 0 || y == n - 1;
                int c;
                if (edgeX && edgeY) {
                    c = 0;
                } else if (edgeX || edgeY) {
                    c = OUTLINE;
                } else if (x == 1 || y == 1) {
                    c = sunk ? dark : light;
                } else if (x == n - 2 || y == n - 2) {
                    c = sunk ? light : dark;
                } else {
                    c = body;
                }
                px[y * n + x] = c;
            }
        }
        return px;
    }

    /** An inventory well: dark top and left, light bottom and right. */
    private static int[] slot() {
        int[] px = new int[18 * 18];
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                int c = 0xFF7E7A8C;
                if (x == 0 || y == 0) {
                    c = 0xFF2E2B38;
                } else if (x == 17 || y == 17) {
                    c = 0xFFE8E4F0;
                }
                px[y * 18 + x] = c;
            }
        }
        return px;
    }

    /** A tab: bevel without its bottom edge, so it sits on the content below. */
    private static int[] tab(int light, int body, int dark) {
        int[] px = bevel(12, light, body, dark, false);
        for (int x = 1; x < 11; x++) {
            px[11 * 12 + x] = body;
            px[10 * 12 + x] = body;
        }
        return px;
    }

    /** A five-point star, white on clear: a silhouette for a tinted icon. */
    private static int[] star() {
        int[] px = new int[16 * 16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double a = Math.atan2(y - 7.5, x - 7.5) + Math.PI / 2;
                double r = Math.hypot(x - 7.5, y - 7.5);
                double spike = 0.5 + 0.5 * Math.cos(5 * a);
                px[y * 16 + x] = r <= 3.2 + 4.3 * spike * spike ? 0xFFFFFFFF : 0;
            }
        }
        return px;
    }

    /** A red round badge with a white dot. */
    private static int[] badge() {
        int[] px = new int[8 * 8];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                double r = Math.hypot(x - 3.5, y - 3.5);
                px[y * 8 + x] = r > 3.9 ? 0 : r > 3.1 ? OUTLINE : r < 1.2 ? 0xFFFFFFFF : 0xFFD8323C;
            }
        }
        return px;
    }

    private static Picture baked(String key, int side, int[] px) {
        ImageSource src = ImageFamily.source();
        String id = src.bake("skindemo/" + key, new ImageSource.Pixels(side, side, px));
        return Picture.texture(id, side, side).pixelArt();
    }

    private static Picture stone() {
        return baked("stone", 12, bevel(12, 0xFFC9C6D4, 0xFF8F8BA0, 0xFF5A5668, false)).slice(4);
    }

    private static Picture stoneHover() {
        return baked("stone_hover", 12, bevel(12, 0xFFE2F0FF, 0xFF7FA6D6, 0xFF4A6A96, false)).slice(4);
    }

    private static Picture stonePressed() {
        return baked("stone_pressed", 12, bevel(12, 0xFFC9C6D4, 0xFF77738A, 0xFF4A4658, true)).slice(4);
    }

    private static Picture stoneOff() {
        return baked("stone_off", 12, bevel(12, 0xFF5E5B6A, 0xFF4A4756, 0xFF3A3846, false)).slice(4);
    }

    /** Greyscale, worn in the part's colour. */
    private static Picture grey() {
        return baked("grey", 12, bevel(12, 0xFFFFFFFF, 0xFFC8C8C8, 0xFF7A7A7A, false)).slice(4).tint(Picture.FACE);
    }

    private static Skin stoneButtons() {
        return Skin.parts().button(stone(), stoneHover(), stonePressed(), stoneOff());
    }

    private static ButtonComponent button(Scene s, int x, int y, String label) {
        return s.add(new ButtonComponent(new Box("b", x, y, 72, 20), label, () -> { }));
    }

    @Override
    public void states(Stage stage) {
        stage.state("pixel-art buttons: rest and disabled", 168, 36, s -> {
            button(s, 8, 8, "Craft").skin(stoneButtons());
            button(s, 88, 8, "Locked").skin(stoneButtons()).active(false);
        });
        stage.state("pixel-art button hovered", 168, 36, s -> {
            button(s, 8, 8, "Craft").skin(stoneButtons());
            button(s, 88, 8, "Trade").skin(stoneButtons());
            s.move(40, 18);
            s.settle(300);
        });
        stage.state("pixel-art button pressed", 168, 36, s -> {
            button(s, 8, 8, "Craft").skin(stoneButtons());
            button(s, 88, 8, "Trade").skin(stoneButtons());
            s.press(40, 18);
        });
        stage.state("one greyscale texture in every role", 248, 36, s -> {
            button(s, 8, 8, "Plain").skin(grey());
            button(s, 88, 8, "Primary").role(ButtonComponent.Role.PRIMARY).skin(grey());
            button(s, 168, 8, "Delete").role(ButtonComponent.Role.DESTRUCTIVE).skin(grey());
        });
        stage.state("skinned panel: buttons and slots inside follow", 200, 92, s -> {
            Picture panel = baked("panel", 16, bevel(16, 0xFFB8A27A, 0xFF8C7450, 0xFF5E4A30, false)).slice(5);
            StackComponent stack = s.add(new StackComponent(new Box("s", 8, 8, 184, 76)).gap(4));
            stack.background(panel);
            stack.skin(stoneButtons().slot(baked("slot", 18, slot()), null));
            stack.decor(Decor.under(panel).outset(4));
            for (int i = 0; i < 3; i++) {
                stack.add(new SlotComponent(new Box("slot" + i, 0, 0, 18, 18)));
            }
            stack.add(new ButtonComponent(new Box("b1", 0, 0, 80, 20), "Stone", () -> { }));
            stack.add(new ButtonComponent(new Box("b2", 0, 0, 80, 20), "Own skin", () -> { })).skin(grey());
        });
        stage.state("skinned tabs", 240, 40, s -> {
            Picture rest = baked("tab", 12, tab(0xFFB0ACBE, 0xFF7A7690, 0xFF4A4658));
            Picture shown = baked("tab_on", 12, tab(0xFFE6E2F2, 0xFFC4C0D4, 0xFF8E8AA0));
            s.add(new TabsComponent(new Box("t", 8, 8, 224, 20), List.of("Mods", "Packs", "Shaders"), 1, i -> { }))
                    .skin(Skin.parts().tab(rest.slice(4), shown.slice(4)));
        });
        stage.state("decor: badge on the corner, frame outside", 112, 44, s -> {
            Picture frame = baked("frame", 12, bevel(12, 0xFFFFE08A, 0x00000000, 0xFFB08A2A, false)).slice(3);
            button(s, 20, 12, "Mail").skin(stoneButtons())
                    .decor(Decor.under(frame).outset(3), Decor.over(baked("badge", 8, badge())).at(1F, 0F, 8, 8).offset(2, -3));
        });
        stage.state("tinted atlas icon: theme ink, disabled, gold", 152, 52, s -> {
            ImageFamily.source().bake("skindemo/star", new ImageSource.Pixels(16, 16, star()));
            Picture icon = Picture.of(AtlasIcon.whole("minuit:baked/skindemo/star.png", 16).tinted()).size(32, 32);
            s.add(new PictureComponent(new Box("p", 8, 8, 40, 36), icon));
            s.add(new PictureComponent(new Box("p", 56, 8, 40, 36), icon)).active(false);
            s.add(new PictureComponent(new Box("p", 104, 8, 40, 36), icon.tint(0xFFE0B040)));
        });
    }
}
