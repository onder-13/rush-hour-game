package rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import rushhour.data.defaultboard;
import rushhour.model.board;
import rushhour.model.move;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the machine opponent. */
class randomplayertest {

    /** Every legal move is chosen, and all of them about equally often. */
    @Test
    void choiceisuniform() {
        board b = defaultboard.create();
        List<move> moves = rules.legalmoves(b, player.MACHINE);
        randomplayer machine = new randomplayer(new Random(42));
        int average = 1000;
        Map<move, Integer> counts = new HashMap<>();
        for (int i = 0; i < average * moves.size(); i++) {
            counts.merge(machine.choose(b, player.MACHINE).lastmove(), 1, Integer::sum);
        }
        for (move m : moves) {
            int count = counts.getOrDefault(m, 0);
            assertTrue(Math.abs(count - average) < 200, m + " was chosen " + count + " times");
        }
        assertEquals(moves.size(), counts.size());
    }

    /** The winning exit is a possible choice as well. */
    @Test
    void exitcanbechosen() {
        board b = testboards.of("AA", "BB");
        boardstate state = new randomplayer(new Random()).choose(b, player.MACHINE);
        assertEquals(move.exit('B'), state.lastmove());
        assertTrue(rules.haswon(state.result(), player.MACHINE));
    }

    /** Without a legal move there is nothing to choose. */
    @Test
    void nomovegivesnull() {
        assertNull(new randomplayer(new Random()).choose(testboards.of("AABB"), player.MACHINE));
    }
}
