package rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rushhour.data.defaultboard;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.player;
import rushhour.testboards;

/** Tests the course of a game and its log messages. */
class gametest {
    private final Logger logger = Logger.getLogger(game.LOGGER_NAME);
    private final List<String> messages = new ArrayList<>();
    private final Handler collector = new Handler() {
        /**
         * Keeps the text of a message.
         *
         * @param entry the message
         */
        @Override
        public void publish(LogRecord entry) {
            messages.add(entry.getMessage());
        }

        /** Nothing to do. */
        @Override
        public void flush() {
        }

        /** Nothing to do. */
        @Override
        public void close() {
        }
    };

    /** Collects the log messages in a list instead of the screen. */
    @BeforeEach
    void startcollecting() {
        logger.setUseParentHandlers(false);
        logger.addHandler(collector);
    }

    /** Restores the logger. */
    @AfterEach
    void stopcollecting() {
        logger.removeHandler(collector);
        logger.setUseParentHandlers(true);
    }

    /**
     * Starts a game with a fixed sequence of random numbers.
     *
     * @param b the first board
     * @return the game
     */
    private game start(board b) {
        return new game(b, new randomplayer(new Random(1)));
    }

    /** The human makes the first move. */
    @Test
    void humanstarts() {
        game match = start(defaultboard.create());
        assertEquals(player.HUMAN, match.turn());
        assertEquals(gamestatus.RUNNING, match.status());
        assertEquals(0, match.movecount());
        assertThrows(IllegalStateException.class, match::machinemove);
    }

    /**
     * The players move in turns.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void turnsalternate() throws illegalmoveexception {
        game match = start(defaultboard.create());
        match.humanmove(move.slide('D', direction.DOWN, 1));
        assertEquals(player.MACHINE, match.turn());
        assertThrows(IllegalStateException.class,
                () -> match.humanmove(move.slide('D', direction.DOWN, 1)));
        board before = match.current();
        match.machinemove();
        assertNotEquals(before, match.current());
        assertEquals(player.HUMAN, match.turn());
        assertEquals(2, match.movecount());
    }

    /** An illegal move changes nothing, and the human can try again. */
    @Test
    void illegalmovechangesnothing() {
        game match = start(defaultboard.create());
        assertThrows(illegalmoveexception.class, () -> match.humanmove(move.exit('A')));
        assertEquals(defaultboard.create(), match.current());
        assertEquals(player.HUMAN, match.turn());
        assertEquals(0, match.movecount());
    }

    /**
     * The human wins with the exit, and nobody can move after that.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void humanwins() throws illegalmoveexception {
        game match = start(testboards.of("AA.", ".BB"));
        match.humanmove(move.exit('A'));
        assertEquals(gamestatus.HUMAN_WON, match.status());
        assertThrows(IllegalStateException.class, () -> match.humanmove(move.exit('A')));
        assertThrows(IllegalStateException.class, match::machinemove);
        match.abandon();
        assertEquals(gamestatus.HUMAN_WON, match.status());
    }

    /**
     * The machine wins with its exit. After the move of C the exit is its only move.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void machinewins() throws illegalmoveexception {
        // the machine chooses among several moves, so different seeds are tried until it exits
        for (int seed = 0; seed < 1000; seed++) {
            game match = new game(testboards.of("AA.", ".BB"), new randomplayer(new Random(seed)));
            match.humanmove(move.slide('A', direction.RIGHT, 1));
            if (match.machinemove().isexit()) {
                assertEquals(gamestatus.MACHINE_WON, match.status());
                assertTrue(rules.haswon(match.current(), player.MACHINE));
                return;
            }
        }
        throw new AssertionError("the machine never chose the exit");
    }

    /** A player without a legal move loses the turn. */
    @Test
    void playerwithoutmoveispassed() {
        // nothing can slide: A is blocked by the two cars in column c, but B can leave
        game match = start(testboards.of("AAC", "DDC", "BBE", "FFE"));
        assertEquals(player.MACHINE, match.turn());
        match.machinemove();
        assertEquals(gamestatus.MACHINE_WON, match.status());
    }

    /** If nobody can move, the game is a draw. */
    @Test
    void nobodycanmoveisadraw() {
        game match = start(testboards.of("AAC", "DDC", "EFF", "EBB"));
        assertEquals(gamestatus.DRAW, match.status());
    }

    /** A game on a wrong board cannot start. */
    @Test
    void unplayableboardisrejected() {
        assertThrows(IllegalArgumentException.class, () -> start(new board(6, 12)));
    }

    /**
     * Start, moves, rejected moves and the end are logged.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void gameislogged() throws illegalmoveexception {
        game match = start(testboards.of("AA.", ".BB"));
        assertThrows(illegalmoveexception.class, () -> match.humanmove(move.exit('B')));
        match.humanmove(move.exit('A'));
        assertEquals(List.of(
                "Game started, 2x3, board AA./.BB",
                "Rejected move of HUMAN: B exit (You can only exit with your own hero car A.)",
                "Move 1 HUMAN: A exit, board .../.BB",
                "Game over after 1 move(s): HUMAN_WON"), messages);
    }

    /** The end of a stopped game is logged too. */
    @Test
    void abandonedgameislogged() {
        game match = start(defaultboard.create());
        match.abandon();
        assertEquals(gamestatus.ABANDONED, match.status());
        assertEquals("Game over after 0 move(s): ABANDONED", messages.get(messages.size() - 1));
    }

    /**
     * Plays many complete random games. The vehicles must never change their lane or get lost.
     *
     * @throws illegalmoveexception never in this test
     */
    @Test
    void randomgameskeepallvehicles() throws illegalmoveexception {
        logger.removeHandler(collector);
        for (int seed = 0; seed < 50; seed++) {
            randomplayer choice = new randomplayer(new Random(seed));
            game match = new game(defaultboard.create(), choice);
            while (match.status() == gamestatus.RUNNING && match.movecount() < 1000) {
                if (match.turn() == player.HUMAN) {
                    match.humanmove(choice.choose(match.current(), player.HUMAN).lastmove());
                } else {
                    match.machinemove();
                }
                boolean won = match.status() != gamestatus.RUNNING;
                assertEquals(won ? 12 : 13, match.current().vehicles().size());
                match.current().vehicles().forEach(v -> {
                    rushhour.model.vehicle first = defaultboard.create().find(v.id());
                    assertEquals(first.axis(), v.axis());
                    assertEquals(first.length(), v.length());
                    assertTrue(first.row() == v.row() || first.col() == v.col());
                });
            }
        }
    }
}
