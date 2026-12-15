package rushhour.editor;

import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * The board editor. It holds the board that is being edited and remembers unsaved changes.
 * A change that is not possible throws IllegalArgumentException and leaves the board as it was.
 */
public class boardeditor {
    private board current;
    private boolean changed;

    /**
     * Creates an editor.
     *
     * @param start the first board
     */
    public boardeditor(board start) {
        current = start;
        changed = false;
    }

    /**
     * Returns the edited board.
     *
     * @return the board
     */
    public board current() {
        return current;
    }

    /**
     * Tells whether there are changes that were not saved.
     *
     * @return true if the board was changed since it was opened or saved
     */
    public boolean changed() {
        return changed;
    }

    /** Remembers that the current board has been saved. */
    public void marksaved() {
        changed = false;
    }

    /**
     * Replaces the board with another one, for example with a loaded one.
     *
     * @param b the new board
     */
    public void open(board b) {
        current = b;
        changed = false;
    }

    /**
     * Starts an empty board.
     *
     * @param rows number of rows
     * @param cols number of columns
     */
    public void create(int rows, int cols) {
        change(new board(rows, cols));
    }

    /**
     * Adds a vehicle.
     *
     * @param id     id of the new vehicle
     * @param row    first row, from 0
     * @param col    first column, from 0
     * @param axis   orientation
     * @param length number of cells
     */
    public void add(char id, int row, int col, orientation axis, int length) {
        change(current.with(new vehicle(id, row, col, axis, length)));
    }

    /**
     * Removes a vehicle.
     *
     * @param id id of the vehicle
     */
    public void remove(char id) {
        change(current.without(id));
    }

    /**
     * Puts an existing vehicle to another place. The editor may put it anywhere, it need not slide.
     *
     * @param id  id of the vehicle
     * @param row new first row, from 0
     * @param col new first column, from 0
     */
    public void place(char id, int row, int col) {
        board rest = current.without(id);
        change(rest.with(current.find(id).at(row, col)));
    }

    /**
     * Sets the exit side of a hero car.
     *
     * @param who  owner of the hero car
     * @param side the side of the grid
     */
    public void setexit(player who, direction side) {
        change(current.withexit(who, side));
    }

    /**
     * Stores a changed board.
     *
     * @param b the new board
     */
    private void change(board b) {
        current = b;
        changed = true;
    }
}
