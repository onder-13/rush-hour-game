package rushhour.data;

import rushhour.model.board;
import rushhour.model.orientation;
import rushhour.model.vehicle;

/** The hardcoded board that is used when no valid board file is given. */
public final class defaultboard {

    /** This class has only static methods, so no object is needed. */
    private defaultboard() {
    }

    /**
     * Creates the default 6 x 12 board.
     *
     * <pre>
     * ..C...D..EE.
     * AAC...D..F..
     * ..C.GG...F.H
     * .II..J...F.H
     * .K...J..L.BB
     * .K.MMM..L...
     * </pre>
     *
     * @return the board
     */
    public static board create() {
        return new board(6, 12)
                .with(new vehicle('A', 1, 0, orientation.HORIZONTAL, 2))
                .with(new vehicle('B', 4, 10, orientation.HORIZONTAL, 2))
                .with(new vehicle('C', 0, 2, orientation.VERTICAL, 3))
                .with(new vehicle('D', 0, 6, orientation.VERTICAL, 2))
                .with(new vehicle('E', 0, 9, orientation.HORIZONTAL, 2))
                .with(new vehicle('F', 1, 9, orientation.VERTICAL, 3))
                .with(new vehicle('G', 2, 4, orientation.HORIZONTAL, 2))
                .with(new vehicle('H', 2, 11, orientation.VERTICAL, 2))
                .with(new vehicle('I', 3, 1, orientation.HORIZONTAL, 2))
                .with(new vehicle('J', 3, 5, orientation.VERTICAL, 2))
                .with(new vehicle('K', 4, 1, orientation.VERTICAL, 2))
                .with(new vehicle('L', 4, 8, orientation.VERTICAL, 2))
                .with(new vehicle('M', 5, 3, orientation.HORIZONTAL, 3));
    }
}
