package rushhour.model;

import java.util.Objects;

/**
 * A vehicle on the board. Objects of this class never change: sliding a vehicle creates a new one.
 * Rows and columns are counted from 0, and (row, col) is the top or left end of the vehicle.
 */
public final class vehicle {
    /** The shortest allowed vehicle. A vehicle of length 1 would have no orientation. */
    public static final int MIN_LENGTH = 2;

    private final char id;
    private final int row;
    private final int col;
    private final orientation axis;
    private final int length;

    /**
     * Creates a vehicle.
     *
     * @param id     a letter A-Z or a digit 0-9
     * @param row    row of the top or left end, from 0
     * @param col    column of the top or left end, from 0
     * @param axis   the fixed orientation
     * @param length number of cells, at least 2
     * @throws IllegalArgumentException if the id or the length is not allowed
     */
    public vehicle(char id, int row, int col, orientation axis, int length) {
        if (!isvalidid(id)) {
            throw new IllegalArgumentException("A vehicle id must be a letter A-Z or a digit 0-9.");
        }
        if (length < MIN_LENGTH) {
            throw new IllegalArgumentException("Vehicle " + id + " must be at least "
                    + MIN_LENGTH + " cells long.");
        }
        this.id = id;
        this.row = row;
        this.col = col;
        this.axis = Objects.requireNonNull(axis);
        this.length = length;
    }

    /**
     * Tells whether a character can be used as a vehicle id.
     *
     * @param c the character
     * @return true for A-Z and 0-9
     */
    public static boolean isvalidid(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }

    /**
     * Returns the id.
     *
     * @return a letter or a digit
     */
    public char id() {
        return id;
    }

    /**
     * Returns the first row.
     *
     * @return row index from 0
     */
    public int row() {
        return row;
    }

    /**
     * Returns the first column.
     *
     * @return column index from 0
     */
    public int col() {
        return col;
    }

    /**
     * Returns the orientation.
     *
     * @return HORIZONTAL or VERTICAL
     */
    public orientation axis() {
        return axis;
    }

    /**
     * Returns the length.
     *
     * @return number of cells
     */
    public int length() {
        return length;
    }

    /**
     * Returns the row of the bottom or right end.
     *
     * @return row index from 0
     */
    public int lastrow() {
        return axis == orientation.VERTICAL ? row + length - 1 : row;
    }

    /**
     * Returns the column of the bottom or right end.
     *
     * @return column index from 0
     */
    public int lastcol() {
        return axis == orientation.HORIZONTAL ? col + length - 1 : col;
    }

    /**
     * Tells whether the vehicle covers a cell.
     *
     * @param r row of the cell
     * @param c column of the cell
     * @return true if the cell belongs to the vehicle
     */
    public boolean covers(int r, int c) {
        return r >= row && r <= lastrow() && c >= col && c <= lastcol();
    }

    /**
     * Creates the same vehicle at another place.
     *
     * @param newrow the new first row
     * @param newcol the new first column
     * @return the new vehicle
     */
    public vehicle at(int newrow, int newcol) {
        return new vehicle(id, newrow, newcol, axis, length);
    }

    /**
     * Compares every property of two vehicles.
     *
     * @param other the other object
     * @return true if both are vehicles with the same properties
     */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof vehicle)) {
            return false;
        }
        vehicle v = (vehicle) other;
        return id == v.id && row == v.row && col == v.col && axis == v.axis && length == v.length;
    }

    /**
     * Returns a hash code that matches equals.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, row, col, axis, length);
    }

    /**
     * Returns a short description for messages and tests.
     *
     * @return for example "C(0,2) VERTICAL 3"
     */
    @Override
    public String toString() {
        return id + "(" + row + "," + col + ") " + axis + " " + length;
    }
}
