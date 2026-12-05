package antikristianos.vptempfix;

import java.util.List;
import me.zed_0xff.zombie_buddy.Patch;

@Patch(className="zombie.ZomboidFileSystem", methodName="loadMods")
public final class PatchSelection {
    @Patch.OnEnter
    public static void enter(@Patch.Argument(value=0, readOnly=false) List<String> requested) {
        requested = Bootstrap.select(requested);
    }
    @Patch.OnExit
    public static void exit(@Patch.Argument(0) List<String> requested) {
        // Buddy derives its strict overload selector from the exit signature as well.
    }
}
