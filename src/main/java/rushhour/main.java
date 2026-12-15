package rushhour;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Random;
import rushhour.data.boardfile;
import rushhour.data.boardformatexception;
import rushhour.data.boardstore;
import rushhour.data.defaultboard;
import rushhour.engine.randomplayer;
import rushhour.model.board;
import rushhour.ui.commandinterface;

/** Starts the program. */
public final class main {
    private static final Path LOG_FILE = Path.of("logs", "rushhour.log");

    /** This class has only static methods, so no object is needed. */
    private main() {
    }

    /**
     * Starts the command interface.
     *
     * @param args optionally the name of a board file
     * @throws IOException if the keyboard input cannot be read
     */
    public static void main(String[] args) throws IOException {
        try {
            logsetup.start(LOG_FILE);
        } catch (IOException e) {
            System.out.println("Logging is off: " + e.getMessage());
        }
        board start = startboard(args);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        try (boardstore store = openstore()) {
            new commandinterface(in, System.out, start, store, new randomplayer(new Random())).run();
        } catch (SQLException e) {
            System.out.println("The database could not be closed: " + e.getMessage());
        }
    }

    /**
     * Reads the first board from the given file. The default board is used without a valid file.
     *
     * @param args the arguments of the program
     * @return the first board
     */
    static board startboard(String[] args) {
        if (args.length > 0) {
            try {
                return boardfile.read(Path.of(args[0]));
            } catch (IOException | InvalidPathException e) {
                System.out.println("Cannot read " + args[0] + ", the default board is used.");
            } catch (boardformatexception e) {
                System.out.println("Wrong board file, the default board is used. " + e.getMessage());
            }
        }
        return defaultboard.create();
    }

    /**
     * Opens the database.
     *
     * @return the database, or null if it cannot be opened; the program works without saving then
     */
    private static boardstore openstore() {
        try {
            return new boardstore(boardstore.DEFAULT_URL);
        } catch (SQLException e) {
            System.out.println("The database is not available: " + e.getMessage());
            return null;
        }
    }
}
