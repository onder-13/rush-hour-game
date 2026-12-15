package rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the rules with readable examples. The exhaustive test covers all small cases. */
class rulestest {
    private final board b = testboards.of(
            "...C..",
            "AA.C..",
            ".D....",
            ".D..BB");

    /**
     * Returns the message of an illegal move.
     *
     * @param who the player
     * @param m   the move
     * @return the message
     */
    private String reason(player who, move m) {
        return assertThrows(illegalmoveexception.class, () -> rules.check(b, who, m)).getMessage();
    }

    /**
     * A long slide over several empty cells is one move.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void longslideispossible() throws illegalmoveexception {
        board after = rules.apply(b, player.HUMAN, move.slide('C', direction.DOWN, 2));
        assertEquals("....../AA..../.D.C../.D.CBB", after.toString());
    }

    /**
     * Both players may move neutral vehicles and the hero car of the opponent.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void anyvehiclemaybemoved() throws illegalmoveexception {
        for (player who : player.values()) {
            rules.check(b, who, move.slide('A', direction.RIGHT, 1));
            rules.check(b, who, move.slide('B', direction.LEFT, 2));
            rules.check(b, who, move.slide('C', direction.DOWN, 1));
        }
    }

    /** A vehicle cannot jump over another one or leave the grid. */
    @Test
    void blockedslideisillegal() {
        assertEquals("Vehicle A can move at most 1 cell(s) right.",
                reason(player.HUMAN, move.slide('A', direction.RIGHT, 3)));
        assertEquals("Vehicle C can move at most 0 cell(s) up.",
                reason(player.HUMAN, move.slide('C', direction.UP, 1)));
        assertEquals("Vehicle C can move at most 2 cell(s) down.",
                reason(player.HUMAN, move.slide('C', direction.DOWN, Integer.MAX_VALUE)));
    }

    /** A vehicle moves only along its own axis. */
    @Test
    void sidewaysslideisillegal() {
        assertEquals("Vehicle A cannot move down.",
                reason(player.HUMAN, move.slide('A', direction.DOWN, 1)));
        assertEquals("Vehicle C cannot move left.",
                reason(player.HUMAN, move.slide('C', direction.LEFT, 1)));
    }

    /** An unknown vehicle cannot move. */
    @Test
    void unknownvehicleisillegal() {
        assertEquals("There is no vehicle X on the board.",
                reason(player.HUMAN, move.slide('X', direction.LEFT, 1)));
        assertEquals("There is no vehicle X on the board.", reason(player.HUMAN, move.exit('X')));
    }

    /** The exit needs a clear way. */
    @Test
    void blockedexitisillegal() {
        assertEquals("The way of A to its exit on the right side is not clear.",
                reason(player.HUMAN, move.exit('A')));
    }

    /** Nobody can exit with a neutral vehicle or with the hero car of the opponent. */
    @Test
    void onlyownherocanexit() {
        assertEquals("You can only exit with your own hero car A.",
                reason(player.HUMAN, move.exit('B')));
        assertEquals("You can only exit with your own hero car B.",
                reason(player.MACHINE, move.exit('C')));
    }

    /**
     * After an exit the hero car is gone and its owner has won.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void exitwins() throws illegalmoveexception {
        board open = b.without('C');
        assertFalse(rules.haswon(open, player.HUMAN));
        board after = rules.apply(open, player.HUMAN, move.exit('A'));
        assertTrue(rules.haswon(after, player.HUMAN));
        assertFalse(rules.haswon(after, player.MACHINE));
    }

    /**
     * Standing at the edge in front of the exit is not a win yet.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void reachingtheedgeisnotawin() throws illegalmoveexception {
        board after = rules.apply(b.without('C'), player.HUMAN, move.slide('A', direction.RIGHT, 4));
        assertFalse(rules.haswon(after, player.HUMAN));
        assertTrue(rules.legalmoves(after, player.HUMAN).contains(move.exit('A')));
        assertFalse(rules.legalmoves(after, player.MACHINE).contains(move.exit('A')));
    }

    /**
     * Hero cars can also exit up and down.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void verticalexitispossible() throws illegalmoveexception {
        board vertical = testboards.of("A..", "A.B", "..B")
                .withexit(player.HUMAN, direction.DOWN)
                .withexit(player.MACHINE, direction.UP);
        rules.check(vertical, player.HUMAN, move.exit('A'));
        rules.check(vertical, player.MACHINE, move.exit('B'));
    }
}
