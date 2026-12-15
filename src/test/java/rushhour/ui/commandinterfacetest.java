package rushhour.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rushhour.data.boardstore;
import rushhour.engine.randomplayer;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the command interface by typing commands and reading the answers. */
class commandinterfacetest {
    private final board small = testboards.of("AA.", ".BB");

    /**
     * Runs the program with the given input lines.
     *
     * @param store the database, may be null
     * @param lines the commands
     * @return everything that was printed
     * @throws IOException never in the tests
     */
    private String run(boardstore store, String... lines) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        BufferedReader in = new BufferedReader(new StringReader(String.join("\n", lines)));
        new commandinterface(in, new PrintStream(bytes, true), small, store,
                new randomplayer(new Random(1))).run();
        return bytes.toString().replace("\r\n", "\n");
    }

    /** Column letters and indexes belong together, also after z. */
    @Test
    void coordinatesareconverted() {
        assertEquals("a", coordinates.columnname(0));
        assertEquals("z", coordinates.columnname(25));
        assertEquals("aa", coordinates.columnname(26));
        assertArrayEquals(new int[] {3, 2}, coordinates.parse("C4"));
        for (int col = 0; col < board.MAX_SIZE; col++) {
            for (int row = 0; row < board.MAX_SIZE; row++) {
                assertArrayEquals(new int[] {row, col},
                        coordinates.parse(coordinates.columnname(col) + (row + 1)));
            }
        }
        for (String wrong : new String[] {"", "4", "c", "4c", "c0", "c-1", "c4x", "abc1"}) {
            assertThrows(IllegalArgumentException.class, () -> coordinates.parse(wrong));
        }
    }

    /** The text of a move is understood in upper and lower case. */
    @Test
    void movesareparsed() {
        assertEquals(move.slide('C', direction.DOWN, 2), commandinterface.parsemove("c DOWN 2"));
        assertEquals(move.exit('A'), commandinterface.parsemove(" a  Exit "));
        for (String wrong : new String[] {"", "C", "C down", "C north 2", "C down x", "C down 0",
            "C down 99999999999", "CC down 1", "C down 1 1"}) {
            assertThrows(IllegalArgumentException.class, () -> commandinterface.parsemove(wrong));
        }
    }

    /** The drawing shows the vehicles and the exits. */
    @Test
    void boardisdrawn() {
        assertEquals(String.join("\n",
                "      a  b  c",
                "   +-----------+",
                " 1 |  A  A  .  >",
                " 2 <  .  B  B  |",
                "   +-----------+",
                ""), boardprinter.draw(small));
        String vertical = boardprinter.draw(testboards.of("A.B", "A.B")
                .withexit(player.HUMAN, direction.DOWN).withexit(player.MACHINE, direction.UP));
        assertTrue(vertical.contains("   +--------^--+\n"));
        assertTrue(vertical.contains("   +--v--------+\n"));
    }

    /**
     * A game can be won from the keyboard.
     *
     * @throws IOException never in this test
     */
    @Test
    void gamecanbewon() throws IOException {
        String text = run(null, "play", "moves", "b exit", "hello", "a exit", "quit");
        assertTrue(text.contains("The board can be played."));
        assertTrue(text.contains("  A right 1\n"));
        assertTrue(text.contains("You can only exit with your own hero car A."));
        assertTrue(text.contains("Type a move like C down 2"));
        assertTrue(text.contains("Congratulations, you won after 1 move(s)!"));
        assertTrue(text.contains("Bye."));
    }

    /**
     * The machine answers each move of the human.
     *
     * @throws IOException never in this test
     */
    @Test
    void machineanswers() throws IOException {
        assertTrue(run(null, "play", "a right 1").contains("Machine: "));
    }

    /**
     * A board can be edited, saved and loaded.
     *
     * @throws IOException  never in this test
     * @throws SQLException never in this test
     */
    @Test
    void boardcanbeeditedandsaved() throws IOException, SQLException {
        try (boardstore store = new boardstore("jdbc:h2:mem:commandinterfacetest")) {
            run(store, "new 4 6", "add a a2 h 2", "add B e4 h 2", "add c d1 v 2", "place c c1",
                    "setexit b right", "save test", "quit");
            assertEquals(testboards.of("..C...", "AAC...", "......", "....BB")
                    .withexit(player.MACHINE, direction.RIGHT), store.load("test"));

            run(store, "save test", "n", "quit");
            assertEquals(4, store.load("test").rows());

            String text = run(store, "list", "load test", "delete test", "list", "load test", "quit");
            assertTrue(text.contains("test\n"));
            assertTrue(text.contains("Deleted test."));
            assertTrue(text.contains("There are no saved boards."));
            assertTrue(text.contains("There is no saved board test."));
        }
    }

    /**
     * Unsaved changes are not lost without a question.
     *
     * @throws IOException never in this test
     */
    @Test
    void unsavedchangesneedaconfirmation() throws IOException {
        String text = run(null, "remove A", "quit", "n", "show", "quit", "y", "show");
        assertTrue(text.contains("unsaved changes"));
        assertTrue(text.trim().endsWith("Bye."));
        assertFalse(run(null, "quit").contains("unsaved changes"));
    }

    /**
     * Boards can be exported to a file and imported again. A wrong file changes nothing.
     *
     * @param folder a temporary folder
     * @throws IOException never in this test
     */
    @Test
    void filescanbeused(@TempDir Path folder) throws IOException {
        Path good = folder.resolve("good board.txt");
        Path bad = folder.resolve("bad.txt");
        Files.writeString(bad, "nonsense");
        assertTrue(run(null, "export " + good).contains("Written to"));
        assertTrue(Files.exists(good));
        assertTrue(run(null, "default", "import " + good).contains(" 2 <  .  B  B  |"));
        assertTrue(run(null, "import " + bad).contains("Wrong board file"));
        assertTrue(run(null, "import " + folder.resolve("missing")).contains("Cannot read the file"));
    }

    /**
     * Wrong commands give a message, and the program goes on.
     *
     * @throws IOException never in this test
     */
    @Test
    void wrongcommandsdonotstoptheprogram() throws IOException {
        String text = run(null, "fly", "new 3", "new x y", "new 0 0", "add C c1 v", "add C zz v 2",
                "add C c1 x 2", "add ? c1 v 2", "add C c1 v 2", "place X a1", "setexit C up",
                "setexit A north", "import", "list", "", "remove A", "play", "help", "quit", "y");
        assertTrue(text.contains("Unknown command: fly"));
        assertTrue(text.contains("Usage: new ROWS COLS"));
        assertTrue(text.contains("Not a whole number: x"));
        assertTrue(text.contains("The board size must be"));
        assertTrue(text.contains("Wrong cell: zz"));
        assertTrue(text.contains("The orientation must be h or v."));
        assertTrue(text.contains("Wrong vehicle id: ?"));
        assertTrue(text.contains("Vehicle C overlaps vehicle B."));
        assertTrue(text.contains("There is no vehicle X."));
        assertTrue(text.contains("Usage: import FILE"));
        assertTrue(text.contains("The database is not available."));
        assertTrue(text.contains("Hero car A is missing."));
        assertTrue(text.contains("Board editor:"));
        assertTrue(text.trim().endsWith("Bye."));
    }
}
