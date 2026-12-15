package rushhour.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * Reads and writes boards as .txt files. Example:
 *
 * <pre>
 * # a comment
 * size 4 6
 * exit A right
 * exit B left
 * grid
 * ...C..
 * AA.C..
 * .D....
 * .D..BB
 * </pre>
 *
 * <p>The exit lines are optional. Empty lines and lines that start with # are ignored.
 */
public final class boardfile {

    /** This class has only static methods, so no object is needed. */
    private boardfile() {
    }

    /**
     * Reads a board from a file.
     *
     * @param file the file
     * @return the board
     * @throws IOException          if the file cannot be read
     * @throws boardformatexception if the content is wrong
     */
    public static board read(Path file) throws IOException, boardformatexception {
        return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /**
     * Writes a board to a file. An existing file is replaced.
     *
     * @param file the file
     * @param b    the board
     * @throws IOException if the file cannot be written
     */
    public static void write(Path file, board b) throws IOException {
        Files.write(file, format(b), StandardCharsets.UTF_8);
    }

    /**
     * Converts a board to the lines of a board file.
     *
     * @param b the board
     * @return the lines
     */
    public static List<String> format(board b) {
        List<String> lines = new ArrayList<>();
        lines.add("size " + b.rows() + " " + b.cols());
        for (player who : player.values()) {
            lines.add("exit " + who.hero() + " " + b.exitside(who));
        }
        lines.add("grid");
        for (int row = 0; row < b.rows(); row++) {
            lines.add(b.rowtext(row));
        }
        return lines;
    }

    /**
     * Converts the lines of a board file to a board.
     *
     * @param lines the lines
     * @return the board
     * @throws boardformatexception if the content is wrong
     */
    public static board parse(List<String> lines) throws boardformatexception {
        List<String> content = usefullines(lines);
        board b = null;
        int next = 0;
        while (next < content.size() && !content.get(next).equalsIgnoreCase("grid")) {
            String[] words = content.get(next).split("\\s+");
            if (words[0].equalsIgnoreCase("size") && words.length == 3 && b == null) {
                b = parsesize(words);
            } else if (words[0].equalsIgnoreCase("exit") && words.length == 3 && b != null) {
                b = parseexit(b, words);
            } else {
                throw new boardformatexception("Unexpected line: " + content.get(next));
            }
            next++;
        }
        if (b == null) {
            throw new boardformatexception("The line \"size N M\" is missing.");
        }
        if (next == content.size()) {
            throw new boardformatexception("The line \"grid\" is missing.");
        }
        return parsegrid(b, content.subList(next + 1, content.size()));
    }

    /**
     * Removes comments, empty lines and the invisible mark that Windows Notepad may put at the
     * beginning of a file.
     *
     * @param lines the lines of the file
     * @return the lines that matter, without spaces around them
     */
    private static List<String> usefullines(List<String> lines) {
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            String text = line.replace("﻿", "").trim();
            if (!text.isEmpty() && !text.startsWith("#")) {
                result.add(text);
            }
        }
        return result;
    }

    /**
     * Creates an empty board from a size line.
     *
     * @param words the words of the line: size, N, M
     * @return the empty board
     * @throws boardformatexception if the numbers are wrong
     */
    private static board parsesize(String[] words) throws boardformatexception {
        try {
            return new board(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
        } catch (NumberFormatException e) {
            throw new boardformatexception("The size must be two whole numbers.");
        } catch (IllegalArgumentException e) {
            throw new boardformatexception(e.getMessage());
        }
    }

    /**
     * Sets an exit from an exit line.
     *
     * @param b     the board so far
     * @param words the words of the line: exit, hero car, side
     * @return the board with the exit
     * @throws boardformatexception if the hero car or the side is wrong
     */
    private static board parseexit(board b, String[] words) throws boardformatexception {
        direction side = direction.parse(words[2]);
        for (player who : player.values()) {
            if (words[1].equalsIgnoreCase(String.valueOf(who.hero())) && side != null) {
                return b.withexit(who, side);
            }
        }
        throw new boardformatexception("Wrong exit: " + String.join(" ", words));
    }

    /**
     * Puts the vehicles of the grid lines on an empty board.
     *
     * @param empty the empty board
     * @param grid  the grid lines
     * @return the board with all vehicles
     * @throws boardformatexception if the grid is wrong
     */
    private static board parsegrid(board empty, List<String> grid) throws boardformatexception {
        if (grid.size() != empty.rows()) {
            throw new boardformatexception("The grid must have " + empty.rows() + " rows, but it has "
                    + grid.size() + ".");
        }
        TreeSet<Character> ids = new TreeSet<>();
        for (int row = 0; row < empty.rows(); row++) {
            String text = grid.get(row);
            if (text.length() != empty.cols()) {
                throw new boardformatexception("Row " + (row + 1) + " must have " + empty.cols()
                        + " cells, but it has " + text.length() + ".");
            }
            for (char c : text.toCharArray()) {
                if (vehicle.isvalidid(c)) {
                    ids.add(c);
                } else if (c != board.EMPTY) {
                    throw new boardformatexception("Row " + (row + 1)
                            + " has a wrong character: " + c);
                }
            }
        }
        board result = empty;
        for (char id : ids) {
            result = result.with(findvehicle(grid, id));
        }
        return result;
    }

    /**
     * Finds the cells of one vehicle in the grid.
     *
     * @param grid the grid lines
     * @param id   id of a vehicle that is in the grid
     * @return the vehicle
     * @throws boardformatexception if its cells are not a straight line without gaps
     */
    private static vehicle findvehicle(List<String> grid, char id) throws boardformatexception {
        int count = 0;
        int firstrow = -1;
        int firstcol = -1;
        int lastrow = -1;
        int lastcol = -1;
        for (int row = 0; row < grid.size(); row++) {
            for (int col = 0; col < grid.get(row).length(); col++) {
                if (grid.get(row).charAt(col) == id) {
                    if (count == 0) {
                        firstrow = row;
                        firstcol = col;
                    }
                    lastrow = row;
                    lastcol = col;
                    count++;
                }
            }
        }
        // For a straight line the first and the last cell are exactly count - 1 steps apart,
        // and every cell between them belongs to the vehicle.
        vehicle v = null;
        if (count >= vehicle.MIN_LENGTH && firstrow == lastrow) {
            v = new vehicle(id, firstrow, firstcol, orientation.HORIZONTAL, count);
        } else if (count >= vehicle.MIN_LENGTH && firstcol == lastcol) {
            v = new vehicle(id, firstrow, firstcol, orientation.VERTICAL, count);
        }
        if (v == null || v.lastrow() != lastrow || v.lastcol() != lastcol || !isfilled(grid, v)) {
            throw new boardformatexception("Vehicle " + id + " must be a straight line of at least "
                    + vehicle.MIN_LENGTH + " cells.");
        }
        return v;
    }

    /**
     * Checks that every cell of a vehicle has its id in the grid.
     *
     * @param grid the grid lines
     * @param v    the vehicle
     * @return true if there is no gap
     */
    private static boolean isfilled(List<String> grid, vehicle v) {
        for (int row = v.row(); row <= v.lastrow(); row++) {
            for (int col = v.col(); col <= v.lastcol(); col++) {
                if (grid.get(row).charAt(col) != v.id()) {
                    return false;
                }
            }
        }
        return true;
    }
}
