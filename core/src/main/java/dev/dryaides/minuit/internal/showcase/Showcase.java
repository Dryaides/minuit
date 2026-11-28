package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;

import java.util.ArrayList;
import java.util.List;

public final class Showcase {

    public static final String SITE = "https://minuit.dryaides.com/";

    public enum Category {
        HOME(AtlasIcon.whole("minuit:textures/gui/logo.png", 16)),
        INPUT(Icon.WRENCH),
        CHOICE(Icon.CHECK),
        DATA(Icon.SORT),
        MEDIA(Icon.PLAY),
        LAYOUT(Icon.FOLDER),
        OVERLAYS(Icon.CLIPBOARD),
        MINECRAFT(ItemView.of("minecraft:diamond"));

        private final Icon icon;
        private final IconArt art;

        Category(Icon icon) {
            this.icon = icon;
            this.art = null;
        }

        Category(IconArt art) {
            this.icon = null;
            this.art = art;
        }

        public Icon icon() {
            return this.icon;
        }

        public IconArt art() {
            return this.art;
        }

        public String nameKey() {
            return "minuit.demo.category." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Entry(String id, Category category, String name, String className, String sentence) {

        public String url() {
            return SITE + "components/" + this.id.substring(0, this.id.indexOf('/')) + ".html";
        }
    }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("button/roles", Category.INPUT, "Button", "ButtonComponent",
                    "Runs an action on a click."),
            new Entry("textfield/states", Category.INPUT, "Text field", "TextFieldComponent",
                    "One line of typed text."),
            new Entry("slider/values", Category.INPUT, "Slider", "SliderComponent",
                    "Picks a number in a range."),
            new Entry("button/fill", Category.INPUT, "Button states", "ButtonComponent",
                    "Shows a running job."),
            new Entry("colorpicker/alpha", Category.INPUT, "Colour picker", "ColorPickerComponent",
                    "Picks a colour."),
            new Entry("toggle/states", Category.CHOICE, "Toggle", "ToggleComponent",
                    "Turns a setting on or off."),
            new Entry("multistop/states", Category.CHOICE, "Multi-stop toggle", "MultiStopToggleComponent",
                    "Picks one of a few stops."),
            new Entry("toggle-group/rows", Category.CHOICE, "Toggle group", "ToggleGroupComponent",
                    "Linked toggle buttons."),
            new Entry("dropdown/open", Category.CHOICE, "Dropdown", "DropdownComponent",
                    "Picks one in a list."),
            new Entry("tabs/rows", Category.CHOICE, "Tabs", "TabsComponent",
                    "Switches between pages."),
            new Entry("radial/wheel", Category.CHOICE, "Radial menu", "RadialComponent",
                    "A wheel of actions."),
            new Entry("list/rows", Category.DATA, "List", "ListComponent",
                    "A scrolling list of rows."),
            new Entry("grid/cards", Category.DATA, "Grid", "GridComponent",
                    "Cards in columns."),
            new Entry("progress/states", Category.DATA, "Progress bar", "ProgressComponent",
                    "How far a task has gone."),
            new Entry("meter/levels", Category.DATA, "Level meter", "MeterComponent",
                    "A live level, here a voice."),
            new Entry("empty/states", Category.DATA, "Empty state", "EmptyStateComponent",
                    "Fills an empty list."),
            new Entry("spinner/ring", Category.DATA, "Spinner", "SpinnerComponent",
                    "Says something is loading."),
            new Entry("reel/cards", Category.MEDIA, "Reel", "ReelComponent",
                    "Spins and lands on a card."),
            new Entry("richtext/codes", Category.MEDIA, "Formatted text", "RichTextComponent",
                    "Text with colour codes."),
            new Entry("panel/sections", Category.LAYOUT, "Panel", "PanelComponent",
                    "The frame of a screen."),
            new Entry("section/open-shut", Category.LAYOUT, "Section", "SectionComponent",
                    "A part that folds shut."),
            new Entry("scroll/rows", Category.LAYOUT, "Scroll box", "ScrollComponent",
                    "Scrolls widgets inside a box."),
            new Entry("window/tools", Category.LAYOUT, "Window", "WindowComponent",
                    "A panel that moves."),
            new Entry("fullscreen/framed", Category.LAYOUT, "Full screen, framed", "SettingsPanel",
                    "A settings page, framed."),
            new Entry("fullscreen/edge", Category.LAYOUT, "Full screen, edges", "SettingsPanel",
                    "A page edge to edge."),
            new Entry("fullscreen/bars", Category.LAYOUT, "Full screen, bars", "FullScreenPanel",
                    "A header and a hint bar."),
            new Entry("button/tooltip", Category.OVERLAYS, "Tooltip", "BaseComponent",
                    "A note under the pointer."),
            new Entry("overlays/menus", Category.OVERLAYS, "Menus", "ContextMenuComponent",
                    "A menubar, a breadcrumb and two context menus; right click the card too."),
            new Entry("toast/stack", Category.OVERLAYS, "Toast", "ToastComponent",
                    "A short message card."),
            new Entry("toast/real", Category.OVERLAYS, "Real toast", "Toasts",
                    "A toast sent through the game."),
            new Entry("slots/display", Category.MINECRAFT, "Slots", "SlotGridComponent",
                    "Item slots like a chest."),
            new Entry("slots/hud", Category.MINECRAFT, "Hotbar", "HotbarComponent",
                    "The hotbar and the inventory."),
            new Entry("itempicker/search", Category.MINECRAFT, "Item picker", "ItemPickerComponent",
                    "Picks an item of the game."),
            new Entry("entity/turn", Category.MINECRAFT, "Entity preview", "EntityPreviewComponent",
                    "A mob shown in 3D."),
            new Entry("entity/ids", Category.MINECRAFT, "Item ids", "ItemView",
                    "Item icons from flattened ids."),
            new Entry("playerlist/tab", Category.MINECRAFT, "Player list", "PlayerListPart",
                    "Players and their ping."),
            new Entry("keybind/states", Category.MINECRAFT, "Key binding", "KeybindFieldComponent",
                    "Sets a key binding."),
            new Entry("worldtag/near", Category.MINECRAFT, "World tags", "WorldTag",
                    "A widget on a block."),
            new Entry("button/confirm", Category.INPUT, "Confirm and shortcut", "ButtonComponent",
                    "A second click deletes; a key cap names the key."),
            new Entry("editablelabel/name", Category.INPUT, "Editable label", "EditableLabelComponent",
                    "Text that turns into a field on a click."),
            new Entry("labeledbuttonrow/rows", Category.INPUT, "Labelled buttons", "LabeledButtonRowComponent",
                    "A label and a row of buttons."),
            new Entry("toggle/caption", Category.CHOICE, "Toggle caption", "ToggleComponent",
                    "A toggle with a line under it."),
            new Entry("checklist/quest", Category.DATA, "Checklist", "ChecklistComponent",
                    "Quest goals, ticked as they are met."),
            new Entry("attitude/horizon", Category.DATA, "Horizon", "AttitudeComponent",
                    "Pitch and roll, for a flying machine."),
            new Entry("unitframe/party", Category.DATA, "Party frames", "UnitFrameComponent",
                    "A player's head, name and bars."),
            new Entry("dialogue/answers", Category.MEDIA, "Dialogue", "DialogueComponent",
                    "An NPC talks; the player answers."),
            new Entry("scene3d/globe", Category.MEDIA, "Globe", "Scene3DComponent",
                    "A lit planet; a click picks a place."),
            new Entry("tipcard/perks", Category.OVERLAYS, "Tip card", "TipCardComponent",
                    "A tooltip drawn in place, as a card."),
            new Entry("tipcard/recipe", Category.OVERLAYS, "Recipe tip", "RecipeComponent",
                    "A crafting recipe inside an item's tooltip."),
            new Entry("notice/variants", Category.OVERLAYS, "Notice", "NoticeComponent",
                    "One line of feedback that fades."),
            new Entry("rewardstrip/daily", Category.MINECRAFT, "Reward strip", "RewardStripComponent",
                    "What a reward gives, in one line."),
            new Entry("settings/sections", Category.LAYOUT, "Settings sections", "SettingsPanel",
                    "One page in sections; the rail jumps to each."),
            new Entry("settings/rows", Category.LAYOUT, "Settings rows", "SettingsPanel",
                    "One line, stacked, spanning and greyed rows, and a description that grows."),
            new Entry("pages/stack", Category.LAYOUT, "Page stack", "PageStackComponent",
                    "Pages with back and home, like a phone."),
            new Entry("settingstemplate/small", Category.LAYOUT, "Settings template, small", "SettingsTemplate",
                    "A mod's whole settings screen from six rows."),
            new Entry("settingstemplate/big", Category.LAYOUT, "Settings template, big", "SettingsTemplate",
                    "Forty settings in five sections, with a rail and a search."),
            new Entry("progress/segments", Category.DATA, "Segmented bar", "ProgressComponent",
                    "A bar cut into steps."),
            new Entry("button/cooldown", Category.INPUT, "Button cooldown", "ButtonComponent",
                    "A button that recharges."),
            new Entry("hud/panel", Category.MINECRAFT, "HUD panel", "HudPanel",
                    "A titled box on the HUD, with a tinted frame."),
            new Entry("tooltip/kit", Category.OVERLAYS, "Tooltip kit", "Tip",
                    "Stats, prices, a picture, a long form under Shift."),
            new Entry("effects/lift", Category.INPUT, "Hover lift", "Effects",
                    "A widget rises under the pointer."),
            new Entry("effects/cells", Category.INPUT, "Cell effects", "Effects",
                    "Grid cells and list rows react; a label fades."),
            new Entry("effects/fade", Category.INPUT, "Fade compare", "Effects",
                    "A note and a popup fade in and out at 90, 150 and 300 ms, all from one click."),
            new Entry("effects/more", Category.INPUT, "More effects", "Effects",
                    "Outline, glow, grow on hover; shake, pulse and a glow fired by a click."),
            new Entry("textstyle/paragraphs", Category.MEDIA, "Text style", "TextStyle",
                    "Justified, centred, cut after a few lines."),
            new Entry("particles/ambient", Category.MEDIA, "Ambient particles", "FloatingParticlesComponent",
                    "Sparkles and hearts that keep coming."),
            new Entry("stepper/clamp", Category.INPUT, "Stepper bounds", "StepperComponent",
                    "A stepper at its maximum of 5; the buttons set 99 and -7 and it keeps 5 and 0."),
            new Entry("rangeslider/clamp", Category.INPUT, "Range bounds", "RangeSliderComponent",
                    "Drag a thumb past the other or the end; the button sets -50 to 500 and it keeps 0 to 100."),
            new Entry("effects/appear", Category.INPUT, "Appear effect", "Effects",
                    "Hide and show a note; it fades back in once per showing."),
            new Entry("hud/counter", Category.MINECRAFT, "HUD counter", "HudCounter",
                    "An item and a count out of a maximum; a button adds one."),
            new Entry("settings/file", Category.LAYOUT, "Settings file", "SettingsFile",
                    "Saves three settings to config/minuit-showcase.json and reads them back."),
            new Entry("questbook/tabs", Category.DATA, "Quest book", "QuestBookComponent",
                    "Status tabs, a list and a long quest page that scrolls."),
            new Entry("justreplay/list", Category.MEDIA, "Replay list", "ListComponent",
                    "Just Replay's list of recordings, built from components."),
            new Entry("justreplay/empty", Category.MEDIA, "Replay list, empty", "EmptyStateComponent",
                    "The same list with no recording yet."),
            new Entry("justreplay/buttons", Category.MEDIA, "Pause-menu buttons", "ButtonComponent",
                    "Record and save buttons over the blurred world."));

    static final List<String[]> HOME = List.of(
            new String[]{"home/settings", "toggle/states"}, new String[]{"home/notifications", "toggle/states"},
            new String[]{"home/confirm", "button/roles"}, new String[]{"home/create", "textfield/states"},
            new String[]{"home/team", "dropdown/open"}, new String[]{"home/tabs", "tabs/rows"},
            new String[]{"home/stepper", null}, new String[]{"home/view", "toggle-group/rows"},
            new String[]{"home/progress", "progress/states"}, new String[]{"home/vote", "reel/cards"},
            new String[]{"home/color", "colorpicker/alpha"}, new String[]{"home/radial", "radial/wheel"},
            new String[]{"home/window", "window/tools"});

    private Showcase() {
    }

    public static List<Entry> of(Category category) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ENTRIES) {
            if (e.category() == category) {
                out.add(e);
            }
        }
        return out;
    }

    public static Entry entry(String id) {
        for (Entry e : ENTRIES) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }
}
