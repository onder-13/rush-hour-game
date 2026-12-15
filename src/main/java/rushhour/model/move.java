package rushhour.model;

import java.util.Objects;

/**
 * One move: either a slide inside the grid, or the winning exit of a hero car.
 * Whether a move is legal on a given board is decided by the rules class.
 */
public final class move {
    private final char id;
    private final direction dir;
    private final int distance;

    /**
     * Creates a move. Use {@link #slide} or {@link #exit} from outside.
     *
     * @param id       id of the moved vehicle
     * @param dir      direction of the slide, null for an exit
     * @param distance number of cells, 0 for an exit
     */
    private move(char id, direction dir, int distance) {
        this.id = id;
        this.dir = dir;
        this.distance = distance;
    }

    /**
     * Creates a slide inside the grid.
     *
     * @param id       id of the vehicle
     * @param dir      direction of the slide
     * @param distance number of cells, at least 1
     * @return the move
     * @throws IllegalArgumentException if the distance is smaller than 1
     */
    public static move slide(char id, direction dir, int distance) {
        if (distance < 1) {
            throw new IllegalArgumentException("A vehicle must move at least 1 cell.");
        }
        return new move(id, Objects.requireNonNull(dir), distance);
    }

    /**
     * Creates the move that takes a hero car out of the grid through its exit.
     *
     * @param id id of the hero car
     * @return the move
     */
    public static move exit(char id) {
        return new move(id, null, 0);
    }

    /**
     * Returns the id of the moved vehicle.
     *
     * @return a letter or a digit
     */
    public char id() {
        return id;
    }

    /**
     * Returns the direction of a slide.
     *
     * @return the direction, or null for an exit
     */
    public direction dir() {
        return dir;
    }

    /**
     * Returns the length of a slide.
     *
     * @return number of cells, or 0 for an exit
     */
    public int distance() {
        return distance;
    }

    /**
     * Tells whether this move leaves the grid.
     *
     * @return true for an exit, false for a slide
     */
    public boolean isexit() {
        return dir == null;
    }

    /**
     * Compares two moves.
     *
     * @param other the other object
     * @return true if both are the same move
     */
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof move)) {
            return false;
        }
        move m = (move) other;
        return id == m.id && dir == m.dir && distance == m.distance;
    }

    /**
     * Returns a hash code that matches equals.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, dir, distance);
    }

    /**
     * Returns the move in the same form as the user types it.
     *
     * @return for example "C down 2" or "A exit"
     */
    @Override
    public String toString() {
        return isexit() ? id + " exit" : id + " " + dir + " " + distance;
    }
}
