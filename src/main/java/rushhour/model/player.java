package rushhour.model;

/** The two players. Each of them owns one hero car. */
public enum player {
    /** The human user, owner of hero car A. */
    HUMAN('A'),
    /** The machine opponent, owner of hero car B. */
    MACHINE('B');

    private final char hero;

    /**
     * Creates a player.
     *
     * @param hero id of the hero car of the player
     */
    player(char hero) {
        this.hero = hero;
    }

    /**
     * Returns the id of the player's hero car.
     *
     * @return 'A' or 'B'
     */
    public char hero() {
        return hero;
    }

    /**
     * Returns the other player.
     *
     * @return MACHINE for HUMAN, HUMAN for MACHINE
     */
    public player opponent() {
        return this == HUMAN ? MACHINE : HUMAN;
    }
}
