package rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * Exhaustive test of the rules. It builds every 3 x 4 board that has both hero cars (length 2) and
 * one neutral vehicle of any length, with every exit side, and tries every imaginable move on it.
 * The expected result comes from a separate simulation that moves the vehicle cell by cell on a
 * plain character grid and does not use the rules class.
 */
class exhaustiverulestest {
    private static final int ROWS = 3;
    private static final int COLS = 4;

    /** Compares the rules with the simulation on every board and for both players. */
    @Test
    void rulesmatchsimulationoneveryboard() {
        int boards = 0;
        for (board b : allboards()) {
            boards++;
            for (player who : player.values()) {
                compare(b, who);
            }
        }
        // 2396 ways to place the three vehicles without overlapping, times 4 exit sides
        assertEquals(2396 * 4, boards);
    }

    /**
     * Compares the rules with the simulation on one board.
     *
     * @param b   the board
     * @param who the player who moves
     */
    private void compare(board b, player who) {
        Set<move> expectedmoves = new HashSet<>();
        for (char id : new char[] {'A', 'B', 'C', 'Z'}) {
            for (direction dir : direction.values()) {
                for (int distance = 1; distance <= COLS + 1; distance++) {
                    compareone(b, who, move.slide(id, dir, distance),
                            simulateslide(b, id, dir, distance), expectedmoves);
                }
            }
            compareone(b, who, move.exit(id), simulateexit(b, who, id), expectedmoves);
        }

        List<move> moves = rules.legalmoves(b, who);
        assertEquals(expectedmoves, new HashSet<>(moves), () -> "moves of " + who + " on " + b);
        assertEquals(expectedmoves.size(), moves.size(), "a move is listed twice");

        Set<board> results = new HashSet<>();
        for (boardstate state : rules.reachablestates(b, who)) {
            results.add(state.result());
            assertEquals(state.lastmove().isexit(), rules.haswon(state.result(), who));
        }
        assertEquals(expectedmoves.size(), results.size(), "every move must give another state");
    }

    /**
     * Compares the rules with the simulation for one move.
     *
     * @param b        the board
     * @param who      the player who moves
     * @param m        the move
     * @param expected the grid after the move, or null if the move is illegal
     * @param legal    the move is added to this set if it is legal
     */
    private void compareone(board b, player who, move m, String expected, Set<move> legal) {
        String before = b.toString();
        String actual;
        try {
            actual = rules.apply(b, who, m).toString();
        } catch (illegalmoveexception e) {
            actual = null;
        }
        assertEquals(expected, actual, () -> who + " " + m + " on " + b);
        assertEquals(before, b.toString(), "the original board must not change");
        if (expected != null) {
            legal.add(m);
        }
    }

    /**
     * Moves a vehicle inside the grid, cell by cell.
     *
     * @param b        the board
     * @param id       the vehicle
     * @param dir      the direction
     * @param distance number of cells
     * @return the grid after the move, or null if it is not possible
     */
    private String simulateslide(board b, char id, direction dir, int distance) {
        List<int[]> cells = cellsof(b, id);
        if (cells.isEmpty() || !isalong(cells, dir)) {
            return null;
        }
        for (int step = 1; step <= distance; step++) {
            for (int[] cell : cells) {
                cell[0] += dir.rowstep();
                cell[1] += dir.colstep();
                if (!isongrid(cell) || !isfree(b, cell, id)) {
                    return null;
                }
            }
        }
        return drawwith(b, id, cells);
    }

    /**
     * Moves a vehicle out of the grid, cell by cell.
     *
     * @param b   the board
     * @param who the player who moves
     * @param id  the vehicle
     * @return the grid without the vehicle, or null if it is not possible
     */
    private String simulateexit(board b, player who, char id) {
        direction dir = b.exitside(who);
        List<int[]> cells = cellsof(b, id);
        boolean own = (who == player.HUMAN && id == 'A') || (who == player.MACHINE && id == 'B');
        if (!own || !isalong(cells, dir)) {
            return null;
        }
        boolean visible = true;
        while (visible) {
            visible = false;
            for (int[] cell : cells) {
                cell[0] += dir.rowstep();
                cell[1] += dir.colstep();
                if (isongrid(cell)) {
                    visible = true;
                    if (!isfree(b, cell, id)) {
                        return null;
                    }
                }
            }
        }
        return drawwith(b, id, new ArrayList<>());
    }

    /**
     * Collects the cells of a vehicle from the text of the board.
     *
     * @param b  the board
     * @param id the vehicle
     * @return row and column of every cell
     */
    private List<int[]> cellsof(board b, char id) {
        List<int[]> cells = new ArrayList<>();
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (b.rowtext(row).charAt(col) == id) {
                    cells.add(new int[] {row, col});
                }
            }
        }
        return cells;
    }

    /**
     * Tells whether a vehicle lies along a direction.
     *
     * @param cells the cells of the vehicle
     * @param dir   the direction
     * @return true if the vehicle can slide that way
     */
    private boolean isalong(List<int[]> cells, direction dir) {
        boolean samerow = cells.get(0)[0] == cells.get(1)[0];
        return samerow == (dir == direction.LEFT || dir == direction.RIGHT);
    }

    /**
     * Tells whether a cell is on the grid.
     *
     * @param cell row and column
     * @return true if it is on the grid
     */
    private boolean isongrid(int[] cell) {
        return cell[0] >= 0 && cell[0] < ROWS && cell[1] >= 0 && cell[1] < COLS;
    }

    /**
     * Tells whether a vehicle may stand on a cell.
     *
     * @param b    the board
     * @param cell row and column
     * @param id   the vehicle
     * @return true if the cell is empty or belongs to the same vehicle
     */
    private boolean isfree(board b, int[] cell, char id) {
        char content = b.rowtext(cell[0]).charAt(cell[1]);
        return content == '.' || content == id;
    }

    /**
     * Draws the board with one vehicle at a new place.
     *
     * @param b     the board
     * @param id    the vehicle
     * @param cells the new cells of the vehicle
     * @return the rows separated by "/"
     */
    private String drawwith(board b, char id, List<int[]> cells) {
        char[][] grid = new char[ROWS][];
        for (int row = 0; row < ROWS; row++) {
            grid[row] = b.rowtext(row).replace(id, '.').toCharArray();
        }
        for (int[] cell : cells) {
            grid[cell[0]][cell[1]] = id;
        }
        List<String> rows = new ArrayList<>();
        for (char[] row : grid) {
            rows.add(new String(row));
        }
        return String.join("/", rows);
    }

    /**
     * Builds all boards of the test.
     *
     * @return the boards
     */
    private List<board> allboards() {
        List<board> boards = new ArrayList<>();
        for (vehicle a : placements('A', 2)) {
            for (vehicle b : placements('B', 2)) {
                for (vehicle c : placements('C', COLS)) {
                    board full;
                    try {
                        full = new board(ROWS, COLS).with(a).with(b).with(c);
                    } catch (IllegalArgumentException e) {
                        continue; // the vehicles overlap
                    }
                    for (direction side : direction.values()) {
                        direction otherside = direction.values()[3 - side.ordinal()];
                        boards.add(full.withexit(player.HUMAN, side)
                                .withexit(player.MACHINE, otherside));
                    }
                }
            }
        }
        return boards;
    }

    /**
     * Lists every place of a vehicle on the empty grid.
     *
     * @param id        id of the vehicle
     * @param maxlength the longest length to use
     * @return the vehicles
     */
    private List<vehicle> placements(char id, int maxlength) {
        List<vehicle> result = new ArrayList<>();
        for (int length = 2; length <= maxlength; length++) {
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    if (col + length <= COLS) {
                        result.add(new vehicle(id, row, col, orientation.HORIZONTAL, length));
                    }
                    if (row + length <= ROWS) {
                        result.add(new vehicle(id, row, col, orientation.VERTICAL, length));
                    }
                }
            }
        }
        return result;
    }
}
