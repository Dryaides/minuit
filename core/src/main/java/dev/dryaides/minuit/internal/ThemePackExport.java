package dev.dryaides.minuit.internal;

import com.google.gson.JsonObject;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ThemePackExport {

    public static final String NAMESPACE = "minuit_export";
    /**
     * Pack formats the pack declares. A game from 1.20.2 on rejects a range whose bottom is under 15 ("Multi-version
     * packs cannot support minimum version of less than 15"), and games before 1.20.2 read only {@code pack_format},
     * so 15 is the lowest value valid everywhere: 1.20.1 to the newest target list it as made for them, the
     * 1.16.5 to 1.19.2 ports still load it under the "made for a newer version" mark.
     */
    static final int MIN_FORMAT = 15;
    static final int MAX_FORMAT = 121;
    private static final Set<String> OPTIONAL = Set.of("link", "backdrop", "line", "mark");

    private ThemePackExport() {
    }

    public static String id(String name) {
        String id = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");
        return id.isEmpty() ? "theme" : id;
    }

    static String styleName(FrameStyle frame) {
        for (String name : FrameStyles.names()) {
            if (FrameStyles.byName(name) == FrameStyles.untitled(frame)) {
                return name;
            }
        }
        return null;
    }

    public static Map<String, String> files(String name, ThemeFamily family, ThemeFamily.Chroma chroma,
                                            ThemeChoice choice) {
        return files(name, family, chroma, choice, p -> p);
    }

    public static Map<String, String> files(String name, ThemeFamily family, ThemeFamily.Chroma chroma,
                                            ThemeChoice choice, java.util.function.UnaryOperator<Palette> extra) {
        String style = styleName(family.frame());
        if (style == null) {
            throw new IllegalArgumentException("family " + family.id() + " has no named style");
        }
        String id = id(name);
        ThemeChoice.Variant v = choice.variant();
        Palette light = v == ThemeChoice.Variant.DARK && chroma.dark() != null ? null : chroma.light();
        Palette dark = v == ThemeChoice.Variant.LIGHT && chroma.light() != null ? null : chroma.dark();
        JsonObject halves = new JsonObject();
        if (light != null) {
            halves.add("light", palette(extra.apply(Accent.apply(light, choice.accent()))));
        }
        if (dark != null) {
            halves.add("dark", palette(extra.apply(Accent.apply(dark, choice.accent()))));
        }
        JsonObject chromaFile = new JsonObject();
        chromaFile.addProperty("order", 0);
        chromaFile.add("variants", halves);
        JsonObject familyFile = new JsonObject();
        familyFile.addProperty("style", style);
        familyFile.addProperty("order", 5);
        if (family.frame().titleFont() != null) {
            familyFile.addProperty("titleFont", true);
        }
        com.google.gson.JsonArray chromas = new com.google.gson.JsonArray();
        chromas.add(id);
        familyFile.add("chromas", chromas);
        JsonObject lang = new JsonObject();
        lang.addProperty("minuit.family." + id, name);
        lang.addProperty("minuit.chroma." + id, name);

        Map<String, String> files = new LinkedHashMap<>();
        files.put("pack.mcmeta", mcmeta("minuit theme: " + name));
        String root = "assets/" + NAMESPACE + "/" + ThemeFiles.ROOT + "/";
        files.put(root + "chromas/" + id + ".json", chromaFile.toString());
        files.put(root + "themes/" + id + "/family.json", familyFile.toString());
        files.put("assets/" + NAMESPACE + "/lang/en_us.json", lang.toString());
        return files;
    }

    public static String mcmeta(String description) {
        return mcmeta(description, MIN_FORMAT);
    }

    /** Same, with the main {@code pack_format} given; it must stay inside the declared range. */
    static String mcmeta(String description, int packFormat) {
        JsonObject pack = new JsonObject();
        pack.addProperty("description", description);
        pack.addProperty("pack_format", packFormat);
        pack.addProperty("min_format", MIN_FORMAT);
        pack.addProperty("max_format", MAX_FORMAT);
        com.google.gson.JsonArray range = new com.google.gson.JsonArray();
        range.add(MIN_FORMAT);
        range.add(MAX_FORMAT);
        pack.add("supported_formats", range);
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        return root.toString();
    }

    private static JsonObject palette(Palette p) {
        JsonObject out = new JsonObject();
        for (RecordComponent role : Palette.class.getRecordComponents()) {
            int value;
            try {
                value = (int) role.getAccessor().invoke(p);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            if (value == 0 && OPTIONAL.contains(role.getName())) {
                continue;
            }
            out.addProperty(role.getName(), String.format(Locale.ROOT, "#%08X", value));
        }
        return out;
    }

    public static Path write(Path resourcepacks, String name, ThemeFamily family, ThemeFamily.Chroma chroma,
                             ThemeChoice choice) throws IOException {
        return write(resourcepacks, name, family, chroma, choice, p -> p);
    }

    public static Path write(Path resourcepacks, String name, ThemeFamily family, ThemeFamily.Chroma chroma,
                             ThemeChoice choice, ColorProfiles colors) throws IOException {
        return write(resourcepacks, name, family, chroma, choice,
                p -> ColorProfiles.apply(p, colors.globalEntries(Accent.dark(p))));
    }

    private static Path write(Path resourcepacks, String name, ThemeFamily family, ThemeFamily.Chroma chroma,
                              ThemeChoice choice, java.util.function.UnaryOperator<Palette> extra) throws IOException {
        Map<String, String> files = files(name, family, chroma, choice, extra);
        Files.createDirectories(resourcepacks);
        Path zip = resourcepacks.resolve("minuit-" + id(name) + ".zip");
        try (OutputStream raw = Files.newOutputStream(zip); ZipOutputStream out = new ZipOutputStream(raw)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                out.putNextEntry(new ZipEntry(file.getKey()));
                out.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return zip;
    }
}
