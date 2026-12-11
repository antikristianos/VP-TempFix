package antikristianos.vptempfix;

import java.io.*;
import me.zed_0xff.zombie_buddy.Patch;
import se.krka.kahlua.vm.*;

@Patch(className="se.krka.kahlua.luaj.compiler.LuaCompiler", methodName="loadis")
public final class PatchBuildingEvents {
    @Patch.OnEnter
    public static void enter(@Patch.Argument(value=0, readOnly=false) Reader input,
            @Patch.Argument(1) String name, @Patch.Argument(2) KahluaTable environment,
            @Patch.Argument(3) ChunkOrigin origin) throws IOException {
        input = BuildingEvents.reader(input, origin);
    }
    @Patch.OnExit
    public static void exit(@Patch.Argument(0) Reader input, @Patch.Argument(1) String name,
            @Patch.Argument(2) KahluaTable environment, @Patch.Argument(3) ChunkOrigin origin) {}
}
