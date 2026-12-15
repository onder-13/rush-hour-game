package rushhour.engine;

import rushhour.model.board;
import rushhour.model.move;

/** One element of the state space: a board reachable in one turn, and the move that leads to it. */
public final class boardstate {
    private final move lastmove;
    private final board result;

    /**
     * Creates a state.
     *
     * @param lastmove the move that was made
     * @param result   the board after the move
     */
    public boardstate(move lastmove, board result) {
        this.lastmove = lastmove;
        this.result = result;
    }

    /**
     * Returns the move that leads to this state.
     *
     * @return the move
     */
    public move lastmove() {
        return lastmove;
    }

    /**
     * Returns the board of this state.
     *
     * @return the board after the move
     */
    public board result() {
        return result;
    }
}
