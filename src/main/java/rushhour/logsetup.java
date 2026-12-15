package rushhour;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/** Sends the log messages of the program to a file instead of the screen. */
public final class logsetup {
    private static final Logger ROOT = Logger.getLogger("rushhour");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    /** This class has only static methods, so no object is needed. */
    private logsetup() {
    }

    /**
     * Starts logging to a file. New messages are added to the end of the file.
     *
     * @param file the log file; its folder is created if needed
     * @throws IOException if the file cannot be opened
     */
    public static void start(Path file) throws IOException {
        ROOT.setUseParentHandlers(false); // keep the messages off the screen
        Files.createDirectories(file.toAbsolutePath().getParent());
        // in the pattern of FileHandler a % sign has a special meaning, %% is a normal one
        FileHandler handler = new FileHandler(file.toString().replace("%", "%%"), true);
        handler.setEncoding("UTF-8");
        handler.setFormatter(new lineformatter());
        ROOT.addHandler(handler);
    }

    /** Writes each message in one line: time, level, text. */
    private static final class lineformatter extends Formatter {

        /** Creates the formatter. */
        lineformatter() {
        }

        /**
         * Converts a log record to one line.
         *
         * @param entry the log record
         * @return the line
         */
        @Override
        public String format(LogRecord entry) {
            LocalDateTime time = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(entry.getMillis()), ZoneId.systemDefault());
            return TIME.format(time) + " " + entry.getLevel().getName() + " "
                    + formatMessage(entry) + System.lineSeparator();
        }
    }
}
