package rushhour.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import rushhour.testboards;

/** Tests the board and the vehicles. */
class boardtest {
    private final vehicle h = new vehicle('C', 1, 1, orientation.HORIZONTAL, 3);

    /** Only sizes from 1 to 50 are allowed. */
    @Test
    void sizeischecked() {
        new board(1, 1);
        new board(50, 50);
        assertThrows(IllegalArgumentException.class, () -> new board(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new board(5, 0));
        assertThrows(IllegalArgumentException.class, () -> new board(-1, 5));
        assertThrows(IllegalArgumentException.class, () -> new board(51, 5));
        assertThrows(IllegalArgumentException.class, () -> new board(5, 51));
    }

    /** N is the number of rows and M is the number of columns. */
    @Test
    void rowsandcolumnsarenotmixedup() {
        board b = new board(2, 5);
        assertEquals(2, b.rows());
        assertEquals(5, b.cols());
        assertEquals("...../.....", b.toString());
    }

    /** A vehicle needs a correct id and at least two cells. */
    @Test
    void vehicleischecked() {
        for (char wrong : new char[] {'a', '.', ' ', '#'}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new vehicle(wrong, 0, 0, orientation.VERTICAL, 2));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new vehicle('C', 0, 0, orientation.VERTICAL, 1));
        new vehicle('9', 0, 0, orientation.VERTICAL, 2);
    }

    /** A vehicle knows its cells. */
    @Test
    void vehiclecoversitscells() {
        vehicle v = new vehicle('D', 2, 1, orientation.VERTICAL, 3);
        assertEquals(4, v.lastrow());
        assertEquals(1, v.lastcol());
        assertEquals(1, h.lastrow());
        assertEquals(3, h.lastcol());
        int count = 0;
        for (int row = 0; row < 7; row++) {
            for (int col = 0; col < 7; col++) {
                if (v.covers(row, col)) {
                    count++;
                }
            }
        }
        assertEquals(3, count);
        assertTrue(v.covers(2, 1) && v.covers(3, 1) && v.covers(4, 1));
    }

    /** A vehicle cannot stick out of the grid on any side. */
    @Test
    void vehiclemustfit() {
        board b = new board(3, 4);
        assertThrows(IllegalArgumentException.class, () -> b.with(h.at(0, 2)));
        assertThrows(IllegalArgumentException.class, () -> b.with(h.at(3, 0)));
        assertThrows(IllegalArgumentException.class, () -> b.with(h.at(-1, 0)));
        assertThrows(IllegalArgumentException.class, () -> b.with(h.at(0, -1)));
        assertThrows(IllegalArgumentException.class,
                () -> b.with(new vehicle('D', 1, 0, orientation.VERTICAL, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> b.with(new vehicle('D', 1, 1, orientation.VERTICAL, Integer.MAX_VALUE)));
        assertEquals("..../.CCC/....", b.with(h).toString());
    }

    /** Vehicles cannot overlap, and an id can be used once. */
    @Test
    void vehiclescannotoverlap() {
        board b = new board(4, 5).with(h);
        assertThrows(IllegalArgumentException.class,
                () -> b.with(new vehicle('D', 0, 2, orientation.VERTICAL, 2)));
        assertThrows(IllegalArgumentException.class,
                () -> b.with(new vehicle('D', 1, 3, orientation.HORIZONTAL, 2)));
        assertThrows(IllegalArgumentException.class, () -> b.with(h.at(3, 0)));
        assertEquals("....D/.CCCD/...../.....",
                b.with(new vehicle('D', 0, 4, orientation.VERTICAL, 2)).toString());
    }

    /** Changes create a new board and leave the old one as it was. */
    @Test
    void boardneverchanges() {
        board empty = new board(3, 4);
        board full = empty.with(h);
        assertNull(empty.find('C'));
        assertEquals(h, full.find('C'));
        assertEquals(empty, full.without('C'));
        assertEquals(h, full.find('C'));
        full.vehicles().clear();
        assertEquals(1, full.vehicles().size());
        assertThrows(IllegalArgumentException.class, () -> full.without('X'));
    }

    /** The exit sides belong to the players. */
    @Test
    void exitsidescanbeset() {
        board b = new board(3, 4);
        assertEquals(direction.RIGHT, b.exitside(player.HUMAN));
        assertEquals(direction.LEFT, b.exitside(player.MACHINE));
        board other = b.withexit(player.HUMAN, direction.UP).withexit(player.MACHINE, direction.DOWN);
        assertEquals(direction.UP, other.exitside(player.HUMAN));
        assertEquals(direction.DOWN, other.exitside(player.MACHINE));
        assertNotEquals(b, other);
    }

    /** Free cells are counted until the next vehicle or the edge. */
    @Test
    void freecellsarecounted() {
        board b = testboards.of(
                "...D..",
                "...D..",
                ".CC..E",
                ".....E",
                "......");
        assertEquals(1, b.freecells(b.find('C'), direction.LEFT));
        assertEquals(2, b.freecells(b.find('C'), direction.RIGHT));
        assertEquals(0, b.freecells(b.find('C'), direction.UP));
        assertEquals(0, b.freecells(b.find('D'), direction.UP));
        assertEquals(3, b.freecells(b.find('D'), direction.DOWN));
        assertEquals(2, b.freecells(b.find('E'), direction.UP));
        assertEquals(1, b.freecells(b.find('E'), direction.DOWN));
    }

    /** Cells to the edge are counted with the occupied ones. */
    @Test
    void cellstoedgearecounted() {
        board b = testboards.of(".CC..E", ".....E", "......");
        assertEquals(1, b.cellstoedge(b.find('C'), direction.LEFT));
        assertEquals(3, b.cellstoedge(b.find('C'), direction.RIGHT));
        assertEquals(0, b.cellstoedge(b.find('E'), direction.UP));
        assertEquals(1, b.cellstoedge(b.find('E'), direction.DOWN));
    }

    /** Boards and vehicles with the same content are equal. */
    @Test
    void equalitycomparescontent() {
        board one = testboards.of("AA.", ".BB");
        board two = testboards.of("AA.", ".BB");
        assertEquals(one, two);
        assertEquals(one.hashCode(), two.hashCode());
        assertNotEquals(one, testboards.of(".AA", ".BB"));
        assertNotEquals(one, new board(2, 3));
        assertNotEquals(one, "AA./.BB");
    }

    /** Moves know their text form and cannot have a length below 1. */
    @Test
    void movesarechecked() {
        assertEquals("C down 2", move.slide('C', direction.DOWN, 2).toString());
        assertEquals("A exit", move.exit('A').toString());
        assertEquals(move.exit('A'), move.exit('A'));
        assertNotEquals(move.exit('A'), move.exit('B'));
        assertThrows(IllegalArgumentException.class, () -> move.slide('C', direction.DOWN, 0));
        assertThrows(IllegalArgumentException.class, () -> move.slide('C', direction.DOWN, -1));
    }
}
