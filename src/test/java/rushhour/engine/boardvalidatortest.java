package rushhour.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import rushhour.data.defaultboard;
import rushhour.model.board;
import rushhour.model.direction;
import rushhour.model.player;
import rushhour.testboards;

/** Tests which boards are accepted for a game. */
class boardvalidatortest {

    /** The default board has no problems. */
    @Test
    void defaultboardisplayable() {
        assertEquals(List.of(), boardvalidator.problems(defaultboard.create()));
    }

    /** Both hero cars are needed. */
    @Test
    void missingherosarereported() {
        assertEquals(List.of("Hero car A is missing.", "Hero car B is missing."),
                boardvalidator.problems(new board(3, 3)));
    }

    /** A hero car must be able to slide towards its exit side. */
    @Test
    void wrongexitsideisreported() {
        board b = testboards.of("AA..", "..BB").withexit(player.HUMAN, direction.DOWN);
        assertEquals(List.of("Hero car A can never reach its exit on the down side, "
                + "because it is horizontal."), boardvalidator.problems(b));
    }

    /** A vehicle on the same row can never get out of the way. */
    @Test
    void vehicleonsamerowblocks() {
        assertEquals(List.of("Vehicle C blocks the exit of hero car A forever."),
                boardvalidator.problems(testboards.of("AA..CC", "....BB")));
    }

    /** A vehicle behind the hero car, or on another row, does not matter. */
    @Test
    void vehiclebehinddoesnotblock() {
        assertEquals(List.of(), boardvalidator.problems(testboards.of("CCAA..", "DD....", "BB....")));
    }

    /** Hero cars that face each other on one row block each other. */
    @Test
    void facingherosblockeachother() {
        assertEquals(List.of("Vehicle B blocks the exit of hero car A forever.",
                        "Vehicle A blocks the exit of hero car B forever."),
                boardvalidator.problems(testboards.of("AA..BB")));
    }

    /** A crossing vehicle that fits neither above nor below the row can never clear it. */
    @Test
    void toolongcrossingvehicleblocks() {
        assertEquals(List.of("Vehicle C blocks the exit of hero car A forever."),
                boardvalidator.problems(testboards.of("..C.", "AAC.", "..C.", "..BB")));
    }

    /** The same vehicle is fine if there is enough space on one side. */
    @Test
    void crossingvehiclewithspaceisfine() {
        assertEquals(List.of(),
                boardvalidator.problems(testboards.of("..C.", "AAC.", "..C.", "....", "BB..")));
    }

    /** The same checks work for vertical hero cars. */
    @Test
    void verticalheroischeckedtoo() {
        board b = testboards.of("A.B", "A.B", "CCC")
                .withexit(player.HUMAN, direction.DOWN)
                .withexit(player.MACHINE, direction.UP);
        assertEquals(List.of("Vehicle C blocks the exit of hero car A forever."),
                boardvalidator.problems(b));
    }
}
