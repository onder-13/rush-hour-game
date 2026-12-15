package rushhour.engine;

import java.util.List;
import java.util.logging.Logger;
import rushhour.model.board;
import rushhour.model.move;
import rushhour.model.player;

/**
 * One game between the human and the machine. The human makes the first move.
 * The start, every move and the end of the game are written to the log.
 *
 * <p>If a player has no legal move, the turn goes back to the other player. If neither of them can
 * move, the game is a draw.
 */
public class game {
    /** Name of the logger that receives the events of the games. */
    public static final String LOGGER_NAME = "rushhour.game";
    private static final Logger LOG = Logger.getLogger(LOGGER_NAME);

    private final randomplayer machine;
    private board current;
    private player turn;
    private gamestatus status;
    private int movecount;

    /**
     * Starts a game.
     *
     * @param start   the first board
     * @param machine the machine opponent
     * @throws IllegalArgumentException if the board is not playable
     */
    public game(board start, randomplayer machine) {
        List<String> problems = boardvalidator.problems(start);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", problems));
        }
        this.machine = machine;
        this.current = start;
        this.status = gamestatus.RUNNING;
        this.movecount = 0;
        LOG.info("Game started, " + start.rows() + "x" + start.cols() + ", board " + start);
        giveturn(player.HUMAN);
    }

    /**
     * Returns the current board.
     *
     * @return the board
     */
    public board current() {
        return current;
    }

    /**
     * Returns the player who moves next.
     *
     * @return the player
     */
    public player turn() {
        return turn;
    }

    /**
     * Returns the status.
     *
     * @return RUNNING or the result of the game
     */
    public gamestatus status() {
        return status;
    }

    /**
     * Returns how many moves were made by the two players together.
     *
     * @return number of moves
     */
    public int movecount() {
        return movecount;
    }

    /**
     * Makes the move of the human.
     *
     * @param m the move
     * @throws illegalmoveexception  if the move is not allowed; the game does not change then
     * @throws IllegalStateException if the game is over or the machine should move
     */
    public void humanmove(move m) throws illegalmoveexception {
        requireturn(player.HUMAN);
        try {
            finishmove(m, rules.apply(current, player.HUMAN, m));
        } catch (illegalmoveexception e) {
            LOG.info("Rejected move of HUMAN: " + m + " (" + e.getMessage() + ")");
            throw e;
        }
    }

    /**
     * Lets the machine choose and make its move.
     *
     * @return the chosen move
     * @throws IllegalStateException if the game is over or the human should move
     */
    public move machinemove() {
        requireturn(player.MACHINE);
        boardstate next = machine.choose(current, player.MACHINE);
        finishmove(next.lastmove(), next.result());
        return next.lastmove();
    }

    /** Stops a running game without a winner. A finished game does not change. */
    public void abandon() {
        if (status == gamestatus.RUNNING) {
            end(gamestatus.ABANDONED);
        }
    }

    /**
     * Checks that the game is running and it is the turn of the given player.
     *
     * @param who the player who wants to move
     */
    private void requireturn(player who) {
        if (status != gamestatus.RUNNING) {
            throw new IllegalStateException("The game is over.");
        }
        if (turn != who) {
            throw new IllegalStateException("It is not the turn of " + who + ".");
        }
    }

    /**
     * Stores the new board, then ends the game or gives the turn to the other player.
     *
     * @param m    the move that was made
     * @param next the board after the move
     */
    private void finishmove(move m, board next) {
        current = next;
        movecount++;
        LOG.info("Move " + movecount + " " + turn + ": " + m + ", board " + next);
        if (rules.haswon(next, turn)) {
            end(turn == player.HUMAN ? gamestatus.HUMAN_WON : gamestatus.MACHINE_WON);
        } else {
            giveturn(turn.opponent());
        }
    }

    /**
     * Gives the turn to a player, or to the opponent if this player cannot move.
     *
     * @param who the player who should move next
     */
    private void giveturn(player who) {
        turn = who;
        if (!rules.legalmoves(current, who).isEmpty()) {
            return;
        }
        LOG.info(who + " has no legal move");
        turn = who.opponent();
        if (rules.legalmoves(current, turn).isEmpty()) {
            end(gamestatus.DRAW);
        }
    }

    /**
     * Ends the game.
     *
     * @param result the final status
     */
    private void end(gamestatus result) {
        status = result;
        LOG.info("Game over after " + movecount + " move(s): " + result);
    }
}
