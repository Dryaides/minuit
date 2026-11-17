package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.GameHotbarStyle;

import java.util.EnumMap;
import java.util.Map;

/**
 * Everything that makes a screen look like one mod and not another: colours by role, the shapes
 * of the frame, and any icon the mod draws itself instead of the kit's glyph.
 *
 * @param id    the name a screen is opened with, e.g. {@code "mymod"}
 * @param icons replacements for the default glyphs, may be empty
 */
public record Theme(String id, Palette palette, FrameStyle frame, Map<Icon, IconArt> icons) {

    public Theme {
        icons = icons.isEmpty() ? Map.of() : Map.copyOf(icons);
    }

    public Theme(String id, Palette palette, FrameStyle frame) {
        this(id, palette, frame, Map.of());
    }

    public IconArt icon(Icon icon) {
        IconArt custom = this.icons.get(icon);
        return custom != null ? custom : icon.glyph();
    }

    /** A copy of this theme under another id, for a mod that keeps a preset as is. */
    public Theme as(String newId) {
        return new Theme(newId, this.palette, this.frame, this.icons);
    }

    /** A copy with one icon drawn from the mod's own art. */
    public Theme withIcon(Icon icon, IconArt art) {
        Map<Icon, IconArt> copy = new EnumMap<>(Icon.class);
        copy.putAll(this.icons);
        copy.put(icon, art);
        return new Theme(this.id, this.palette, this.frame, copy);
    }

    /**
     * A copy whose HUD hotbar, held-slot frame and inventory slots are the game's own art, so a resource pack
     * restyles them (1.20.2 and later by sprite id, earlier by the regions of widgets.png and the inventory
     * texture), and everything else stays this theme's.
     */
    @Incubating
    public Theme withGameHotbar() {
        return new Theme(this.id, this.palette, new GameHotbarStyle(this.frame), this.icons);
    }

    /**
     * A copy whose frame parts wear the skin's pictures wherever the skin has one, and this theme's look elsewhere.
     * {@link BaseComponent#skin(Skin)} does the same for one widget.
     */
    @Incubating
    public Theme withSkin(Skin skin) {
        return skin == null ? this : new Theme(this.id, this.palette, new SkinStyle(this.frame, skin, null), this.icons);
    }

    /**
     * A copy for a full-screen face: panel, header, section and panel edge drawn as one layer at {@code opacity}
     * (0 to 1) so the game shows through, and TEXT, TEXT_SOFT and TEXT_FAINT moved toward 4.5:1, 4.5:1 and 3:1, as
     * close as the face allows, over that face on a black backdrop or a white one under the default full-screen dim (75 % black). A
     * glass theme, or an opacity of 1, comes back as it is.
     */
    @Incubating
    public Theme withFace(float opacity) {
        return withFace(opacity, ClientConfigFile.Settings.FULL_SCREEN_DIM_DEFAULT);
    }

    /** {@link #withFace(float)} with the inks set for a white backdrop under {@code dimPercent} of black. */
    @Incubating
    public Theme withFace(float opacity, int dimPercent) {
        if (opacity >= 1F || this.frame instanceof GlassFrame || GlassPalette.isGlass(this.palette)) {
            return this;
        }
        return new Theme(this.id, FaceStyle.palette(this.palette, this.frame, opacity, dimPercent), new FaceStyle(this.frame, opacity),
                this.icons);
    }
}
