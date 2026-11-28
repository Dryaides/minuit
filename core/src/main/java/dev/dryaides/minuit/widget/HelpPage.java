package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.internal.GameFacts;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.MinuitVersion;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A ready-made "Help and support" tab for a mod's settings page: the links the mod gives (donate, Discord, wiki,
 * bug reports), a "Copy debug info" button that puts the game, loader, minuit and mod versions and the settings the
 * player changed from their defaults on the clipboard, and a version line. A link left out shows no row.
 *
 * <pre>{@code
 * new HelpPage("My Mod", "1.4.0")
 *         .link(HelpPage.Link.DISCORD, "https://discord.gg/...")
 *         .link(HelpPage.Link.BUG_REPORT, "https://github.com/me/mymod/issues")
 *         .changed(myConfig.changedFromDefaults())
 *         .addTo(page, words);
 * }</pre>
 */
@Incubating
public final class HelpPage {

    /** The links a help page can show, in the order it shows them. */
    public enum Link {
        DONATE, DISCORD, WIKI, BUG_REPORT
    }

    private final String modName;
    private final String version;
    private final Map<Link, String> links = new EnumMap<>(Link.class);
    private java.util.function.Supplier<Map<String, String>> changed = Map::of;

    public HelpPage(String modName, String version) {
        this.modName = modName;
        this.version = version;
    }

    /** Shows {@code link}'s row, opening {@code url}; a null or blank url shows none. */
    public HelpPage link(Link link, String url) {
        if (url != null && !url.isBlank()) {
            this.links.put(link, url);
        }
        return this;
    }

    /** The settings that differ from their defaults, name to value, listed in the debug info. */
    public HelpPage changed(Map<String, String> settings) {
        Map<String, String> copy = new LinkedHashMap<>(settings);
        return changed(() -> copy);
    }

    /** As {@link #changed(Map)}, read each time "Copy debug info" is pressed, so a switch flipped on the page shows. */
    public HelpPage changed(java.util.function.Supplier<Map<String, String>> settings) {
        this.changed = settings;
        return this;
    }

    /** The text "Copy debug info" puts on the clipboard: versions, then the changed settings. */
    public String debugInfo() {
        StringBuilder b = new StringBuilder();
        b.append(this.modName).append(' ').append(this.version).append('\n');
        b.append("Minecraft ").append(GameFacts.game()).append('\n');
        b.append(GameFacts.loader()).append('\n');
        if (!"minuit".equals(this.modName)) {
            b.append("minuit ").append(MinuitVersion.VERSION).append('\n');
        }
        Map<String, String> changed = this.changed.get();
        if (changed.isEmpty()) {
            b.append("Changed settings: none\n");
        } else {
            b.append("Changed settings:\n");
            changed.forEach((k, v) -> b.append("  ").append(k).append(" = ").append(v).append('\n'));
        }
        return b.toString();
    }

    /** Adds the tab "Help and support" to {@code page}, after its other tabs. */
    public SettingsPanel addTo(SettingsPanel page, Words words) {
        page.tab("help", words.get("minuit.help.tab"));
        String open = words.get("minuit.help.open");
        this.links.forEach((link, url) -> {
            String name = link.name().toLowerCase(Locale.ROOT);
            page.action(words.get("minuit.help." + name), words.get("minuit.help." + name + "_tip"), open,
                    () -> HostState.links().open(url));
        });
        page.action(words.get("minuit.help.debug"), words.get("minuit.help.debug_tip"), words.get("minuit.help.copy"),
                () -> TextFieldComponent.clipboard().set(debugInfo()));
        page.status(words.get("minuit.help.version"), "", () -> this.modName + " " + this.version);
        return page;
    }
}
