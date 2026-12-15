package rushhour.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the board editor. */
class boardeditortest {
    private final boardeditor editor = new boardeditor(testboards.of("AA..", "..BB", "...."));

    /** A whole board can be built step by step. */
    @Test
    void boardcanbebuilt() {
        editor.create(3, 5);
        editor.add('A', 0, 0, orientation.HORIZONTAL, 2);
        editor.add('C', 0, 4, orientation.VERTICAL, 3);
        assertEquals("AA..C/....C/....C", editor.current().toString());
        editor.place('A', 2, 1);
        assertEquals("....C/....C/.AA.C", editor.current().toString());
        editor.remove('C');
        assertEquals("...../...../.AA..", editor.current().toString());
        editor.setexit(player.HUMAN, direction.LEFT);
        assertEquals(direction.LEFT, editor.current().exitside(player.HUMAN));
    }

    /** A vehicle can be placed over its own old cells. */
    @Test
    void vehiclecanbeplacedoveritself() {
        editor.place('A', 0, 1);
        assertEquals(".AA./..BB/....", editor.current().toString());
    }

    /** A failed change leaves the board as it was. */
    @Test
    void failedchangekeepsboard() {
        board before = editor.current();
        assertThrows(IllegalArgumentException.class, () -> editor.place('A', 1, 1));
        assertThrows(IllegalArgumentException.class, () -> editor.place('A', 0, 3));
        assertThrows(IllegalArgumentException.class, () -> editor.place('X', 0, 0));
        assertThrows(IllegalArgumentException.class, () -> editor.remove('X'));
        assertThrows(IllegalArgumentException.class,
                () -> editor.add('A', 2, 0, orientation.HORIZONTAL, 2));
        assertThrows(IllegalArgumentException.class, () -> editor.create(0, 0));
        assertEquals(before, editor.current());
        assertFalse(editor.changed());
    }

    /** The editor knows whether there are unsaved changes. */
    @Test
    void unsavedchangesareremembered() {
        assertFalse(editor.changed());
        editor.remove('A');
        assertTrue(editor.changed());
        editor.marksaved();
        assertFalse(editor.changed());
        editor.remove('B');
        editor.open(new board(2, 2));
        assertFalse(editor.changed());
    }
}
