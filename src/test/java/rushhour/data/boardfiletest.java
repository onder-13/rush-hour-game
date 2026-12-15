package rushhour.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.player;

/** Tests reading and writing of board files. */
class boardfiletest {

    /**
     * A written board is the same after reading.
     *
     * @param folder a temporary folder
     * @throws IOException          never in this test
     * @throws boardformatexception never in this test
     */
    @Test
    void writtenboardcanberead(@TempDir Path folder) throws IOException, boardformatexception {
        board b = defaultboard.create().withexit(player.HUMAN, direction.UP);
        Path file = folder.resolve("my board.txt");
        boardfile.write(file, b);
        assertEquals(b, boardfile.read(file));
    }

    /**
     * The file boards/default.txt is the same as the built-in board.
     *
     * @throws IOException          never in this test
     * @throws boardformatexception never in this test
     */
    @Test
    void defaultfilematchesdefaultboard() throws IOException, boardformatexception {
        assertEquals(defaultboard.create(), boardfile.read(Path.of("boards", "default.txt")));
    }

    /**
     * Comments, empty lines, the Notepad mark and capital letters are accepted.
     *
     * @throws boardformatexception never in this test
     */
    @Test
    void smalldifferencesareaccepted() throws boardformatexception {
        board b = boardfile.parse(List.of("﻿# comment", "", " SIZE 2  3 ", "Exit a DOWN",
                "Grid", "AA.", "# comment", ".BB", ""));
        assertEquals("AA./.BB", b.toString());
        assertEquals(direction.DOWN, b.exitside(player.HUMAN));
        assertEquals(direction.LEFT, b.exitside(player.MACHINE));
    }

    /**
     * Wrong files are rejected.
     *
     * @param text the file, with "/" between the lines
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "",                                // empty
        "grid/AA",                         // no size
        "size 1 2",                        // no grid
        "size 1/grid/AA",                  // only one number
        "size x 2/grid/AA",                // not a number
        "size 0 2/grid",                   // too small
        "size 51 2/grid",                  // too large
        "size 1 2/size 1 2/grid/AA",       // size twice
        "exit A left/size 1 2/grid/AA",    // exit before size
        "size 1 2/exit C left/grid/AA",    // not a hero car
        "size 1 2/exit A north/grid/AA",   // not a side
        "size 1 2/hello/grid/AA",          // unknown line
        "size 2 2/grid/AA",                // not enough rows
        "size 1 2/grid/AA/BB",             // too many rows
        "size 1 3/grid/AA",                // row too short
        "size 1 2/grid/AA.",               // row too long
        "size 1 2/grid/aa",                // lowercase id
        "size 1 2/grid/A.",                // only one cell
        "size 1 3/grid/A.A",               // gap
        "size 1 4/grid/AA.A",              // gap
        "size 2 2/grid/A./.A",             // diagonal
        "size 2 2/grid/AA/A.",             // corner
        "size 2 2/grid/AA/AA",             // square
        "size 3 3/grid/AA./.../AA.",       // two pieces
        "size 3 3/grid/.A./AA./.A."        // plus shape
    })
    void wrongfileisrejected(String text) {
        assertThrows(boardformatexception.class, () -> boardfile.parse(List.of(text.split("/"))));
    }

    /**
     * A missing file or a binary file gives an IOException, not a crash.
     *
     * @param folder a temporary folder
     * @throws IOException never in this test
     */
    @Test
    void unreadablefileisreported(@TempDir Path folder) throws IOException {
        assertThrows(IOException.class, () -> boardfile.read(folder.resolve("missing.txt")));
        Path binary = folder.resolve("binary.txt");
        Files.write(binary, new byte[] {(byte) 0xFF, (byte) 0xFE, 0, 1});
        assertThrows(IOException.class, () -> boardfile.read(binary));
    }
}
