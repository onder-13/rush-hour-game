package rushhour.ui;

import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * Draws a board with text characters. The arrows {@code < > ^ v} in the frame show the exits.
 */
public final class boardprinter {

    /** This class has only static methods, so no object is needed. */
    private boardprinter() {
    }

    /**
     * Draws a board.
     *
     * @param b the board
     * @return the drawing, several lines
     */
    public static String draw(board b) {
        StringBuilder text = new StringBuilder("    ");
        for (int col = 0; col < b.cols(); col++) {
            text.append(String.format("%3s", coordinates.columnname(col)));
        }
        text.append('\n').append(frame(b, direction.UP));
        for (int row = 0; row < b.rows(); row++) {
            text.append(String.format("%2d ", row + 1));
            text.append(isexit(b, direction.LEFT, row) ? '<' : '|');
            for (int col = 0; col < b.cols(); col++) {
                text.append("  ").append(b.cell(row, col));
            }
            text.append("  ").append(isexit(b, direction.RIGHT, row) ? '>' : '|').append('\n');
        }
        return text.append(frame(b, direction.DOWN)).toString();
    }

    /**
     * Draws the top or the bottom line of the frame.
     *
     * @param b    the board
     * @param side UP or DOWN
     * @return one line
     */
    private static String frame(board b, direction side) {
        StringBuilder text = new StringBuilder("   +");
        for (int col = 0; col < b.cols(); col++) {
            text.append("--");
            if (isexit(b, side, col)) {
                text.append(side == direction.UP ? '^' : 'v');
            } else {
                text.append('-');
            }
        }
        return text.append("--+\n").toString();
    }

    /**
     * Tells whether a hero car exits at a given point of the frame.
     *
     * @param b    the board
     * @param side side of the frame
     * @param lane row index for LEFT and RIGHT, column index for UP and DOWN
     * @return true if there is an exit
     */
    private static boolean isexit(board b, direction side, int lane) {
        for (player who : player.values()) {
            vehicle hero = b.find(who.hero());
            if (hero != null && b.exitside(who) == side && hero.axis() == side.axis()
                    && lane == (side.rowstep() == 0 ? hero.row() : hero.col())) {
                return true;
            }
        }
        return false;
    }
}
