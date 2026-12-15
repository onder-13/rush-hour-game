package rushhour.data;

/** Thrown when a board file has a wrong format. The message explains the mistake. */
public class boardformatexception extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the mistake, written for the user
     */
    public boardformatexception(String message) {
        super(message);
    }
}
