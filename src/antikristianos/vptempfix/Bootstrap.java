package antikristianos.vptempfix;

import java.io.*;
import java.lang.instrument.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.security.ProtectionDomain;
import java.util.*;
import java.util.jar.JarFile;
import me.zed_0xff.zombie_buddy.Loader;
import zombie.ZomboidFileSystem;
import zombie.gameStates.ChooseGameInfo;

/** Mounts only the user's pinned official installation; never edits or bundles it. */
public final class Bootstrap {
    private static volatile boolean verified, selected, failed;
    private static boolean installed, loaded;
    private static ChooseGameInfo.Mod original;
    private static Object originalMaximum;
    private static Path originalJar, buildingLua;
    private Bootstrap() {}
    public static boolean supported() {
        return verified && selected && !failed && zombie.core.Core.optionModsEnabled && !zombie.network.GameServer.server;
    }
    public static boolean buildingOrigin(se.krka.kahlua.vm.ChunkOrigin origin) {
        return supported() && origin != null && "Viewpoint".equals(origin.modId())
            && origin.filename() != null && buildingLua.equals(Path.of(origin.filename()).toAbsolutePath().normalize());
    }
    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field result = owner.getDeclaredField(name); result.setAccessible(true); return result;
    }
    private static synchronized void verify() throws Exception {
        Path game = Path.of(zombie.core.Core.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        String gameHash = Adaptation.hash(Files.readAllBytes(game));
        if (!Adaptation.GAME.equals(gameHash) && !Adaptation.GAME_3.equals(gameHash) && !Adaptation.GAME_4.equals(gameHash))
            throw new IOException("Only reviewed exact Build 42.23 RC2/RC3/RC4 game archives are supported");
        String root = ZomboidFileSystem.instance.getModDir("Viewpoint");
        if (root == null) throw new IOException("Install official Workshop 3809306528 (Viewpoint 0.1.7), keep it disabled");
        ChooseGameInfo.Mod current = ChooseGameInfo.getModDetails("Viewpoint");
        if (current == null || !"0.1.7".equals(current.getModVersion()))
            throw new IOException("Official Viewpoint 0.1.7 metadata required");
        Path currentJar = Path.of(current.getVersionDir(), "media/java/client/Viewpoint.jar").toRealPath();
        if (verified && !currentJar.equals(originalJar)) throw new IOException("Original location changed; restart fully");
        if (!Adaptation.ORIGINAL.equals(Adaptation.hash(Files.readAllBytes(currentJar))))
            throw new IOException("Unreviewed official Viewpoint archive");
        originalJar = currentJar;
        Path lua = Path.of(current.getVersionDir(), "media/lua/client/Viewpoint_Build.lua").toRealPath();
        if (!BuildingEvents.SOURCE.equals(Adaptation.hash(Files.readAllBytes(lua))))
            throw new IOException("Unreviewed official Viewpoint building Lua");
        if (verified && !lua.equals(buildingLua)) throw new IOException("Building Lua location changed; restart fully");
        buildingLua = lua;
        if (current != original) {
            original = current;
            originalMaximum = field(ChooseGameInfo.Mod.class, "versionMax").get(original);
        }
        try (JarFile jar = new JarFile(originalJar.toFile())) {
            for (var pin : Adaptation.INPUTS.entrySet()) try (InputStream in = jar.getInputStream(jar.getJarEntry(pin.getKey()+".class"))) {
                if (!pin.getValue().equals(Adaptation.hash(in.readAllBytes()))) throw new IOException("Viewpoint input differs");
            }
        }
        verified = true;
    }
    private static void available(boolean enabled) throws Exception {
        if (original == null) return;
        field(ChooseGameInfo.Mod.class, "versionMax").set(original, enabled ? null : originalMaximum);
        field(ChooseGameInfo.Mod.class, "availableDone").setBoolean(original, false);
    }
    private static void install() throws Exception {
        if (installed) return;
        Instrumentation inst = (Instrumentation)field(Loader.class, "g_instrumentation").get(null);
        if (inst == null) throw new IOException("ZombieBuddy instrumentation required");
        for (Class<?> type : inst.getAllLoadedClasses()) if (Adaptation.INPUTS.containsKey(type.getName().replace('.', '/')))
            throw new IOException("Viewpoint is already resident; restart fully with the original disabled");
        inst.addTransformer(new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader loader, String name, Class<?> type,
                    ProtectionDomain domain, byte[] bytes) throws IllegalClassFormatException {
                if (!Adaptation.INPUTS.containsKey(name)) return null;
                try {
                    if (domain == null || domain.getCodeSource() == null
                            || !originalJar.equals(Path.of(domain.getCodeSource().getLocation().toURI()).toRealPath()))
                        throw new IOException("Unexpected Viewpoint code origin");
                    return Adaptation.apply(name, bytes);
                } catch (Exception error) {
                    failed = true;
                    System.err.println("[VP-TempFix] refused class: " + error);
                    throw new IllegalClassFormatException(error.toString());
                }
            }
        }, false);
        installed = true;
    }
    /** Called at the native boundary: copy the invocation list, never the saved selection. */
    public static synchronized List<String> select(List<String> requested) {
        selected = false;
        try {
            if (zombie.network.GameServer.server || !zombie.core.Core.optionModsEnabled
                    || requested == null || !requested.contains("VP-TempFix")) {
                available(false); return requested;
            }
            if (failed) return requested;
            verify(); install(); available(true); selected = true;
            List<String> result = new ArrayList<>(requested);
            if (!result.contains("Viewpoint")) result.add(result.indexOf("VP-TempFix") + 1, "Viewpoint");
            return result;
        } catch (Exception | LinkageError error) {
            failed = true;
            System.err.println("[VP-TempFix] inactive: " + error);
            return requested;
        }
    }
    /** First activation occurs inside Buddy's completed native pass; later passes use select(). */
    public static synchronized void start() {
        var fs = ZomboidFileSystem.instance;
        if (select(fs.getModIDs()) == fs.getModIDs() || !supported()) return;
        try {
            if (!fs.getModIDs().contains("Viewpoint")) {
                fs.loadMod("Viewpoint"); fs.getModIDs().add("Viewpoint");
            }
            if (!loaded) {
                Class<?> phase = Class.forName("me.zed_0xff.zombie_buddy.Loader$Phase");
                Field main = phase.getDeclaredField("MAIN"); main.setAccessible(true);
                Method load = Loader.class.getDeclaredMethod("loadJar", Path.class, String.class, String.class, phase);
                load.setAccessible(true);
                if (!Boolean.TRUE.equals(load.invoke(null, originalJar, "viewpoint", Adaptation.ORIGINAL, main.get(null))))
                    throw new IOException("Official Viewpoint Java loading failed");
                loaded = true;
                System.out.println("[VP-TempFix] official Viewpoint 0.1.7 mounted for exact reviewed 42.23 "
                    + zombie.core.Core.getGitRevisionString() + "; original files unchanged");
            }
        } catch (Exception | LinkageError error) {
            selected = false; failed = true;
            System.err.println("[VP-TempFix] inactive: " + error);
        }
    }
}
