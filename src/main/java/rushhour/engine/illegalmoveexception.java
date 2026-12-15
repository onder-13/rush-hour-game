package rushhour.engine;

/** Thrown when a player tries a move that breaks the rules. The message explains the reason. */
public class illegalmoveexception extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the reason, written for the user
     */
    public illegalmoveexception(String message) {
        super(message);
    }
}
