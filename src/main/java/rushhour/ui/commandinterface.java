package rushhour.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import rushhour.data.boardfile;
import rushhour.data.boardformatexception;
import rushhour.data.boardstore;
import rushhour.data.defaultboard;
import rushhour.editor.boardeditor;
import rushhour.engine.boardvalidator;
import rushhour.engine.game;
import rushhour.engine.gamestatus;
import rushhour.engine.illegalmoveexception;
import rushhour.engine.randomplayer;
import rushhour.engine.rules;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.move;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/** The command interface: it reads commands, calls the editor or the game, and prints the result. */
public class commandinterface {
    private static final String HELP = String.join("\n",
            "Board editor:",
            "  show                     draw the board",
            "  new ROWS COLS            start an empty board, for example: new 6 12",
            "  add ID CELL h|v LENGTH   add a vehicle, for example: add C c1 v 3",
            "                           A is your hero car, B is the hero car of the machine",
            "  place ID CELL            put a vehicle to another cell",
            "  remove ID                remove a vehicle",
            "  setexit A|B SIDE         exit side: left, right, up or down",
            "  check                    check whether the board can be played",
            "  default                  open the built-in board",
            "Database:",
            "  save NAME, load NAME, delete NAME, list",
            "Text files:",
            "  import FILE, export FILE",
            "Other:",
            "  play                     start a game on this board",
            "  help, quit");
    private static final String GAME_HELP = String.join("\n",
            "Your hero car is A. Take it out through its exit before the machine does this with B.",
            "  ID DIRECTION CELLS   slide any vehicle, for example: C down 2",
            "  A exit               leave the grid and win, if the way is clear",
            "  moves                list your legal moves",
            "  show, help",
            "  quit                 stop the game");

    private final BufferedReader in;
    private final PrintStream out;
    private final boardeditor editor;
    private final boardstore store;
    private final randomplayer machine;
    private boolean running;

    /**
     * Creates the interface.
     *
     * @param in      source of the commands
     * @param out     place of the answers
     * @param start   the first board
     * @param store   the database, or null if it is not available
     * @param machine the machine opponent
     */
    public commandinterface(BufferedReader in, PrintStream out, board start, boardstore store,
                            randomplayer machine) {
        this.in = in;
        this.out = out;
        this.editor = new boardeditor(start);
        this.store = store;
        this.machine = machine;
    }

    /**
     * Reads and executes commands until the user quits or the input ends.
     *
     * @throws IOException if the input cannot be read
     */
    public void run() throws IOException {
        out.println("Two-player Rush Hour. Type help for the commands, or play to start.");
        show(editor.current());
        running = true;
        while (running) {
            String line = ask("rushhour> ");
            if (line == null) {
                running = false;
            } else if (!line.isEmpty()) {
                try {
                    execute(line);
                } catch (IllegalArgumentException e) {
                    out.println(e.getMessage());
                } catch (SQLException e) {
                    out.println("Database error: " + e.getMessage());
                }
            }
        }
        out.println("Bye.");
    }

    /**
     * Prints a question and reads the answer.
     *
     * @param prompt the question
     * @return the answer without spaces around it, or null at the end of the input
     * @throws IOException if the input cannot be read
     */
    private String ask(String prompt) throws IOException {
        out.print(prompt);
        out.flush();
        String line = in.readLine();
        return line == null ? null : line.trim();
    }

    /**
     * Asks a yes or no question.
     *
     * @param question the question
     * @return true only if the answer is y or yes
     * @throws IOException if the input cannot be read
     */
    private boolean confirm(String question) throws IOException {
        String answer = ask(question + " (y/n) ");
        return answer != null && (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes"));
    }

    /**
     * Asks before unsaved changes would be lost.
     *
     * @return true if there are no unsaved changes or the user does not need them
     * @throws IOException if the input cannot be read
     */
    private boolean maydiscard() throws IOException {
        return !editor.changed() || confirm("The board has unsaved changes. Continue without saving?");
    }

    /**
     * Draws a board.
     *
     * @param b the board
     */
    private void show(board b) {
        out.print(boardprinter.draw(b));
    }

    /**
     * Executes one command of the main level.
     *
     * @param line the command, not empty
     * @throws IOException  if the input cannot be read
     * @throws SQLException if the database reports an error
     */
    private void execute(String line) throws IOException, SQLException {
        String[] words = line.split("\\s+");
        // everything after the first word; a file name may contain spaces
        String rest = line.substring(words[0].length()).trim();
        switch (words[0].toLowerCase(Locale.ROOT)) {
            case "help":
                out.println(HELP);
                break;
            case "show":
                show(editor.current());
                break;
            case "new":
                need(words, 3, "new ROWS COLS");
                create(number(words[1]), number(words[2]));
                break;
            case "add":
                need(words, 5, "add ID CELL h|v LENGTH");
                add(words);
                break;
            case "place":
                need(words, 3, "place ID CELL");
                int[] cell = coordinates.parse(words[2]);
                editor.place(id(words[1]), cell[0], cell[1]);
                show(editor.current());
                break;
            case "remove":
                need(words, 2, "remove ID");
                editor.remove(id(words[1]));
                show(editor.current());
                break;
            case "setexit":
                need(words, 3, "setexit A|B left|right|up|down");
                setexit(words);
                break;
            case "check":
                check();
                break;
            case "default":
                open(defaultboard.create());
                break;
            case "save":
                need(words, 2, "save NAME");
                save(words[1]);
                break;
            case "load":
                need(words, 2, "load NAME");
                load(words[1]);
                break;
            case "delete":
                need(words, 2, "delete NAME");
                delete(words[1]);
                break;
            case "list":
                list();
                break;
            case "import":
                importfile(file(rest, "import FILE"));
                break;
            case "export":
                exportfile(file(rest, "export FILE"));
                break;
            case "play":
                play();
                break;
            case "quit":
                running = !maydiscard();
                break;
            default:
                out.println("Unknown command: " + words[0] + ". Type help for the commands.");
        }
    }

    /**
     * Checks the number of words in a command.
     *
     * @param words the words
     * @param count the expected number
     * @param usage the correct form of the command
     */
    private static void need(String[] words, int count, String usage) {
        if (words.length != count) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }

    /**
     * Converts a word to a number.
     *
     * @param word the word
     * @return the number
     */
    private static int number(String word) {
        try {
            return Integer.parseInt(word);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a whole number: " + word);
        }
    }

    /**
     * Converts a word to a vehicle id. Lowercase letters are accepted too.
     *
     * @param word the word
     * @return the id
     */
    private static char id(String word) {
        String upper = word.toUpperCase(Locale.ROOT);
        if (upper.length() != 1 || !vehicle.isvalidid(upper.charAt(0))) {
            throw new IllegalArgumentException("Wrong vehicle id: " + word
                    + ". Use one letter A-Z or one digit 0-9.");
        }
        return upper.charAt(0);
    }

    /**
     * Converts text to a file path.
     *
     * @param text  the text
     * @param usage the correct form of the command
     * @return the path
     */
    private static Path file(String text, String usage) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
        try {
            return Path.of(text);
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("Wrong file name: " + text);
        }
    }

    /**
     * Returns the database.
     *
     * @return the open database
     */
    private boardstore database() {
        if (store == null) {
            throw new IllegalArgumentException("The database is not available.");
        }
        return store;
    }

    /**
     * Executes the new command.
     *
     * @param rows number of rows
     * @param cols number of columns
     * @throws IOException if the input cannot be read
     */
    private void create(int rows, int cols) throws IOException {
        if (maydiscard()) {
            editor.create(rows, cols);
            show(editor.current());
        }
    }

    /**
     * Executes the add command.
     *
     * @param words the words of the command
     */
    private void add(String[] words) {
        int[] cell = coordinates.parse(words[2]);
        orientation axis;
        if (words[3].equalsIgnoreCase("h")) {
            axis = orientation.HORIZONTAL;
        } else if (words[3].equalsIgnoreCase("v")) {
            axis = orientation.VERTICAL;
        } else {
            throw new IllegalArgumentException("The orientation must be h or v.");
        }
        editor.add(id(words[1]), cell[0], cell[1], axis, number(words[4]));
        show(editor.current());
    }

    /**
     * Executes the setexit command.
     *
     * @param words the words of the command
     */
    private void setexit(String[] words) {
        direction side = direction.parse(words[2]);
        char hero = id(words[1]);
        if (side == null || (hero != player.HUMAN.hero() && hero != player.MACHINE.hero())) {
            throw new IllegalArgumentException("Usage: setexit A|B left|right|up|down");
        }
        editor.setexit(hero == player.HUMAN.hero() ? player.HUMAN : player.MACHINE, side);
        show(editor.current());
    }

    /**
     * Prints whether the edited board can be played.
     *
     * @return true if it can be played
     */
    private boolean check() {
        List<String> problems = boardvalidator.problems(editor.current());
        for (String problem : problems) {
            out.println(problem);
        }
        out.println(problems.isEmpty() ? "The board can be played." : "The board cannot be played yet.");
        return problems.isEmpty();
    }

    /**
     * Opens another board in the editor, unless the user wants to keep unsaved changes.
     *
     * @param b the board
     * @throws IOException if the input cannot be read
     */
    private void open(board b) throws IOException {
        if (maydiscard()) {
            editor.open(b);
            show(b);
        }
    }

    /**
     * Saves the edited board in the database.
     *
     * @param name name of the board
     * @throws IOException  if the input cannot be read
     * @throws SQLException if the database reports an error
     */
    private void save(String name) throws IOException, SQLException {
        if (database().names().contains(name)
                && !confirm("There is already a board " + name + ". Replace it?")) {
            return;
        }
        database().save(name, editor.current());
        editor.marksaved();
        out.println("Saved as " + name + ".");
    }

    /**
     * Loads a board from the database.
     *
     * @param name name of the board
     * @throws IOException  if the input cannot be read
     * @throws SQLException if the database reports an error
     */
    private void load(String name) throws IOException, SQLException {
        board b = database().load(name);
        if (b == null) {
            out.println("There is no saved board " + name + ".");
        } else {
            open(b);
        }
    }

    /**
     * Deletes a board from the database.
     *
     * @param name name of the board
     * @throws SQLException if the database reports an error
     */
    private void delete(String name) throws SQLException {
        boolean deleted = database().delete(name);
        out.println(deleted ? "Deleted " + name + "." : "There is no saved board " + name + ".");
    }

    /**
     * Prints the names of the saved boards.
     *
     * @throws SQLException if the database reports an error
     */
    private void list() throws SQLException {
        List<String> names = database().names();
        out.println(names.isEmpty() ? "There are no saved boards." : String.join("\n", names));
    }

    /**
     * Opens a board from a text file. The edited board stays if the file is wrong.
     *
     * @param path the file
     * @throws IOException if the input cannot be read
     */
    private void importfile(Path path) throws IOException {
        board b;
        try {
            b = boardfile.read(path);
        } catch (IOException e) {
            out.println("Cannot read the file " + path + ".");
            return;
        } catch (boardformatexception e) {
            out.println("Wrong board file: " + e.getMessage());
            return;
        }
        open(b);
    }

    /**
     * Writes the edited board to a text file.
     *
     * @param path the file
     * @throws IOException if the input cannot be read
     */
    private void exportfile(Path path) throws IOException {
        if (Files.exists(path) && !confirm(path + " already exists. Replace it?")) {
            return;
        }
        try {
            boardfile.write(path, editor.current());
            editor.marksaved();
            out.println("Written to " + path + ".");
        } catch (IOException e) {
            out.println("Cannot write the file " + path + ".");
        }
    }

    /**
     * Plays a game on the edited board. The edited board itself does not change.
     *
     * @throws IOException if the input cannot be read
     */
    private void play() throws IOException {
        if (!check()) {
            return;
        }
        game match = new game(editor.current(), machine);
        out.println(GAME_HELP);
        show(match.current());
        while (match.status() == gamestatus.RUNNING) {
            if (match.turn() == player.MACHINE) {
                out.println("Machine: " + match.machinemove());
                show(match.current());
            } else {
                String line = ask("your move> ");
                if (line == null) {
                    match.abandon();
                } else if (!line.isEmpty()) {
                    gamecommand(match, line);
                }
            }
        }
        out.println(resulttext(match));
    }

    /**
     * Executes one command of the human during a game.
     *
     * @param match the game
     * @param line  the command, not empty
     */
    private void gamecommand(game match, String line) {
        switch (line.toLowerCase(Locale.ROOT)) {
            case "help":
                out.println(GAME_HELP);
                break;
            case "show":
                show(match.current());
                break;
            case "moves":
                for (move m : rules.legalmoves(match.current(), player.HUMAN)) {
                    out.println("  " + m);
                }
                break;
            case "quit":
                match.abandon();
                break;
            default:
                try {
                    match.humanmove(parsemove(line));
                    show(match.current());
                } catch (illegalmoveexception | IllegalArgumentException e) {
                    out.println(e.getMessage());
                }
        }
    }

    /**
     * Converts text to a move.
     *
     * @param line for example "C down 2", or "A exit"
     * @return the move
     * @throws IllegalArgumentException if the text is not a move
     */
    static move parsemove(String line) {
        String[] words = line.trim().split("\\s+");
        if (words.length == 2 && words[1].equalsIgnoreCase("exit")) {
            return move.exit(id(words[0]));
        }
        direction dir = words.length == 3 ? direction.parse(words[1]) : null;
        if (dir == null) {
            throw new IllegalArgumentException(
                    "Type a move like C down 2, or A exit. Type help for the commands.");
        }
        return move.slide(id(words[0]), dir, number(words[2]));
    }

    /**
     * Describes the result of a finished game.
     *
     * @param match the game
     * @return a sentence for the user
     */
    private static String resulttext(game match) {
        switch (match.status()) {
            case HUMAN_WON:
                return "Congratulations, you won after " + match.movecount() + " move(s)!";
            case MACHINE_WON:
                return "The machine won after " + match.movecount() + " move(s).";
            case DRAW:
                return "Nobody can move, the game is a draw.";
            default:
                return "The game was stopped.";
        }
    }
}
