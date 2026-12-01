# DAI PW2 - Connect 4

Play Connect 4 against another player from the terminal. The server checks every move and makes sure players take turns. The client shows the board in ASCII.

Romain Antunes, Gilles Maendly

## Prerequisites

- Java 25 (JDK), to build and run the jar. Maven is not needed: `./mvnw` downloads it.
- Docker, to build, publish and run the image.

## Build

```sh
git clone https://github.com/RomainAntunes/dai_26-27_A_antunes_maendly_pw2.git
cd dai_26-27_A_antunes_maendly_pw2
./mvnw clean package
```

## Run

```sh
java -jar target/dai-pw2.jar server
java -jar target/dai-pw2.jar client --host localhost
```

The server listens on port 4444 and the client connects to `localhost:4444` by default. Use `-p` (`--port`) to pick another port, and `-H` (`--host`) for the server address:

```sh
java -jar target/dai-pw2.jar server -p 5555
java -jar target/dai-pw2.jar client -H localhost -p 5555
```

`java -jar target/dai-pw2.jar --help` lists the commands, and
`java -jar target/dai-pw2.jar client --help` the options of a command.

The client draws the board in ASCII. With `--no-board`, it shows the `BOARD` line as the server sends it, for example `BOARD ......./......./......./......./......./...R...`:

```sh
java -jar target/dai-pw2.jar client --host localhost --no-board
```

## How to play

The client first asks for your name, without spaces. The first player to join
waits for an opponent. When a second player joins, the game starts: the player
who waited plays red (`X`) and plays first, the other one plays yellow (`O`).
Drop your tokens in turn; the first player with 4 tokens in a row
(horizontally, vertically or diagonally) wins. If the board is full, the game
is a draw.

### Commands

| Command         | Description                                              |
|-----------------|----------------------------------------------------------|
| `play <column>` | Drop a token in a column, from `1` (left) to `7` (right) |
| `help`          | Show the commands                                        |
| `quit`          | Leave the game; your opponent is told that you left      |

You can type `help` or `quit` at any time, even at the name prompt or while
you wait for your opponent.

### Example of a game

Alice starts the client and enters her name. She waits until Bob joins, then
plays first:

```text
Connected to localhost:4444. Type help to see the commands.
Enter your name:
alice
Waiting for an opponent...
Game started, you are X (RED), your opponent is O (YELLOW). You play first.
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
+---------------+
  1 2 3 4 5 6 7
Your turn (X), type play <column> (1 to 7).
play 4
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . X . . . |
+---------------+
  1 2 3 4 5 6 7
Waiting for your opponent (O) to play...
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . X O . . |
+---------------+
  1 2 3 4 5 6 7
Your turn (X), type play <column> (1 to 7).
play 9
Choose a column from 1 to 7.
play 4
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . . . . . |
| . . . X . . . |
| . . . X O . . |
+---------------+
  1 2 3 4 5 6 7
Waiting for your opponent (O) to play...
```

The game goes on until Alice drops her fourth token in column 4:

```text
| . . . . . . . |
| . . . . . . . |
| . . . X . . . |
| . . . X O . . |
| . . . X O . . |
| . . . X O . . |
+---------------+
  1 2 3 4 5 6 7
You won! 4 in a row.
```

The server then closes the connection and the client stops. Bob sees the same
board, followed by `You lost, your opponent made 4 in a row.`

### Messages

| Message                                                     | Meaning                                                 |
|-------------------------------------------------------------|---------------------------------------------------------|
| `Your name can't contain spaces. Enter your name:`          | Names are one word                                      |
| `The server refused this name. Enter another name:`         | Another player already uses this name                   |
| `It's your opponent's turn (O), wait for your turn.`        | You typed `play` during your opponent's turn            |
| `Choose a column from 1 to 7.`                              | The column does not exist                               |
| `Column 4 is full, choose another one.`                     | The column already holds 6 tokens                       |
| `Unknown command "xyz". Type help to see the commands.`     | The command does not exist                              |
| `Your opponent left the game.`                              | Your opponent quit or lost the connection               |
| `Draw, the board is full.`                                  | Nobody made 4 in a row                                  |
| `The server is full, try again later.`                      | 512 players are already connected                       |
| `Cannot reach the server at localhost:4444. Is it running?` | The server is not started, or the host or port is wrong |
| `Lost the connection to the server.`                        | The server stopped during the game                      |

## Protocol

The application protocol is described in [docs/protocol.md](docs/protocol.md).

The messages of the protocol are described in [docs/protocol_message.md](docs/protocol_message.md).

## Concurrency

The server runs one virtual thread per client. Some data is shared between these threads, and each shared structure is protected:

| Shared data | Used by | Protection | Why it is safe |
|---|---|---|---|
| Connected players (`Server.clients`) | every client thread | `ConcurrentHashMap` | Threads add, read and remove players at the same time without locking the whole map. Each operation is atomic. |
| Number of players (`Server.connected`) | main thread, every client thread | `AtomicInteger` | `incrementAndGet()` adds the player and reads the new number in one step, so two clients cannot both take the last place. |
| Names in use (`Lobby.names`) | every client thread | `ConcurrentHashMap` | `putIfAbsent()` checks that the name is free and reserves it in one step, so two players cannot get the same name. |
| Player waiting for an opponent (`Lobby.waiting`) | every client thread | `AtomicReference` | `compareAndSet()` only takes the waiting player if no other thread took it first. Each waiting player is paired once. |
| Board, turn and end of a game (`Game`) | the two players of the game | `synchronized` methods, `volatile` for the getters | Only one player at a time can play or quit, so two moves cannot change the board at the same time. Each game has its own lock, so games never block each other. |
| State of a player (`Session.state`) | the player and its opponent | `synchronized` methods, `volatile` | A waiting player can quit while another thread starts a game with it. Both changes are `synchronized` on the session, so only one happens: the player either leaves before the game starts, or joins it and then quits it. |
| Name, color and game of a player (`Session`) | the player and its opponent | `volatile` | Set by one thread and read by the other. `volatile` makes the last value visible to every thread. |
| Output stream of a client (`ClientHandler.out`) | the client and its opponent | `volatile`, then `BufferedWriter` | The opponent writes to this client too. Each line is written in one call, and `BufferedWriter` locks itself during each call, so two lines never mix. |

### Why not a `BlockingQueue` for the waiting player

At most one player waits at a time: the next player is paired with it at once. A queue would need two steps, "take the waiting player" and, if nobody waits, "wait". Two players could both see an empty queue and both wait, without ever being paired. With an `AtomicReference`, `compareAndSet()` checks and changes the waiting player in a single step.

### Why `synchronized` on the game and not on the server

All the moves of a game go through `Game.play()` and `Game.quit()`. Locking the game makes these methods run one at a time for its two players, and the players of other games are not slowed down. No lock is taken while sending on the network, so a slow client does not block its opponent.

The game lock is always taken before the session lock (a game ends its two sessions). A session never calls the game while holding its own lock, so two threads cannot wait for each other.

The tests `GameTest` and `LobbyTest` play, quit and pair players from many threads at the same time.

## Docker

```sh
docker build -t dai-pw2 .
```

### Publish

The image is published by hand with the `Publish Docker image` workflow (Actions tab > Run workflow):

1. Set the new version in `pom.xml` (`X.Y.Z`) and merge it.
2. Pick the branch in "Use workflow from", or type any branch, tag or commit in `ref`.
3. Enter the same version, choose `private` (default) or `public`, and whether to also tag `latest`.

The workflow stops if the version is not `X.Y.Z`, does not match `pom.xml`, or is already published. It runs the tests, pushes `ghcr.io/romainantunes/dai-pw2:<version>` for `linux/amd64` and `linux/arm64`, and checks that the image reports this version.

GitHub cannot change a package's visibility from a workflow, so the workflow checks it instead. A new package is private. To make it public, open the package settings once (Danger Zone > Change visibility). A public package cannot be made private again, so a `private` run refuses to push to a public package.

### Publish by hand

The same image can be built and pushed from your machine. `docker login` asks for a password: give it a GitHub personal access token (classic) with the `write:packages` scope, not your GitHub password.

```sh
docker login ghcr.io -u <username>
docker build -t ghcr.io/romainantunes/dai-pw2:1.0.0 .
docker push ghcr.io/romainantunes/dai-pw2:1.0.0
```

Use the version from `pom.xml` as the tag. Unlike the workflow, `docker build` only builds the image for your machine's platform (for example `linux/arm64` on an Apple Silicon Mac).

### Run

```sh
docker network create dai-pw2
docker run --rm --network dai-pw2 --name dai-pw2-server ghcr.io/romainantunes/dai-pw2 server
docker run --rm -it --network dai-pw2 ghcr.io/romainantunes/dai-pw2 client --host dai-pw2-server
```

With the raw `BOARD` line:

```sh
docker run --rm -it --network dai-pw2 ghcr.io/romainantunes/dai-pw2 client --host dai-pw2-server --no-board
```

## Dependencies

- picocli: command line options
- Lombok: getters, constructors and builders
- JUnit: tests

The network part only uses the Java standard library.

## Sources and use of AI

This project is based on concepts presented in the HEIG-VD DAI course, in particular the chapters covering application protocols, Java TCP and UDP programming, and Java network concurrency, as well as the course code examples.

Additional resources consulted during development include:

- [Java documentation](https://docs.oracle.com/en/java/javase/25/docs/api/)
- [picocli documentation](https://picocli.info/)
- [Project Lombok documentation](https://projectlombok.org/features/)
- [Mermaid sequence diagrams](https://mermaid.js.org/syntax/sequenceDiagram.html)
- [Semantic Commit Messages](https://gist.github.com/joshbuchea/6f47e86d2510bce28f8e7f42ae84c716)
- Stack Overflow discussions, where relevant.

During development, Claude (Anthropic) served as an auxiliary tool: it helped review and refine sections of the documentation, draft suitable descriptions for issues and pull requests, and assist with certain unit tests.

All generated suggestions were subsequently reviewed and adapted by the authors before being integrated into the project.