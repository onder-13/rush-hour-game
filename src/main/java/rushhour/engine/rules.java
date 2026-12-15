package rushhour.engine;

import java.util.ArrayList;
import java.util.List;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * The rules of the two-player Rush Hour game.
 * Both players may slide any vehicle inside the grid, but only the owner may take a hero car out.
 */
public final class rules {

    /** This class has only static methods, so no object is needed. */
    private rules() {
    }

    /**
     * Checks a move.
     *
     * @param b   the current board
     * @param who the player who wants to move
     * @param m   the move
     * @throws illegalmoveexception if the move is not allowed
     */
    public static void check(board b, player who, move m) throws illegalmoveexception {
        vehicle v = b.find(m.id());
        if (v == null) {
            throw new illegalmoveexception("There is no vehicle " + m.id() + " on the board.");
        }
        if (m.isexit()) {
            checkexit(b, who, v);
            return;
        }
        if (m.dir().axis() != v.axis()) {
            throw new illegalmoveexception("Vehicle " + v.id() + " cannot move " + m.dir() + ".");
        }
        int free = b.freecells(v, m.dir());
        if (m.distance() > free) {
            throw new illegalmoveexception("Vehicle " + v.id() + " can move at most " + free
                    + " cell(s) " + m.dir() + ".");
        }
    }

    /**
     * Checks whether a player may take a vehicle out of the grid.
     *
     * @param b   the current board
     * @param who the player who wants to move
     * @param v   the vehicle
     * @throws illegalmoveexception if the exit is not allowed
     */
    private static void checkexit(board b, player who, vehicle v) throws illegalmoveexception {
        if (v.id() != who.hero()) {
            throw new illegalmoveexception("You can only exit with your own hero car "
                    + who.hero() + ".");
        }
        direction side = b.exitside(who);
        if (side.axis() != v.axis() || b.freecells(v, side) < b.cellstoedge(v, side)) {
            throw new illegalmoveexception("The way of " + v.id() + " to its exit on the " + side
                    + " side is not clear.");
        }
    }

    /**
     * Makes a move on a board. The original board does not change.
     *
     * @param b   the current board
     * @param who the player who moves
     * @param m   the move
     * @return the board after the move; after an exit the hero car is no longer on it
     * @throws illegalmoveexception if the move is not allowed
     */
    public static board apply(board b, player who, move m) throws illegalmoveexception {
        check(b, who, m);
        board rest = b.without(m.id());
        if (m.isexit()) {
            return rest;
        }
        vehicle v = b.find(m.id());
        return rest.with(v.at(v.row() + m.dir().rowstep() * m.distance(),
                v.col() + m.dir().colstep() * m.distance()));
    }

    /**
     * Lists every legal move of a player.
     *
     * @param b   the current board
     * @param who the player who moves
     * @return all slides of all vehicles, and the exit if it is possible
     */
    public static List<move> legalmoves(board b, player who) {
        List<move> moves = new ArrayList<>();
        for (vehicle v : b.vehicles()) {
            for (direction dir : direction.values()) {
                int free = b.freecells(v, dir);
                for (int distance = 1; distance <= free; distance++) {
                    moves.add(move.slide(v.id(), dir, distance));
                }
            }
        }
        move exit = move.exit(who.hero());
        try {
            check(b, who, exit);
            moves.add(exit);
        } catch (illegalmoveexception e) {
            // the way out is blocked, so the exit is not in the list
        }
        return moves;
    }

    /**
     * Generates the state space of one turn: every board the player can reach with one move.
     *
     * @param b   the current board
     * @param who the player who moves
     * @return the reachable states, one for each legal move
     */
    public static List<boardstate> reachablestates(board b, player who) {
        List<boardstate> states = new ArrayList<>();
        for (move m : legalmoves(b, who)) {
            try {
                states.add(new boardstate(m, apply(b, who, m)));
            } catch (illegalmoveexception e) {
                throw new IllegalStateException("A generated move must be legal: " + m, e);
            }
        }
        return states;
    }

    /**
     * Tells whether a player has won: the hero car of the player has left the grid.
     *
     * @param b   the board
     * @param who the player
     * @return true if the hero car is not on the board any more
     */
    public static boolean haswon(board b, player who) {
        return b.find(who.hero()) == null;
    }
}
