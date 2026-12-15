package rushhour.ui;

import java.util.Locale;

/**
 * Converts between the coordinates of the user (column letter and row number, such as "c4") and the
 * row and column indexes of the game engine. Columns after z are aa, ab and so on.
 */
public final class coordinates {

    /** This class has only static methods, so no object is needed. */
    private coordinates() {
    }

    /**
     * Returns the letters of a column.
     *
     * @param col column index from 0
     * @return "a" for 0, "z" for 25, "aa" for 26
     */
    public static String columnname(int col) {
        String name = "";
        int rest = col;
        while (rest >= 0) {
            name = (char) ('a' + rest % 26) + name;
            rest = rest / 26 - 1;
        }
        return name;
    }

    /**
     * Converts a cell name to indexes.
     *
     * @param text for example "c4" or "C4"
     * @return an array with the row index and the column index, both from 0
     * @throws IllegalArgumentException if the text is not a cell name
     */
    public static int[] parse(String text) {
        String cell = text.toLowerCase(Locale.ROOT);
        if (!cell.matches("[a-z]{1,2}[1-9][0-9]{0,3}")) {
            throw new IllegalArgumentException("Wrong cell: " + text + ". Use a form like c4.");
        }
        int col = 0;
        int i = 0;
        while (Character.isLetter(cell.charAt(i))) {
            col = col * 26 + (cell.charAt(i) - 'a' + 1);
            i++;
        }
        return new int[] {Integer.parseInt(cell.substring(i)) - 1, col - 1};
    }
}
