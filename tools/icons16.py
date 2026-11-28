"""Turns nikoichu "1-bit Pixel Icons" sprites (16x16, CC0) into minuit Glyph rows, one per built-in Icon.

The sprites are already pixel art at 16 texels: nothing is resampled. The white fill becomes 'X' (the ink);
transparent pixels and the black outline become '.', so the inner lines show as gaps in the ink
(the white part alone reads better than with the outline).

    python -I tools/icons16.py <Sprites dir> <out Java file> [<preview png>]

Writes the Java class IconGlyphs16 and, with Pillow, a preview sheet (x4, light and dark).
"""
import sys
from pathlib import Path

# Icon name -> nikoichu sprite file (without .png). Names absent here keep their 9x9 glyph only.
MAP = {
    "MIC": "Media_Microphone_Voice_Audio_Recording",
    "CLOSE": "Software_Signs_Maths_Multiplication_X_Crossout_Checkmark_Cancel",
    "BACK": "Arrows_Go_Back_Return_Previous",
    "CHECK": "Software_Signs_Checkmark_Checkbox_Ticked_Todo",
    "WARN": "Software_Warning_Sign_Triangle_Exclaimation_Mark_Error",
    "NEXT": "Arrows_Media_Controls_Play_Triangle",
    "LOCK": "Tools_Crafting_Padlock_Locked",
    "PLUS": "Software_Signs_Maths_Plus_Addition_Bonus_Add_New",
    "TRASH": "Software_Trashcan_Garbage_Bin_Rubbish_Delete_Erase_1",
    "REFRESH": "Arrows_Reload_Refresh_Rotate_Clockwise",
    "REFRESH_ALT": "Arrows_Reload_Refresh_Rotate_Counterclockwise",
    "SHUFFLE": "Arrows_Media_Controls_Swap_Shuffle",
    "PLAY": "Arrows_Media_Controls_Play_Triangle",
    "STOP": "Arrows_Media_Controls_Stop",
    "EAR": "Media_Audio_Ear_Hearing_Volume_2_Medium",
    "SPEAKER": "Media_Audio_Sound_Volume_2",
    "CHIP": "Software_Hardware_CPU_Processor_Computing",
    "GLOBE": "Software_Planet_Geography_Localization_Global_Language_Translation_1",
    "BUG": "Software_Bug_Insect_Cockroach_Error_Report",
    "FLAME": "Weather_Wildfire_Flame_Element_Hot_Burn",
    "DOWNLOAD": "Software_Internet_Download_Save_to_Disk",
    "PALETTE": "Tools_Crafting_Graphic_Design_Paint_Color_Palette",
    "FOLDER": "Software_File_Folder_Directory_Explorer",
    "EXIT": "Software_Exit_Quit_Doorway_Button",
    "SUN": "Weather_Sun_Holy_Light_Rays_Summer_Season",
    "MOON": "Weather_Moon_Night_Crescent_Darkness_Mode_Twilight_Big",
    "PAUSE": "Arrows_Media_Controls_Pause",
    "EJECT": "Arrows_Media_Controls_Upload_Up",
    "POWER": "Arrows_Power_Button_Switch_Turn_On_Off",
    "SETTINGS": "Software_Options_Settings_Cogwheel_Gear_Mechanics",
    "ARROW_UP": "Arrows_Up_North",
    "ARROW_DOWN": "Arrows_Down_South",
    "ARROW_LEFT": "Arrows_Left_West",
    "ARROW_RIGHT": "Arrows_Right_East",
    "VOLUME_DOWN": "Media_Audio_Sound_Volume_Minus_Decrease",
    "VOLUME_UP": "Media_Audio_Sound_Volume_Plus_Increase",
    "MUTE": "Media_Audio_Sound_Volume_X_Disabled",
    "SKIP_END": "Arrows_Media_Controls_Next",
    "SKIP_START": "Arrows_Media_Controls_Previous",
    "FAST_FORWARD": "Arrows_Media_Controls_Fast_Forward",
    "REWIND": "Arrows_Media_Controls_Rewind",
    "SHARE": "Software_Share_Button_Social_Media_Send_Connection_1",
    "SORT": "Software_Filter_Sort_Funnel",
    "UNLOCK": "Tools_Crafting_Padlock_Unlocked_1",
    "CLIPBOARD": "Software_Clipbaord_List_File_Copy_Paste",
    "WRENCH": "Tools_Crafting_Wrench",
    "COIN": "RPG_Coin_Gold_Currency_Money_GP_One",
    "SEARCH": "Software_Magnifier_Zoom_Looking_Magnifying_Glass",
    "USERS": "Travel_Person_People_Two",
    "COINS": "RPG_Coins_Gold_Currency_Money_GP_2",
    "SIGNAL": "Software_Mobile_Carrier_Signal_4_Full",
    "BATTERY": "Software_Battery_Power_Level_0_Empty",
    "TERMINAL": "Software_Terminal_Window_CMD_Command_Line_Development_Code_Programming",
    "PIN": "Map_Markers_Location_Pin_Big",
    "EYE": "Media_Eyeball_Vision_Shown",
    "TARGET": "RPG_Stat_Accuracy_Ranged_Target",
    "HEART": "RPG_Stat_HP_Health_Heart_Small",
    "SWORD_BIG": "RPG_Item_Weapon_Sword_Attack_Melee_Slashing_Damage",
    "SWORD_ONE_HAND": "RPG_Item_Weapon_Shortsword_Melee",
    "SHIELD": "RPG_Item_Stat_Shield_Defense_Armor",
    "BOW": "RPG_Item_Weapon_Bow_Ranged_Shooting",
    "STAR": "RPG_Stat_MP_Mana_Star_Small",
    "DROP": "Weather_Water_Droplet_Liquid_Rain_Element_Small",
    "BOLT": "Software_Power_Electricity_Battery_Thunder_Lightning_Bolt_Zap",
    "ARROW_SHOT": "RPG_Item_Weapon_Arrow_Ranged_Pierce_Damage",
    "BOOTS": "RPG_Stat_Dexterity_Agility_Boots_Movement_Speed_Small",
}

# Glyphs drawn as the left-right mirror of another one: icon name -> source icon name.
# NEXT and PREV are the triangle alone, as their 9 px drawing; the pack's bar-and-triangle
# "Right_Next" / "Left_Previous" sprites are not used: the media skip marks are SKIP_END and SKIP_START.
MIRRORS = {"PREV": "NEXT"}

# Rows redrawn by hand after reading the sprite: icon name -> {row index: row}.
# COIN: the pack's coin carries a "1"; a plain bar is drawn in its place.
EDITS = {
    "COIN": {7: "...X.XX..XX.X...", 9: "...X.XX..XX.X..."},
}

# Hand-drawn glyphs that belong to no Icon: constant name -> (doc, rows). Written into IconGlyphs16 as
# package-private constants and exposed as Glyph constants. FLIGHT_PATH: candidate C,
# the flight path marker (ring, three-pixel cross) and its retrograde twin (the same with an X inside the ring).
HAND = {
    "FLIGHT_PATH": ("The flight path marker: a ring with a stub left, right and up.", [
        "................", "................", ".......X........", ".......X........",
        "......XXX.......", ".....X...X......", "....X.....X.....", "..XXX.....XXX...",
        "....X.....X.....", ".....X...X......", "......XXX.......", "................",
        "................", "................", "................", "................"]),
    "FLIGHT_PATH_RETRO": ("The retrograde marker: {@link #FLIGHT_PATH} with an X inside the ring.", [
        "................", "................", ".......X........", ".......X........",
        "......XXX.......", ".....X...X......", "....X.X.X.X.....", "..XXX..X..XXX...",
        "....X.X.X.X.....", ".....X...X......", "......XXX.......", "................",
        "................", "................", "................", "................"]),
}


def read_rows(png, Image):
    im = Image.open(png).convert("RGBA")
    if im.size != (16, 16):
        raise ValueError(f"{png.name}: {im.size}, not 16x16")
    rows = []
    for y in range(16):
        line = []
        for x in range(16):
            r, g, b, a = im.getpixel((x, y))
            if a < 128:
                line.append(".")
            elif r + g + b > 384:
                line.append("X")
            else:
                line.append(".")
        rows.append("".join(line))
    return rows


def java(glyphs):
    out = [
        "package dev.dryaides.minuit.draw;",
        "",
        "/**",
        " * The 16x16 drawings of the built-in icons, from nikoichu's \"1-bit Pixel Icons\" (CC0,",
        " * https://nikoichu.itch.io/pixel-icons): the white fill is the ink, the black outline is left out.",
        " * Generated by tools/icons16.py; edit the mapping there, not this file.",
        " */",
        "final class IconGlyphs16 {",
        "",
        "    private IconGlyphs16() {",
        "    }",
        "",
    ]
    for name, (doc, rows) in HAND.items():
        out.append(f"    /** {doc} */")
        out.append(f"    static final Glyph {name} = new Glyph(")
        for i, row in enumerate(rows):
            end = ");" if i == len(rows) - 1 else ","
            out.append(f'            "{row}"{end}')
        out.append("")
    out += [
        "    /** The 16x16 glyph of {@code icon}, or null when the pack has no drawing for it. */",
        "    static Glyph of(Icon icon) {",
        "        return switch (icon) {",
    ]
    for name, rows in glyphs.items():
        out.append(f"            case {name} -> new Glyph(")
        for i, row in enumerate(rows):
            end = ");" if i == len(rows) - 1 else ","
            out.append(f'                    "{row}"{end}')
    out.append("            default -> null;")
    out.append("        };")
    out.append("    }")
    out.append("}")
    return "\n".join(out) + "\n"


def preview(glyphs, path, Image, ImageDraw):
    z, cell = 4, 16 * 4 + 12
    cols = 9
    n = len(glyphs)
    rowsn = (n + cols - 1) // cols
    themes = [((236, 236, 236), (40, 40, 40)), ((32, 33, 40), (240, 240, 240))]
    sheet = Image.new("RGB", (cols * cell * 2 + 8, rowsn * (cell + 12)), (128, 128, 128))
    dr = ImageDraw.Draw(sheet)
    for t, (bg, ink) in enumerate(themes):
        ox = t * (cols * cell + 8)
        dr.rectangle([ox, 0, ox + cols * cell - 1, sheet.size[1]], fill=bg)
        for i, (name, rows) in enumerate(glyphs.items()):
            cx, cy = ox + (i % cols) * cell + 6, (i // cols) * (cell + 12) + 4
            for y, row in enumerate(rows):
                for x, ch in enumerate(row):
                    if ch == ".":
                        continue
                    a = 1.0 if ch == "X" else 0.5
                    c = tuple(round(bg[k] + (ink[k] - bg[k]) * a) for k in range(3))
                    dr.rectangle([cx + x * z, cy + y * z, cx + x * z + z - 1, cy + y * z + z - 1], fill=c)
            dr.text((cx, cy + 16 * z + 1), name[:11], fill=ink)
    sheet.save(path)


def main():
    from PIL import Image, ImageDraw
    sprites, out = Path(sys.argv[1]), Path(sys.argv[2])
    glyphs, missing = {}, []
    for name, sprite in MAP.items():
        png = sprites / (sprite + ".png")
        if not png.is_file():
            missing.append(f"{name}: {sprite}.png not found")
            continue
        rows = read_rows(png, Image)
        for index, row in EDITS.get(name, {}).items():
            rows[index] = row
        glyphs[name] = rows
    for name, source in MIRRORS.items():
        if source in glyphs:
            glyphs = {**{n: r for n, r in glyphs.items() if n != name}, name: [row[::-1] for row in glyphs[source]]}
    glyphs = {n: glyphs[n] for n in [*MAP, *MIRRORS] if n in glyphs}
    out.write_text(java(glyphs), encoding="utf-8", newline="\n")
    if len(sys.argv) > 3:
        preview(glyphs, sys.argv[3], Image, ImageDraw)
    print(f"{len(glyphs)} glyphs written to {out}")
    for m in missing:
        print("missing", m)


if __name__ == "__main__":
    main()
