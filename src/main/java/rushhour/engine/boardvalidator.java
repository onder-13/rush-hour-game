package rushhour.engine;

import java.util.ArrayList;
import java.util.List;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/** Checks whether an edited board is ready for a game. */
public final class boardvalidator {

    /** This class has only static methods, so no object is needed. */
    private boardvalidator() {
    }

    /**
     * Lists the reasons why a board cannot be played.
     *
     * @param b the board
     * @return messages for the user, empty if the board is playable
     */
    public static List<String> problems(board b) {
        List<String> problems = new ArrayList<>();
        for (player who : player.values()) {
            vehicle hero = b.find(who.hero());
            direction side = b.exitside(who);
            if (hero == null) {
                problems.add("Hero car " + who.hero() + " is missing.");
            } else if (hero.axis() != side.axis()) {
                problems.add("Hero car " + who.hero() + " can never reach its exit on the "
                        + side + " side, because it is " + describe(hero.axis()) + ".");
            } else {
                for (vehicle v : b.vehicles()) {
                    if (blocksforever(b, hero, side, v)) {
                        problems.add("Vehicle " + v.id() + " blocks the exit of hero car "
                                + who.hero() + " forever.");
                    }
                }
            }
        }
        return problems;
    }

    /**
     * Tells whether a vehicle stands between a hero car and its exit and can never leave this way.
     * That is true for a vehicle on the same axis, and for a crossing vehicle that is too long to
     * fit on either side of the hero car's lane.
     *
     * @param b    the board
     * @param hero the hero car
     * @param side exit side of the hero car
     * @param v    the other vehicle
     * @return true if the hero car can never pass
     */
    private static boolean blocksforever(board b, vehicle hero, direction side, vehicle v) {
        boolean horizontal = hero.axis() == orientation.HORIZONTAL;
        int ahead = horizontal ? (v.col() - hero.col()) * side.colstep()
                : (v.row() - hero.row()) * side.rowstep();
        if (ahead <= 0) {
            return false; // behind the hero car, or the hero car itself
        }
        int lane = horizontal ? hero.row() : hero.col();
        if (v.axis() == hero.axis()) {
            return lane == (horizontal ? v.row() : v.col());
        }
        int lanes = horizontal ? b.rows() : b.cols();
        return v.length() > lane && v.length() > lanes - 1 - lane;
    }

    /**
     * Returns the everyday word for an orientation.
     *
     * @param axis the orientation
     * @return "horizontal" or "vertical"
     */
    private static String describe(orientation axis) {
        return axis == orientation.HORIZONTAL ? "horizontal" : "vertical";
    }
}
