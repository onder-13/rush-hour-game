package rushhour.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the database with a temporary database in memory. */
class boardstoretest {
    private static final String URL = "jdbc:h2:mem:boardstoretest";
    private boardstore store;

    /**
     * Opens an empty database.
     *
     * @throws SQLException never in this test
     */
    @BeforeEach
    void open() throws SQLException {
        store = new boardstore(URL);
    }

    /**
     * Closes the database; its content is lost then.
     *
     * @throws SQLException never in this test
     */
    @AfterEach
    void close() throws SQLException {
        store.close();
    }

    /**
     * A saved board is the same after loading, also its exits.
     *
     * @throws SQLException never in this test
     */
    @Test
    void savedboardcanbeloaded() throws SQLException {
        board b = defaultboard.create().withexit(player.HUMAN, direction.UP)
                .withexit(player.MACHINE, direction.RIGHT);
        store.save("my-board_1", b);
        assertEquals(b, store.load("my-board_1"));
    }

    /**
     * A board without vehicles can be saved, because editing may be unfinished.
     *
     * @throws SQLException never in this test
     */
    @Test
    void emptyboardcanbesaved() throws SQLException {
        store.save("empty", new board(3, 7));
        assertEquals(new board(3, 7), store.load("empty"));
    }

    /**
     * Saving with the same name replaces the old board completely.
     *
     * @throws SQLException never in this test
     */
    @Test
    void samenamereplaces() throws SQLException {
        store.save("x", defaultboard.create());
        board small = testboards.of("AA.", ".BB");
        store.save("x", small);
        assertEquals(small, store.load("x"));
        assertEquals(List.of("x"), store.names());
    }

    /**
     * Boards can be listed and deleted, and they do not disturb each other.
     *
     * @throws SQLException never in this test
     */
    @Test
    void boardscanbelistedanddeleted() throws SQLException {
        assertEquals(List.of(), store.names());
        store.save("two", testboards.of("AA.", ".BB"));
        store.save("one", defaultboard.create());
        assertEquals(List.of("one", "two"), store.names());
        assertTrue(store.delete("one"));
        assertFalse(store.delete("one"));
        assertNull(store.load("one"));
        assertEquals(testboards.of("AA.", ".BB"), store.load("two"));
    }

    /**
     * Names are checked, so a name can never change the SQL command.
     *
     * @throws SQLException never in this test
     */
    @Test
    void wrongnamesarerejected() throws SQLException {
        board b = defaultboard.create();
        for (String name : List.of("", "a b", "x'; DROP TABLE board", "a".repeat(51))) {
            assertThrows(IllegalArgumentException.class, () -> store.save(name, b));
        }
        assertNull(store.load("x' OR '1'='1"));
        store.save("a".repeat(50), b);
    }

    /**
     * A damaged board in the database gives an error message.
     *
     * @throws SQLException never in this test
     */
    @Test
    void damagedboardisreported() throws SQLException {
        store.save("bad", testboards.of("AA.", ".BB"));
        try (Connection connection = DriverManager.getConnection(URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("UPDATE vehicle SET first_col = 99 WHERE id = 'A'");
        }
        assertThrows(SQLException.class, () -> store.load("bad"));
    }

    /**
     * Boards in a database file are still there after the program is started again.
     *
     * @param folder a temporary folder
     * @throws SQLException never in this test
     */
    @Test
    void boardssurvivearestart(@TempDir Path folder) throws SQLException {
        String url = "jdbc:h2:" + folder.toAbsolutePath().resolve("test");
        try (boardstore first = new boardstore(url)) {
            first.save("kept", defaultboard.create());
        }
        try (boardstore second = new boardstore(url)) {
            assertEquals(defaultboard.create(), second.load("kept"));
        }
    }
}
