package rushhour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rushhour.data.defaultboard;

/** Tests the choice of the first board. */
class maintest {

    /**
     * A valid file is used; the default board is used without a file or with a wrong one.
     *
     * @param folder a temporary folder
     * @throws IOException never in this test
     */
    @Test
    void defaultboardisthefallback(@TempDir Path folder) throws IOException {
        Path good = folder.resolve("good.txt");
        Files.writeString(good, "size 2 3\ngrid\nAA.\n.BB\n");
        Path bad = folder.resolve("bad.txt");
        Files.writeString(bad, "size 2 3\ngrid\nAAA\n");
        assertEquals("AA./.BB", main.startboard(new String[] {good.toString()}).toString());
        assertEquals(defaultboard.create(), main.startboard(new String[0]));
        assertEquals(defaultboard.create(), main.startboard(new String[] {bad.toString()}));
        assertEquals(defaultboard.create(),
                main.startboard(new String[] {folder.resolve("missing.txt").toString()}));
    }
}
