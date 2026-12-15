package rushhour.model;

import java.util.Locale;

/** A sliding direction. It is also used to name the side of the grid where a hero car exits. */
public enum direction {
    /** Towards smaller column indexes. */
    LEFT(0, -1),
    /** Towards larger column indexes. */
    RIGHT(0, 1),
    /** Towards smaller row indexes. */
    UP(-1, 0),
    /** Towards larger row indexes. */
    DOWN(1, 0);

    private final int rowstep;
    private final int colstep;

    /**
     * Creates a direction.
     *
     * @param rowstep change of the row index for one step
     * @param colstep change of the column index for one step
     */
    direction(int rowstep, int colstep) {
        this.rowstep = rowstep;
        this.colstep = colstep;
    }

    /**
     * Returns the row change of one step.
     *
     * @return -1, 0 or 1
     */
    public int rowstep() {
        return rowstep;
    }

    /**
     * Returns the column change of one step.
     *
     * @return -1, 0 or 1
     */
    public int colstep() {
        return colstep;
    }

    /**
     * Returns the orientation a vehicle must have to slide in this direction.
     *
     * @return HORIZONTAL for LEFT and RIGHT, VERTICAL for UP and DOWN
     */
    public orientation axis() {
        return rowstep == 0 ? orientation.HORIZONTAL : orientation.VERTICAL;
    }

    /**
     * Converts a word such as "left" to a direction, ignoring upper and lower case.
     *
     * @param word the word to convert
     * @return the direction, or null if the word is not a direction
     */
    public static direction parse(String word) {
        for (direction d : values()) {
            if (d.name().equalsIgnoreCase(word)) {
                return d;
            }
        }
        return null;
    }

    /**
     * Returns the lowercase name, as it is shown to the user.
     *
     * @return for example "left"
     */
    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
