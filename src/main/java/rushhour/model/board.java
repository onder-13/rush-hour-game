package rushhour.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * An N x M board with its vehicles and the exit side of each hero car.
 * Objects of this class never change: every change creates a new board. It is therefore impossible
 * to build a board where vehicles overlap or stick out of the grid.
 */
public final class board {
    /** Largest allowed number of rows or columns. */
    public static final int MAX_SIZE = 50;
    /** The character of an empty cell. */
    public static final char EMPTY = '.';

    private final int rows;
    private final int cols;
    private final TreeMap<Character, vehicle> vehicles;
    private final direction humanexit;
    private final direction machineexit;

    /**
     * Creates an empty board. The human exits on the right and the machine on the left.
     *
     * @param rows number of rows (N), from 1 to 50
     * @param cols number of columns (M), from 1 to 50
     * @throws IllegalArgumentException if the size is not allowed
     */
    public board(int rows, int cols) {
        this(rows, cols, new TreeMap<>(), direction.RIGHT, direction.LEFT);
    }

    /**
     * Creates a board from all of its parts.
     *
     * @param rows        number of rows
     * @param cols        number of columns
     * @param vehicles    the vehicles by id
     * @param humanexit   exit side of hero car A
     * @param machineexit exit side of hero car B
     */
    private board(int rows, int cols, TreeMap<Character, vehicle> vehicles,
                  direction humanexit, direction machineexit) {
        if (rows < 1 || cols < 1 || rows > MAX_SIZE || cols > MAX_SIZE) {
            throw new IllegalArgumentException("The board size must be between 1 and "
                    + MAX_SIZE + " in both directions.");
        }
        this.rows = rows;
        this.cols = cols;
        this.vehicles = vehicles;
        this.humanexit = Objects.requireNonNull(humanexit);
        this.machineexit = Objects.requireNonNull(machineexit);
    }

    /**
     * Returns the number of rows (N).
     *
     * @return number of rows
     */
    public int rows() {
        return rows;
    }

    /**
     * Returns the number of columns (M).
     *
     * @return number of columns
     */
    public int cols() {
        return cols;
    }

    /**
     * Returns all vehicles, ordered by id.
     *
     * @return a new list
     */
    public List<vehicle> vehicles() {
        return new ArrayList<>(vehicles.values());
    }

    /**
     * Finds a vehicle by its id.
     *
     * @param id the id
     * @return the vehicle, or null if it is not on the board
     */
    public vehicle find(char id) {
        return vehicles.get(id);
    }

    /**
     * Returns the exit side of a player's hero car. The exact exit cell is the end of the row or
     * column of the hero car on this side, because a hero car never leaves its row or column.
     *
     * @param who the player
     * @return the side of the grid
     */
    public direction exitside(player who) {
        return who == player.HUMAN ? humanexit : machineexit;
    }

    /**
     * Tells whether a cell is on the board.
     *
     * @param row row index
     * @param col column index
     * @return true if the cell exists
     */
    public boolean inside(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    /**
     * Returns the content of a cell.
     *
     * @param row row index
     * @param col column index
     * @return the id of the vehicle in the cell, or EMPTY
     */
    public char cell(int row, int col) {
        for (vehicle v : vehicles.values()) {
            if (v.covers(row, col)) {
                return v.id();
            }
        }
        return EMPTY;
    }

    /**
     * Returns one row as text.
     *
     * @param row row index
     * @return one character for each column, for example "AAC...D..F.."
     */
    public String rowtext(int row) {
        StringBuilder text = new StringBuilder();
        for (int col = 0; col < cols; col++) {
            text.append(cell(row, col));
        }
        return text.toString();
    }

    /**
     * Creates a board with one more vehicle.
     *
     * @param v the vehicle to add
     * @return the new board
     * @throws IllegalArgumentException if the id is used, or the vehicle does not fit
     */
    public board with(vehicle v) {
        if (vehicles.containsKey(v.id())) {
            throw new IllegalArgumentException("There is already a vehicle " + v.id() + ".");
        }
        // compare the length first, so that a huge length cannot overflow in lastrow/lastcol
        if (v.length() > Math.max(rows, cols)
                || !inside(v.row(), v.col()) || !inside(v.lastrow(), v.lastcol())) {
            throw new IllegalArgumentException("Vehicle " + v.id() + " does not fit in the grid.");
        }
        for (vehicle other : vehicles.values()) {
            if (v.row() <= other.lastrow() && other.row() <= v.lastrow()
                    && v.col() <= other.lastcol() && other.col() <= v.lastcol()) {
                throw new IllegalArgumentException("Vehicle " + v.id() + " overlaps vehicle "
                        + other.id() + ".");
            }
        }
        TreeMap<Character, vehicle> copy = new TreeMap<>(vehicles);
        copy.put(v.id(), v);
        return new board(rows, cols, copy, humanexit, machineexit);
    }

    /**
     * Creates a board without a vehicle.
     *
     * @param id id of the vehicle to remove
     * @return the new board
     * @throws IllegalArgumentException if there is no such vehicle
     */
    public board without(char id) {
        if (!vehicles.containsKey(id)) {
            throw new IllegalArgumentException("There is no vehicle " + id + ".");
        }
        TreeMap<Character, vehicle> copy = new TreeMap<>(vehicles);
        copy.remove(id);
        return new board(rows, cols, copy, humanexit, machineexit);
    }

    /**
     * Creates a board with another exit side for one player.
     *
     * @param who  the player
     * @param side the new exit side
     * @return the new board
     */
    public board withexit(player who, direction side) {
        if (who == player.HUMAN) {
            return new board(rows, cols, vehicles, side, machineexit);
        }
        return new board(rows, cols, vehicles, humanexit, side);
    }

    /**
     * Counts the contiguous empty cells next to a vehicle.
     *
     * @param v   a vehicle of this board
     * @param dir the direction to look at
     * @return number of cells the vehicle can slide, 0 if the direction does not fit its axis
     */
    public int freecells(vehicle v, direction dir) {
        if (dir.axis() != v.axis()) {
            return 0;
        }
        boolean forward = dir.rowstep() + dir.colstep() > 0;
        int row = (forward ? v.lastrow() : v.row()) + dir.rowstep();
        int col = (forward ? v.lastcol() : v.col()) + dir.colstep();
        int count = 0;
        while (inside(row, col) && cell(row, col) == EMPTY) {
            count++;
            row += dir.rowstep();
            col += dir.colstep();
        }
        return count;
    }

    /**
     * Counts all cells between a vehicle and one side of the grid, empty or not.
     *
     * @param v   a vehicle of this board
     * @param dir the side
     * @return number of cells
     */
    public int cellstoedge(vehicle v, direction dir) {
        switch (dir) {
            case LEFT:
                return v.col();
            case RIGHT:
                return cols - 1 - v.lastcol();
            case UP:
                return v.row();
            default:
                return rows - 1 - v.lastrow();
        }
    }

    /**
     * Compares size, exits and vehicles.
     *
     * @param other the other object
     * @return true if both boards are the same
     */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof board)) {
            return false;
        }
        board b = (board) other;
        return rows == b.rows && cols == b.cols && humanexit == b.humanexit
                && machineexit == b.machineexit && vehicles.equals(b.vehicles);
    }

    /**
     * Returns a hash code that matches equals.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(rows, cols, humanexit, machineexit, vehicles);
    }

    /**
     * Returns the whole grid in one line, used in the log file.
     *
     * @return the rows separated by "/"
     */
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < rows; row++) {
            if (row > 0) {
                text.append('/');
            }
            text.append(rowtext(row));
        }
        return text.toString();
    }
}
