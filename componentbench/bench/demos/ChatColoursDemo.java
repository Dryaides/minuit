package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.internal.TipPalettes;

/**
 * The sixteen chat colours of the game as text on the tip card face: the exact colour with no lift, the old lift
 * (4.5:1, chroma cut by 7 % steps), and the card's own ink today ({@link ItemTipLook#inkOf}: 3:1, hue kept, widest
 * chroma sRGB holds, dark and light pairs kept apart).
 */
public final class ChatColoursDemo implements Demo {
    private static final int[] CHAT = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    private static final String[] NAMES = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple",
            "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};

    @Override
    public void states(Stage stage) {
        stage.state("16 chat colours, minecraft, before and after", 246, 196, s -> s.paint((d, t) -> {
            ItemTipLook look = ItemTipLook.begin(t);
            int face = TipPalettes.of(t).surface() | 0xFF000000;
            look.frame(d, 8, 8, 230, 180);
            d.text("minecraft", 8, 8, look.nextInk());
            d.text("before", 86, 8, look.nextInk());
            d.text("after", 164, 8, look.nextInk());
            for (int i = 0; i < CHAT.length; i++) {
                int y = 20 + i * 10;
                boolean themeInk = CHAT[i] == 0xFFFFFF || CHAT[i] == 0xAAAAAA || CHAT[i] == 0x555555;
                int before = themeInk ? look.inkOf(CHAT[i]) : oldInk(CHAT[i], face);
                d.text(NAMES[i], 8, y, 0xFF000000 | CHAT[i]);
                d.text(NAMES[i], 86, y, before);
                d.text(NAMES[i], 164, y, look.inkOf(CHAT[i]));
            }
            ItemTipLook.end();
        }));
    }

    /** The earlier lift: OKLab lightness in 0.01 steps until 4.5:1, chroma cut by 7 % steps to fit sRGB. */
    private static int oldInk(int rgb, int face) {
        int c = rgb | 0xFF000000;
        if (contrast(c, face) >= 4.5D) {
            return c;
        }
        double[] lab = oklab(c);
        double step = oklab(face)[0] > 0.6D ? -0.01D : 0.01D;
        double end = step < 0 ? 0.05D : 0.99D;
        for (double l = lab[0]; step < 0 ? l > end : l < end; l += step) {
            int moved = l == lab[0] ? c : fromOklab(l, lab[1], lab[2]);
            if (contrast(moved, face) >= 4.5D) {
                return moved;
            }
        }
        return fromOklab(end, lab[1], lab[2]);
    }

    private static double contrast(int a, int b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05D) / (Math.min(x, y) + 0.05D);
    }

    private static double luminance(int c) {
        return 0.2126D * linear(c >> 16 & 0xFF) + 0.7152D * linear(c >> 8 & 0xFF) + 0.0722D * linear(c & 0xFF);
    }

    private static double linear(int channel) {
        double v = channel / 255D;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static double[] oklab(int c) {
        double r = linear(c >> 16 & 0xFF);
        double g = linear(c >> 8 & 0xFF);
        double b = linear(c & 0xFF);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[] {0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    private static int fromOklab(double lightness, double a, double b) {
        double k = 1D;
        double[] rgb = toLinear(lightness, a, b);
        for (int i = 0; i < 40 && !inGamut(rgb); i++) {
            k *= 0.93D;
            rgb = toLinear(lightness, a * k, b * k);
        }
        return 0xFF000000 | encode(rgb[0]) << 16 | encode(rgb[1]) << 8 | encode(rgb[2]);
    }

    private static double[] toLinear(double lightness, double a, double b) {
        double l = Math.pow(lightness + 0.3963377774 * a + 0.2158037573 * b, 3);
        double m = Math.pow(lightness - 0.1055613458 * a - 0.0638541728 * b, 3);
        double s = Math.pow(lightness - 0.0894841775 * a - 1.2914855480 * b, 3);
        return new double[] {4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
                -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
                -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s};
    }

    private static boolean inGamut(double[] rgb) {
        for (double v : rgb) {
            if (v < -1e-4 || v > 1 + 1e-4) {
                return false;
            }
        }
        return true;
    }

    private static int encode(double linear) {
        double v = Math.max(0D, Math.min(1D, linear));
        v = v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
        return (int) Math.round(v * 255D);
    }
}
