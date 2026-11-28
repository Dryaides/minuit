package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Palette.Role;
import dev.dryaides.minuit.draw.Shapes;

import java.util.List;
import java.util.Locale;

public final class RoleSteps {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int INK = 0xFF09090B;
    private static final int BLACK = 0xFF000000;

    private RoleSteps() {
    }

    public static int textOn(int c) {
        return Accent.whiteOn(c) ? WHITE : INK;
    }

    public static int hover(int c) {
        return Shapes.mix(c, textOn(c) == WHITE ? BLACK : WHITE, 0.15F);
    }

    public static int deep(int c) {
        return Shapes.mix(c, BLACK, 0.25F);
    }

    /**
     * A set of roles the colour editor shows as one row: one base colour, the other roles derived from it.
     * Ids are what {@code config/minuit-colors.json} saves.
     */
    public enum Group {
        PRIMARY("primary", Role.PRIMARY, Role.PRIMARY_HOVER, Role.PRIMARY_TEXT),
        ACCENT("accent", Role.ACCENT, Role.ACCENT_DEEP),
        BUTTON("button", Role.RAISED, Role.RAISED_HOVER, Role.RAISED_TEXT),
        DESTRUCTIVE("destructive", Role.DESTRUCTIVE, Role.DESTRUCTIVE_HOVER, Role.DESTRUCTIVE_TEXT),
        SURFACE("surface", Role.SURFACE, Role.SURFACE_EDGE),
        CARD("card", Role.SECTION),
        WELL("well", Role.WELL, Role.WELL_EDGE),
        FRAME("frame", Role.FRAME, Role.FRAME_DARK, Role.FRAME_LIGHT),
        TEXT("text", Role.TEXT, Role.TEXT_SOFT, Role.TEXT_FAINT),
        GOOD("good", Role.GOOD),
        WARN("warn", Role.WARN),
        BAD("bad", Role.BAD),
        VALUE("value", Role.VALUE),
        TRACK("track", Role.TRACK);

        public final String id;
        public final List<Role> roles;

        Group(String id, Role... roles) {
            this.id = id;
            this.roles = List.of(roles);
        }

        public static Group byId(String id) {
            for (Group g : values()) {
                if (g.id.equals(id)) {
                    return g;
                }
            }
            return null;
        }

        public static Group of(Role role) {
            for (Group g : values()) {
                if (g.roles.contains(role)) {
                    return g;
                }
            }
            return null;
        }

        public int base(Palette p) {
            return p.get(this.roles.get(0));
        }

        public void write(Palette.Builder b, Palette from, int c) {
            switch (this) {
                case PRIMARY -> b.set(Role.PRIMARY, c).set(Role.PRIMARY_HOVER, hover(c)).set(Role.PRIMARY_TEXT, textOn(c));
                case BUTTON -> b.set(Role.RAISED, c).set(Role.RAISED_HOVER, hover(c)).set(Role.RAISED_TEXT, textOn(c));
                case DESTRUCTIVE -> b.set(Role.DESTRUCTIVE, c).set(Role.DESTRUCTIVE_HOVER, hover(c))
                        .set(Role.DESTRUCTIVE_TEXT, textOn(c));
                case ACCENT -> b.set(Role.ACCENT, c).set(Role.ACCENT_DEEP, deep(c));
                case SURFACE -> b.set(Role.SURFACE, c).set(Role.SURFACE_EDGE, deep(c));
                case WELL -> b.set(Role.WELL, c).set(Role.WELL_EDGE, deep(c));
                case FRAME -> b.set(Role.FRAME, c).set(Role.FRAME_DARK, Shapes.mix(c, BLACK, 0.3F))
                        .set(Role.FRAME_LIGHT, Shapes.mix(c, WHITE, 0.3F));
                case TEXT -> {
                    int under = from.surface() | BLACK;
                    b.set(Role.TEXT, c).set(Role.TEXT_SOFT, Shapes.mix(c, under, 0.3F))
                            .set(Role.TEXT_FAINT, Shapes.mix(c, under, 0.55F));
                }
                default -> b.set(this.roles.get(0), c);
            }
        }
    }

    public static String roleName(Role role) {
        String[] parts = role.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            out.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return out.toString();
    }

    public static Role role(String name) {
        for (Role r : Role.values()) {
            if (roleName(r).equals(name)) {
                return r;
            }
        }
        return null;
    }
}
