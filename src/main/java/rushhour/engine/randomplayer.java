package rushhour.engine;

import java.util.List;
import java.util.Random;
import rushhour.model.board;
import rushhour.model.player;

/** The machine opponent: it picks one of the reachable states with uniform probability. */
public class randomplayer {
    private final Random random;

    /**
     * Creates the opponent.
     *
     * @param random source of random numbers; tests can pass one with a fixed seed
     */
    public randomplayer(Random random) {
        this.random = random;
    }

    /**
     * Chooses the next state.
     *
     * @param b   the current board
     * @param who the player for whom the choice is made
     * @return one reachable state, or null if there is no legal move
     */
    public boardstate choose(board b, player who) {
        List<boardstate> states = rules.reachablestates(b, who);
        if (states.isEmpty()) {
            return null;
        }
        return states.get(random.nextInt(states.size()));
    }
}
