package rushhour.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.orientation;
import rushhour.model.player;
import rushhour.model.vehicle;

/**
 * Saves boards in a local SQL database through JDBC.
 * Table "board" has one row for each saved board, table "vehicle" one row for each vehicle.
 */
public class boardstore implements AutoCloseable {
    /** The database file of the program: data/rushhour.mv.db in the current folder. */
    public static final String DEFAULT_URL = "jdbc:h2:./data/rushhour";

    private final Connection connection;

    /**
     * Opens the database and creates the tables if they do not exist.
     *
     * @param url JDBC address of the database
     * @throws SQLException if the database cannot be opened
     */
    public boardstore(String url) throws SQLException {
        connection = DriverManager.getConnection(url, "sa", "");
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS board ("
                    + "name VARCHAR(50) PRIMARY KEY, "
                    + "row_count INT NOT NULL, "
                    + "col_count INT NOT NULL, "
                    + "exit_a VARCHAR(5) NOT NULL, "
                    + "exit_b VARCHAR(5) NOT NULL, "
                    + "saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE TABLE IF NOT EXISTS vehicle ("
                    + "board_name VARCHAR(50) NOT NULL, "
                    + "id VARCHAR(1) NOT NULL, "
                    + "first_row INT NOT NULL, "
                    + "first_col INT NOT NULL, "
                    + "orientation VARCHAR(10) NOT NULL, "
                    + "length INT NOT NULL, "
                    + "PRIMARY KEY (board_name, id), "
                    + "FOREIGN KEY (board_name) REFERENCES board(name) ON DELETE CASCADE)");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    /**
     * Saves a board. A board with the same name is replaced. Either everything is saved or nothing.
     *
     * @param name name of the board: 1-50 letters, digits, - or _
     * @param b    the board
     * @throws SQLException             if the database reports an error
     * @throws IllegalArgumentException if the name is not allowed
     */
    public void save(String name, board b) throws SQLException {
        if (!name.matches("[A-Za-z0-9_-]{1,50}")) {
            throw new IllegalArgumentException(
                    "A board name can have 1-50 letters, digits, - and _ characters.");
        }
        connection.setAutoCommit(false);
        try {
            delete(name);
            insertboard(name, b);
            insertvehicles(name, b);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /**
     * Inserts the row of a board.
     *
     * @param name name of the board
     * @param b    the board
     * @throws SQLException if the database reports an error
     */
    private void insertboard(String name, board b) throws SQLException {
        String sql = "INSERT INTO board (name, row_count, col_count, exit_a, exit_b) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setInt(2, b.rows());
            statement.setInt(3, b.cols());
            statement.setString(4, b.exitside(player.HUMAN).name());
            statement.setString(5, b.exitside(player.MACHINE).name());
            statement.executeUpdate();
        }
    }

    /**
     * Inserts one row for each vehicle of a board.
     *
     * @param name name of the board
     * @param b    the board
     * @throws SQLException if the database reports an error
     */
    private void insertvehicles(String name, board b) throws SQLException {
        String sql = "INSERT INTO vehicle (board_name, id, first_row, first_col, orientation, length) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (vehicle v : b.vehicles()) {
                statement.setString(1, name);
                statement.setString(2, String.valueOf(v.id()));
                statement.setInt(3, v.row());
                statement.setInt(4, v.col());
                statement.setString(5, v.axis().name());
                statement.setInt(6, v.length());
                statement.executeUpdate();
            }
        }
    }

    /**
     * Loads a board.
     *
     * @param name name of the board
     * @return the board, or null if there is no board with this name
     * @throws SQLException if the database reports an error or the stored board is damaged
     */
    public board load(String name) throws SQLException {
        try {
            board b = loadempty(name);
            return b == null ? null : loadvehicles(name, b);
        } catch (IllegalArgumentException e) {
            throw new SQLException("The stored board is damaged: " + e.getMessage(), e);
        }
    }

    /**
     * Loads the size and the exits of a board.
     *
     * @param name name of the board
     * @return a board without vehicles, or null if there is no board with this name
     * @throws SQLException if the database reports an error
     */
    private board loadempty(String name) throws SQLException {
        String sql = "SELECT row_count, col_count, exit_a, exit_b FROM board WHERE name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new board(result.getInt("row_count"), result.getInt("col_count"))
                        .withexit(player.HUMAN, direction.valueOf(result.getString("exit_a")))
                        .withexit(player.MACHINE, direction.valueOf(result.getString("exit_b")));
            }
        }
    }

    /**
     * Loads the vehicles of a board.
     *
     * @param name  name of the board
     * @param empty the board without vehicles
     * @return the complete board
     * @throws SQLException if the database reports an error
     */
    private board loadvehicles(String name, board empty) throws SQLException {
        board b = empty;
        String sql = "SELECT id, first_row, first_col, orientation, length FROM vehicle "
                + "WHERE board_name = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    b = b.with(new vehicle(
                            result.getString("id").charAt(0),
                            result.getInt("first_row"),
                            result.getInt("first_col"),
                            orientation.valueOf(result.getString("orientation")),
                            result.getInt("length")));
                }
            }
        }
        return b;
    }

    /**
     * Lists the names of the saved boards.
     *
     * @return the names in alphabetical order
     * @throws SQLException if the database reports an error
     */
    public List<String> names() throws SQLException {
        List<String> names = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT name FROM board ORDER BY name")) {
            while (result.next()) {
                names.add(result.getString("name"));
            }
        }
        return names;
    }

    /**
     * Deletes a board together with its vehicles.
     *
     * @param name name of the board
     * @return true if there was a board with this name
     * @throws SQLException if the database reports an error
     */
    public boolean delete(String name) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM board WHERE name = ?")) {
            statement.setString(1, name);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Closes the database connection.
     *
     * @throws SQLException if the database reports an error
     */
    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
