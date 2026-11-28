package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.StatusBarComponent;

/**
 * The icons the kit's screens ask for, by meaning. Each has a pixel glyph as its default; a
 * {@link Theme} can replace any of them with its own art ({@link Theme#withIcon}).
 */
public enum Icon {
    MIC(new Glyph(
            "...XXX...",
            "...XXX...",
            "...XXX...",
            ".X.XXX.X.",
            ".X.XXX.X.",
            "..X...X..",
            "...XXX...",
            "....X....",
            "..XXXXX..")),
    CLOSE(new Glyph(
            "XX.....XX",
            "XXX...XXX",
            ".XXX.XXX.",
            "..XXXXX..",
            "...XXX...",
            "..XXXXX..",
            ".XXX.XXX.",
            "XXX...XXX",
            "XX.....XX")),
    BACK(new Glyph(
            "....X....",
            "...XX....",
            "..XXX....",
            ".XXXXXXXX",
            "XXXXXXXXX",
            ".XXXXXXXX",
            "..XXX....",
            "...XX....",
            "....X....")),
    CHECK(new Glyph(
            ".........",
            ".......XX",
            "......XXX",
            "X....XXX.",
            "XX..XXX..",
            "XXXXXX...",
            ".XXXX....",
            "..XX.....",
            ".........")),
    WARN(new Glyph(
            "....X....",
            "...XXX...",
            "..XXXXX..",
            "..XX.XX..",
            ".XXX.XXX.",
            ".XXX.XXX.",
            "XXXXXXXXX",
            "XXXX.XXXX",
            "XXXXXXXXX")),
    PREV(new Glyph(
            "......X..",
            ".....XX..",
            "....XXX..",
            "...XXXX..",
            "..XXXXX..",
            "...XXXX..",
            "....XXX..",
            ".....XX..",
            "......X..")),
    NEXT(new Glyph(
            "..X......",
            "..XX.....",
            "..XXX....",
            "..XXXX...",
            "..XXXXX..",
            "..XXXX...",
            "..XXX....",
            "..XX.....",
            "..X......")),
    LOCK(new Glyph(
            "..XXXXX..",
            ".XX...XX.",
            ".XX...XX.",
            ".XX...XX.",
            "XXXXXXXXX",
            "XXXXXXXXX",
            "XXXX.XXXX",
            "XXXX.XXXX",
            "XXXXXXXXX")),
    PLUS(new Glyph(
            ".........",
            "...XXX...",
            "...XXX...",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            "...XXX...",
            "...XXX...",
            ".........")),
    TRASH(new Glyph(
            "...XXX...",
            "XXXXXXXXX",
            ".XXXXXXX.",
            ".XX.X.XX.",
            ".XX.X.XX.",
            ".XX.X.XX.",
            ".XX.X.XX.",
            ".XXXXXXX.",
            ".........")),
    REFRESH(new Glyph(
            "..XXX....",
            ".X...X.X.",
            "X.....XX.",
            "X....XXX.",
            "X........",
            "X.....X..",
            ".X...X...",
            "..XXX....",
            ".........")),
    /** REFRESH mirrored: the counterclockwise turn. */
    REFRESH_ALT(new Glyph(
            "....XXX..",
            ".X.X...X.",
            ".XX.....X",
            ".XXX....X",
            "........X",
            "..X.....X",
            "...X...X.",
            "....XXX..",
            ".........")),
    SHUFFLE(new Glyph(
            ".......X.",
            "XXX..XXXX",
            "...X.X.X.",
            "...X.X...",
            "....X....",
            "...X.X...",
            "...X.X.X.",
            "XXX..XXXX",
            ".......X.")),
    PLAY(new Glyph(
            "XX.......",
            "XXXX.....",
            "XXXXXX...",
            "XXXXXXXX.",
            "XXXXXXXXX",
            "XXXXXXXX.",
            "XXXXXX...",
            "XXXX.....",
            "XX.......")),
    STOP(new Glyph(
            ".........",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".........")),
    EAR(new Glyph(
            ".........",
            "..XXXX...",
            ".X....X..",
            ".X.XX.X..",
            "....X.X..",
            "...X..X..",
            "...X.X...",
            ".X..X....",
            "..XX.....")),
    SPEAKER(new Glyph(
            "....X....",
            "...XX...X",
            "XXXXX.X.X",
            "XXXXX..XX",
            "XXXXX..X.",
            "XXXXX..XX",
            "XXXXX.X.X",
            "...XX...X",
            "....X....")),
    CHIP(new Glyph(
            "..X.X.X..",
            ".XXXXXXX.",
            "XXXXXXXXX",
            ".XX...XX.",
            "XXX.X.XXX",
            ".XX...XX.",
            "XXXXXXXXX",
            ".XXXXXXX.",
            "..X.X.X..")),
    GLOBE(new Glyph(
            "..XXXXX..",
            ".X..X..X.",
            "XXXXXXXXX",
            "X..X.X..X",
            "X..X.X..X",
            "X..X.X..X",
            "XXXXXXXXX",
            ".X..X..X.",
            "..XXXXX..")),
    BUG(new Glyph(
            ".X.....X.",
            "..X...X..",
            "...XXX...",
            "..XXXXX..",
            "XXXXXXXXX",
            "..XXXXX..",
            "XXXXXXXXX",
            "..XXXXX..",
            ".X.XXX.X.")),
    FLAME(new Glyph(
            "....X....",
            "...XX....",
            "...XXX...",
            "..XXXX.X.",
            "..XX.XXX.",
            ".XX..XXX.",
            ".XX...XX.",
            "..XX.XX..",
            "...XXX...")),
    DOWNLOAD(new Glyph(
            "...XXX...",
            "...XXX...",
            "...XXX...",
            ".XXXXXXX.",
            "..XXXXX..",
            "...XXX...",
            "....X....",
            "X.......X",
            "XXXXXXXXX")),
    /** A paintbrush: colours and themes. The name stays PALETTE for callers. */
    PALETTE(new Glyph(
            "........X",
            ".......XX",
            "......XX.",
            ".....XX..",
            "...XX....",
            "..XXX....",
            ".XXX.....",
            ".XX......",
            ".........")),
    FOLDER(new Glyph(
            ".........",
            "XXXX.....",
            "X..XXXXXX",
            "X.......X",
            "XXXXXXXXX",
            "X.......X",
            "X.......X",
            "X.......X",
            "XXXXXXXXX")),
    /** A door with an arrow walking out: leave a room or a game. */
    EXIT(new Glyph(
            "XXXXX....",
            "X...X....",
            "X...X.X..",
            "X...X.XX.",
            "X.XXXXXXX",
            "X...X.XX.",
            "X...X.X..",
            "X...X....",
            "XXXXX....")),
    CARET(new Glyph(
            ".........",
            ".........",
            ".........",
            "XXXXXXXXX",
            ".XXXXXXX.",
            "..XXXXX..",
            "...XXX...",
            "....X....",
            ".........")),
    DOT(new Glyph(
            ".........",
            "...XXX...",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            ".XXXXXXX.",
            "...XXX...",
            ".........")),
    SUN(new Glyph(
            ".........",
            "....X....",
            "..X...X..",
            "...hXh...",
            ".X.XXX.X.",
            "...hXh...",
            "..X...X..",
            "....X....",
            ".........")),
    MOON(new Glyph(
            ".........",
            "...XXXX..",
            "..XXX....",
            ".XXX.....",
            ".XXX.....",
            ".XXX.....",
            "..XXX....",
            "...XXXX..",
            ".........")),
    PAUSE(new Glyph(
            ".........",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".........")),
    LIST(new Glyph(
            "XXXXXXXXX",
            "XXXXXXXXX",
            ".........",
            "XXXXXXXXX",
            "XXXXXXXXX",
            ".........",
            "XXXXXXXXX",
            "XXXXXXXXX",
            ".........")),
    EJECT(new Glyph(
            ".........",
            "....X....",
            "...XXX...",
            "..XXXXX..",
            ".XXXXXXX.",
            "XXXXXXXXX",
            ".........",
            "XXXXXXXXX",
            "XXXXXXXXX")),
    POWER(new Glyph(
            "....X....",
            ".XX.X.XX.",
            "XX..X..XX",
            "X...X...X",
            "X.......X",
            "X.......X",
            "XX.....XX",
            ".XX...XX.",
            "..XXXXX..")),
    SETTINGS(new Glyph(
            "...XXX...",
            ".X.XXX.X.",
            "..XXXXX..",
            "XXX...XXX",
            "XXX...XXX",
            "XXX...XXX",
            "..XXXXX..",
            ".X.XXX.X.",
            "...XXX...")),
    ARROW_UP(new Glyph(
            "....X....",
            "...XXX...",
            "..XXXXX..",
            ".XXXXXXX.",
            "...XXX...",
            "...XXX...",
            "...XXX...",
            "...XXX...",
            "...XXX...")),
    ARROW_DOWN(new Glyph(
            "...XXX...",
            "...XXX...",
            "...XXX...",
            "...XXX...",
            "...XXX...",
            ".XXXXXXX.",
            "..XXXXX..",
            "...XXX...",
            "....X....")),
    ARROW_LEFT(new Glyph(
            ".........",
            "...X.....",
            "..XX.....",
            ".XXXXXXXX",
            "XXXXXXXXX",
            ".XXXXXXXX",
            "..XX.....",
            "...X.....",
            ".........")),
    ARROW_RIGHT(new Glyph(
            ".........",
            ".....X...",
            ".....XX..",
            "XXXXXXXX.",
            "XXXXXXXXX",
            "XXXXXXXX.",
            ".....XX..",
            ".....X...",
            ".........")),
    VOLUME_DOWN(new Glyph(
            ".........",
            "....X....",
            "...XX....",
            "XXXXX.X..",
            "XXXXX.X..",
            "XXXXX.X..",
            "...XX....",
            "....X....",
            ".........")),
    VOLUME_UP(new Glyph(
            ".........",
            "....X....",
            "...XX...X",
            "XXXXX.X.X",
            "XXXXX.X.X",
            "XXXXX.X.X",
            "...XX...X",
            "....X....",
            ".........")),
    MUTE(new Glyph(
            ".........",
            "....X....",
            "...XX....",
            "XXXXX.X.X",
            "XXXXX..X.",
            "XXXXX.X.X",
            "...XX....",
            "....X....",
            ".........")),
    SKIP_END(new Glyph(
            ".X.....XX",
            ".XX....XX",
            ".XXX...XX",
            ".XXXX..XX",
            ".XXXXX.XX",
            ".XXXX..XX",
            ".XXX...XX",
            ".XX....XX",
            ".X.....XX")),
    SKIP_START(new Glyph(
            "XX.....X.",
            "XX....XX.",
            "XX...XXX.",
            "XX..XXXX.",
            "XX.XXXXX.",
            "XX..XXXX.",
            "XX...XXX.",
            "XX....XX.",
            "XX.....X.")),
    FAST_FORWARD(new Glyph(
            ".........",
            "X....X...",
            "XX...XX..",
            "XXX..XXX.",
            "XXXX.XXXX",
            "XXX..XXX.",
            "XX...XX..",
            "X....X...",
            ".........")),
    REWIND(new Glyph(
            ".........",
            "...X....X",
            "..XX...XX",
            ".XXX..XXX",
            "XXXX.XXXX",
            ".XXX..XXX",
            "..XX...XX",
            "...X....X",
            ".........")),
    SHARE(new Glyph(
            ".........",
            ".....X...",
            ".....XX..",
            "....XXXX.",
            "...XXXXXX",
            "..XXXXXX.",
            ".XX..XX..",
            ".X...X...",
            ".........")),
    /** Bars shortening toward an arrow: sort a list or a grid. */
    SORT(new Glyph(
            "XXXX..X..",
            "XXXX..X..",
            "......X..",
            "XXX...X..",
            "XXX...X..",
            "......X..",
            "XX..XXXXX",
            "XX...XXX.",
            "......X..")),
    /** {@link #LOCK} with its shackle open. */
    UNLOCK(new Glyph(
            "..XXXXX..",
            ".XX...XX.",
            ".XX...XX.",
            ".XX......",
            "XXXXXXXXX",
            "XXXXXXXXX",
            "XXXX.XXXX",
            "XXXX.XXXX",
            "XXXXXXXXX")),
    /** Copy or paste a layout. */
    CLIPBOARD(new Glyph(
            "...XXX...",
            "XXXX.XXXX",
            "X.XXXXX.X",
            "X.......X",
            "X.XXXXX.X",
            "X.......X",
            "X.XXX...X",
            "X.......X",
            "XXXXXXXXX")),
    /** Settings. */
    WRENCH(new Glyph(
            ".....X...",
            "....XX..X",
            "....XXXXX",
            "....XXXX.",
            "...XXX...",
            "..XXX....",
            ".XXX.....",
            "XXX......",
            "XX.......")),
    /** The default currency of a shop: a coin with its rim. */
    COIN(new Glyph(
            "..XXXXX..",
            ".XXXXXXX.",
            "XXhhhhhXX",
            "XXhXXXhXX",
            "XXhXXXhXX",
            "XXhXXXhXX",
            "XXhhhhhXX",
            ".XXXXXXX.",
            "..XXXXX..")),
    SEARCH(new Glyph(
            "..XXX....",
            ".X...X...",
            "X.....X..",
            "X.....X..",
            "X.....X..",
            ".X...X...",
            "..XXX.X..",
            "......XX.",
            ".......XX")),
    /** People: a team, a party, the players of a group. Drawn at 16x16 only, so {@link #glyph()} is 16x16 too. Incubating. */
    USERS(null),
    /** Several coins: a price list, a wallet, a payout. One coin is {@link #COIN}. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    COINS(null),
    /** Signal strength: four rising bars, for a status bar. Incubating. */
    SIGNAL(new Glyph(
            ".........",
            ".......XX",
            ".......XX",
            ".....XXXX",
            ".....XXXX",
            "...XXXXXX",
            "...XXXXXX",
            ".XXXXXXXX",
            ".XXXXXXXX")),
    /** A battery, empty. A level is drawn by {@link StatusBarComponent#meter}, not by this glyph. Incubating. */
    BATTERY(new Glyph(
            "...XXX...",
            ".XXXXXXX.",
            ".X.....X.",
            ".X.....X.",
            ".X.....X.",
            ".X.....X.",
            ".X.....X.",
            ".X.....X.",
            ".XXXXXXX.")),
    /** A command line: a window with a prompt. Incubating. */
    TERMINAL(new Glyph(
            "XXXXXXXXX",
            "XXXXXXXXX",
            "X.......X",
            "X.X.....X",
            "X..X....X",
            "X.X.....X",
            "X...XXX.X",
            "X.......X",
            "XXXXXXXXX")),
    /** A map pin: a place, a waypoint. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    PIN(null),
    /** An eye: visible, watch, show. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    EYE(null),
    /** A target: an aim, a goal, a quest objective. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    TARGET(null),
    /** A heart: health, life, hit points. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    HEART(null),
    /** A big sword: melee damage, a heavy weapon. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    SWORD_BIG(null),
    /** A smaller one-hand sword: melee damage by context, a light weapon. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    SWORD_ONE_HAND(null),
    /** A shield: defense, armor. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    SHIELD(null),
    /** A bow: ranged damage, shooting. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    BOW(null),
    /** A star: mana, rating, a favourite. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    STAR(null),
    /** A water drop: liquid, thirst, a rain or water element. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    DROP(null),
    /** A lightning bolt: energy, speed, a shock. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    BOLT(null),
    /** An arrow as a projectile: pierce damage, ammunition. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    ARROW_SHOT(null),
    /** A boot: movement speed, agility. Drawn at 16x16 only, like {@link #USERS}. Incubating. */
    BOOTS(null),
    /** A pencil: rename, edit a text. */
    PENCIL(new Glyph(
            "......XX.",
            ".....X.XX",
            "....X.XX.",
            "...X.XX..",
            "..X.XX...",
            ".X.XX....",
            "XXXX.....",
            "XXX......",
            ".........")),
    /** A floppy disk: save. */
    SAVE(new Glyph(
            "XXXXXXXX.",
            "X.X..X.X.",
            "X.X..X..X",
            "X.XXXX..X",
            "X.......X",
            "X.XXXXX.X",
            "X.X...X.X",
            "X.X...X.X",
            "XXXXXXXXX")),
    /** A film strip: a recording, a replay, a video. */
    FILM(new Glyph(
            "XXXXXXXXX",
            "X.X...X.X",
            "XXX...XXX",
            "X.X...X.X",
            "XXXXXXXXX",
            "X.X...X.X",
            "XXX...XXX",
            "X.X...X.X",
            "XXXXXXXXX"));

    private final Glyph glyph;
    private Glyph glyph16;

    Icon(Glyph glyph) {
        this.glyph = glyph;
    }

    public Glyph glyph() {
        return this.glyph != null ? this.glyph : glyph16();
    }

    /**
     * This icon drawn at 16x16, from nikoichu's pixel icons; {@link #glyph()} for the few with no 16x16 drawing
     * (CARET, DOT, LIST). Every theme draws it unless the theme went through {@link #withGlyphs9}.
     */
    @Incubating
    public Glyph glyph16() {
        Glyph g = this.glyph16;
        if (g == null) {
            g = IconGlyphs16.of(this);
            if (g == null) {
                g = this.glyph;
            }
            this.glyph16 = g;
        }
        return g;
    }

    /**
     * The 16x16 set is every theme's default; this gives a copy of {@code theme} in which the built-in icons the
     * theme does not already replace draw their {@link #glyph16()}, which only matters after {@link #withGlyphs9}.
     */
    @Incubating
    public static Theme withGlyphs16(Theme theme) {
        Theme out = theme;
        for (Icon icon : values()) {
            if (icon.hasGlyph16() && theme.icon(icon) == icon.glyph()) {
                out = out.withIcon(icon, icon.glyph16());
            }
        }
        return out;
    }

    /**
     * The opt-out: a copy of {@code theme} in which every built-in icon the theme does not already replace draws its
     * 9x9 {@link #glyph()} again, the set of minuit 2.x. Layouts do not move either way.
     */
    @Incubating
    public static Theme withGlyphs9(Theme theme) {
        Theme out = theme;
        for (Icon icon : values()) {
            if (icon.glyph != null && icon.hasGlyph16() && theme.icon(icon) == icon.glyph16()) {
                out = out.withIcon(icon, icon.glyph);
            }
        }
        return out;
    }

    /** Whether {@link #glyph16()} is a real 16x16 drawing rather than the small glyph. */
    @Incubating
    public boolean hasGlyph16() {
        return IconGlyphs16.of(this) != null;
    }
}
