package rushhour.engine;

/** The status of a game. */
public enum gamestatus {
    /** The game is going on. */
    RUNNING,
    /** Hero car A has left the grid. */
    HUMAN_WON,
    /** Hero car B has left the grid. */
    MACHINE_WON,
    /** Neither player has a legal move. */
    DRAW,
    /** The human stopped the game. */
    ABANDONED
}
