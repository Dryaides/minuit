package dev.dryaides.minuitrange;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.neoforged.neoforgespi.ILaunchContext;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFileCandidateLocator;
import net.neoforged.neoforgespi.locating.IncompatibleFileReporting;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;

/** Offers FML only the nested minuit jar built for the running game (META-INF/minuit-range/<mc>.jar), plus
 *  META-INF/minuit-range/common.jar when the carrier splits shared classes out. */
public final class RangeLocator implements IModFileCandidateLocator {
    private static final String DIR = "META-INF/minuit-range/";

    @Override
    public void findCandidates(ILaunchContext context, IDiscoveryPipeline pipeline) {
        String mc = gameVersion(context);
        Path mods = gameDir(context).resolve("mods");
        Path cache = gameDir(context).resolve(".minuit-range");
        try (DirectoryStream<Path> jars = Files.newDirectoryStream(mods, "*.jar")) {
            for (Path jar : jars) {
                try (ZipFile zip = new ZipFile(jar.toFile())) {
                    if (zip.getEntry(DIR + "common.jar") == null && !hasAny(zip)) continue;
                    if (zip.getEntry(DIR + "merged") != null) {
                        Path out = merged(jar, zip, mc, cache);
                        if (out != null) pipeline.addPath(out, ModFileDiscoveryAttributes.DEFAULT, IncompatibleFileReporting.ERROR);
                        continue;
                    }
                    String best = null;
                    for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
                        String n = e.nextElement().getName();
                        if (!n.startsWith(DIR) || !n.endsWith(".jar") || n.equals(DIR + "common.jar")) continue;
                        String v = n.substring(DIR.length(), n.length() - 4);
                        if ((mc.equals(v) || mc.startsWith(v + ".")) && (best == null || v.length() > best.length())) best = v;
                    }
                    System.out.println("[minuit-range] game " + mc + ", carrier " + jar.getFileName() + ", picked " + best);
                    if (best == null) continue;
                    List<String> pick = new ArrayList<>();
                    pick.add(best + ".jar");
                    if (zip.getEntry(DIR + "common.jar") != null) pick.add("common.jar");
                    Files.createDirectories(cache);
                    for (String p : pick) {
                        Path out = cache.resolve(p);
                        try (InputStream in = zip.getInputStream(zip.getEntry(DIR + p))) {
                            Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                        }
                        pipeline.addPath(out, ModFileDiscoveryAttributes.DEFAULT, IncompatibleFileReporting.ERROR);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("minuit-range: " + e, e);
        }
    }

    /** Merged carrier: DIR/shared/** once, DIR/v/<mc>/** per game version (port classes, mods.toml, manifest).
     *  Writes one jar = shared + that version's entries (version wins), cached by the carrier's SHA-256. */
    private static Path merged(Path jar, ZipFile zip, String mc, Path cache) throws IOException {
        long t0 = System.nanoTime();
        String best = null;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements() && best == null; ) {
            String n = e.nextElement().getName();
            if (!n.startsWith(DIR + "v/")) continue;
            String v = n.substring(DIR.length() + 2, n.indexOf('/', DIR.length() + 2));
            if (mc.equals(v) || accepts(zip, v).contains(mc)) best = v;
        }
        if (best == null) {
            System.out.println("[minuit-range] game " + mc + ", carrier " + jar.getFileName() + ", no version matches");
            return null;
        }
        String hash;
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(jar)) {
                byte[] buf = new byte[1 << 16];
                for (int r; (r = in.read(buf)) > 0; ) md.update(buf, 0, r);
            }
            hash = java.util.HexFormat.of().formatHex(md.digest()).substring(0, 16);
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IOException(ex);
        }
        long t1 = System.nanoTime();
        Files.createDirectories(cache);
        Path out = cache.resolve("minuit-" + best + "-" + hash + ".jar");
        boolean reused = Files.isRegularFile(out);
        if (!reused) {
            String own = DIR + "v/" + best + "/", shared = DIR + "shared/";
            Path tmp = cache.resolve(out.getFileName() + ".tmp");
            java.util.Set<String> written = new java.util.HashSet<>();
            try (java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(Files.newOutputStream(tmp))) {
                for (String prefix : new String[] {own, shared}) {
                    for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
                        ZipEntry ze = e.nextElement();
                        if (ze.isDirectory() || !ze.getName().startsWith(prefix)) continue;
                        String name = ze.getName().substring(prefix.length());
                        if (!written.add(name)) continue;
                        zo.putNextEntry(new ZipEntry(name));
                        try (InputStream in = zip.getInputStream(ze)) { in.transferTo(zo); }
                        zo.closeEntry();
                    }
                }
            }
            Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        long t2 = System.nanoTime();
        System.out.println("[minuit-range] game " + mc + ", carrier " + jar.getFileName() + ", merged " + best
                + (reused ? " (cache hit)" : " (written)") + ", hash " + (t1 - t0) / 1_000_000 + " ms, merge "
                + (t2 - t1) / 1_000_000 + " ms, " + Files.size(out) + " bytes");
        return out;
    }

    /** FML 4 (1.21.1) has FMLPaths/FMLLoader.versionInfo; FML 10+ dropped versionInfo and FML 11 has ILaunchContext.gameDirectory/getVersions
     *  (mcVersion null while locators run). Everything by reflection, version.json as the last resort. */
    private static Object call(Object target, Class<?> owner, String method) {
        try {
            return owner.getMethod(method).invoke(target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static Path gameDir(ILaunchContext context) {
        if (call(context, ILaunchContext.class, "gameDirectory") instanceof Path p) return p;
        try {
            Class<?> paths = Class.forName("net.neoforged.fml.loading.FMLPaths");
            Object gamedir = paths.getField("GAMEDIR").get(null);
            if (call(gamedir, paths, "get") instanceof Path p) return p;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
        }
        return Path.of("").toAbsolutePath();
    }

    private static String gameVersion(ILaunchContext context) {
        Object versions = call(context, ILaunchContext.class, "getVersions");
        if (versions != null && call(versions, versions.getClass(), "mcVersion") instanceof String v) return v;
        try {
            Class<?> loader = Class.forName("net.neoforged.fml.loading.FMLLoader");
            Object info = call(null, loader, "versionInfo");
            if (info != null && call(info, info.getClass(), "mcVersion") instanceof String v) return v;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
        }
        for (ClassLoader cl : new ClassLoader[] {Thread.currentThread().getContextClassLoader(),
                RangeLocator.class.getClassLoader(), ClassLoader.getSystemClassLoader()}) {
            if (cl == null) continue;
            try (InputStream in = cl.getResourceAsStream("version.json")) {
                if (in == null) continue;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\s*:\s*\"([^\"]+)\"")
                        .matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                if (m.find()) return m.group(1);
            } catch (IOException ignored) {
            }
        }
        throw new IllegalStateException("minuit-range: game version not found (no mcVersion, no version.json)");
    }

    private static List<String> accepts(ZipFile zip, String v) throws IOException {
        ZipEntry entry = zip.getEntry(DIR + "v/" + v + "/accepts");
        if (entry == null) return List.of();
        try (InputStream in = zip.getInputStream(entry)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(String::trim).toList();
        }
    }

    private static boolean hasAny(ZipFile zip) {
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); )
            if (e.nextElement().getName().startsWith(DIR)) return true;
        return false;
    }
}
