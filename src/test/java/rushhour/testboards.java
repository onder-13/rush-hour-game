package rushhour;

import java.util.ArrayList;
import java.util.List;
import rushhour.data.boardfile;
import rushhour.data.boardformatexception;
import rushhour.model.board;

/** Helper of the tests: it builds boards from drawings. */
public final class testboards {

    /** This class has only static methods, so no object is needed. */
    private testboards() {
    }

    /**
     * Builds a board with the usual exits: A on the right, B on the left.
     *
     * @param rows the rows of the drawing
     * @return the board
     */
    public static board of(String... rows) {
        List<String> lines = new ArrayList<>();
        lines.add("size " + rows.length + " " + rows[0].length());
        lines.add("grid");
        lines.addAll(List.of(rows));
        try {
            return boardfile.parse(lines);
        } catch (boardformatexception e) {
            throw new IllegalArgumentException(e);
        }
    }
}
