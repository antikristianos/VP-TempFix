package antikristianos.vptempfix;

import java.io.*;
import java.nio.charset.StandardCharsets;
import se.krka.kahlua.vm.ChunkOrigin;

/** Projects the pinned keyboard event name only in the compiler's input reader. */
public final class BuildingEvents {
    public static final String SOURCE = "56165240c5ba69f1fb72f2da524bd4d2cd51cd1ead51a94f69e6e84972f08951";
    private BuildingEvents() {}
    public static Reader reader(Reader input, ChunkOrigin origin) throws IOException {
        if (!Bootstrap.buildingOrigin(origin)) return input;
        StringWriter text = new StringWriter();
        input.transferTo(text);
        String source = text.toString();
        if (!SOURCE.equals(Adaptation.hash(source.getBytes(StandardCharsets.UTF_8))))
            throw new IOException("Unreviewed Viewpoint building compiler input");
        String old = "Events.OnDoTileBuilding2";
        if (source.split(java.util.regex.Pattern.quote(old), -1).length != 4)
            throw new IOException("Viewpoint keyboard event shape differs");
        return new StringReader(source.replace(old, "Events.OnDoTileBuilding_Keyboard"));
    }
}
