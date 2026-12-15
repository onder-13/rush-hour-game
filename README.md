# Two-player Rush Hour

A command line board editor and game: a human plays against a machine that moves randomly.

## Running

Needs Java 11 or newer. Maven downloads the two libraries: H2 (database) and JUnit 5 (tests).

- **VS Code:** open the `rushhour` folder itself, wait until the Java project is loaded, open
  `src/main/java/rushhour/main.java` and click **Run** above the `main` method.
- **Maven:** `mvn compile exec:java`, or with a board file
  `mvn compile exec:java -Dexec.args=boards/small.txt`

Tests: `mvn test`, or the Testing view of VS Code.
Documentation: open `docs/index.html`, or build it again with `mvn javadoc:javadoc`.

## Example

```
rushhour> new 4 6
rushhour> add A a2 h 2
rushhour> add B e4 h 2
rushhour> add C d1 v 2
rushhour> save small
rushhour> play
your move> C down 2
your move> A exit
```

Type `help` at any time for the list of commands.

## Structure

| Package | Content |
|---|---|
| `rushhour.model` | board, vehicle, move, player, direction |
| `rushhour.engine` | rules, state space, random opponent, course of a game |
| `rushhour.editor` | board editor |
| `rushhour.data` | SQL database, board files, hardcoded default board |
| `rushhour.ui` | command interface, drawing, coordinates such as `c4` |

The engine uses only row and column indexes from 0. Letters and row numbers exist only in `ui`.

## Files written by the program

- `data/rushhour.mv.db`: the H2 database. Table `board` has the size and the exits, table `vehicle`
  has the vehicles of each board.
- `logs/rushhour.log`: start, every move, rejected moves and result of every game.

## Board file format

See `boards/small.txt`. `A` and `B` are the hero cars, other letters and digits are neutral
vehicles, `.` is an empty cell. Without a valid file the program uses the hardcoded default board.

## Decisions where the task leaves room

- The exit of a hero car is the end of its own row (or column) on the chosen side, because a hero
  car can never leave its row.
- Reaching the edge is not a win. Leaving the grid is a separate move, `A exit`, and it needs a
  clear way. Only the owner can take a hero car out.
- The machine chooses among all reachable states with equal probability. If its exit is open,
  winning is just one of these states.
- A player without a legal move is skipped. If neither player can move, the game is a draw.
- A game starts only if both hero cars exist and no vehicle blocks an exit forever.

## Tests

`exhaustiverulestest` builds all 9584 boards of size 3 x 4 with two hero cars and one neutral
vehicle, tries every move on them for both players, and compares the rules with an independent
cell by cell simulation. The other tests cover the board, editor, validator, random opponent, game
flow, logging, files, database and command interface.
