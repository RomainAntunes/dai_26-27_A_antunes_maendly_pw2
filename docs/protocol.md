# Connect 4 protocol

## Section 1 - Overview

The Connect 4 protocol lets two players play Connect 4 against each other
through a server. Each player runs a client that connects to the server. The
server keeps the board, checks every move, makes sure the players take turns
and tells both players when a game is won or drawn.

## Section 2 - Transport protocol

| Item           | Choice                                 |
|----------------|----------------------------------------|
| Transport      | TCP                                    |
| Port           | 4444 by default                        |
| Encoding       | UTF-8                                  |
| End of message | `\n` (line feed, one message per line) |

### Why TCP

- Every move must arrive: a lost move would leave the two players with
  different boards.
- Moves must arrive in order: a move cannot be applied before the one played
  before it.
- Each player keeps one connection open for the whole game, so the server
  knows who sent a message from the connection it came on.

TCP gives all three. With UDP we would have to rebuild acknowledgements,
ordering and sessions ourselves.

### Connection

The client opens the connection to the server, on port 4444 unless another
port is given. Each player has its own connection, kept open for the whole
session. Either side can close it. When the connection closes, the player's
session ends. The server accepts at most 512 players at the same time. When 
it is full, it answers `ERROR SERVER_FULL` to a new client and closes the
connection.

### Messages on the wire

Messages are text, encoded in UTF-8. Each message is one line, ending with a
line feed (`\n`). A message never contains a `\n`, so the receiver reads one
line to get one message.

### Errors

When the server cannot accept a message, it answers with one line:

`ERROR <code>`

`<code>` represents one of the codes below. The server sends nothing else in
answer to that message.

| Code              | Meaning                                                                   |
|-------------------|---------------------------------------------------------------------------|
| `UNKNOWN_COMMAND` | The first word of the line is not a client message, for example `potato`. |
| `ALREADY_JOINED`  | The client sent `JOIN` a second time.                                     |
| `INVALID_NAME`    | The name is missing, contains a space, or is used by another player.      |
| `NOT_IN_GAME`     | The client sent `PLAY` before `JOIN` or while waiting for an opponent.    |
| `NOT_YOUR_TURN`   | The player sent `PLAY` during the opponent's turn.                        |
| `INVALID_COLUMN`  | The column is missing, not a number, or outside 1 to 7.                   |
| `COLUMN_FULL`     | The column already holds 6 tokens.                                        |
| `SERVER_FULL`     | 512 players are already connected; the server closes the connection.      |

#### After an error

- Nothing changes on the server: the board and the turn stay the same, and
  the player can send another message.
- The connection stays open.
- The opponent is not told about the error.

#### Order of the checks

A message can have several problems, for example `PLAY 9` during the
opponent's turn. The server checks the message in this order and answers
with the first error it finds:

1. The message exists: `UNKNOWN_COMMAND`
2. The message is allowed at this moment: `ALREADY_JOINED`, `NOT_IN_GAME`,
   `NOT_YOUR_TURN`
3. The parameter is valid: `INVALID_NAME`, `INVALID_COLUMN`
4. The move is possible: `COLUMN_FULL`

So `PLAY 9` during the opponent's turn gives `ERROR NOT_YOUR_TURN`.

#### Unknown messages

Message names are in upper case and case-sensitive. A line whose first word
is not a client message is unknown, for example `HELLO`, `play 3` or an
empty line. The server answers `ERROR UNKNOWN_COMMAND`.

The client never sends `ERROR`. If it receives a message it does not know,
it shows "Unexpected message from the server" and goes on.

#### Examples of messages sent at the wrong time

| Situation of the player         | Message received | Answer                 |
|---------------------------------|------------------|------------------------|
| Not joined yet                  | `PLAY 3`         | `ERROR NOT_IN_GAME`    |
| Already joined                  | `JOIN friend`    | `ERROR ALREADY_JOINED` |
| Joined, waiting for an opponent | `PLAY 3`         | `ERROR NOT_IN_GAME`    |
| In a game, opponent's turn      | `PLAY 3`         | `ERROR NOT_YOUR_TURN`  |

## Section 3 - Messages

All the messages, with their parameters and answers, are described in
[protocol_message.md](protocol_message.md).

## Section 4 - Examples

The diagrams below use the messages of the specification. `<state>` stands for
the board, in the format of the `BOARD` message.

### A game won by a player

Alice joins first and waits. When Bob joins, the server starts the game: Alice
waited, so she plays red and plays first. After four red tokens in column 1,
Alice wins and the server closes both connections.

```mermaid
sequenceDiagram
    participant A as Client (Alice)
    participant S as Server
    participant B as Client (Bob)

    Note over A,S: Alice opens a TCP connection
    A->>S: JOIN alice
    S->>A: WAIT

    Note over S,B: Bob opens a TCP connection
    B->>S: JOIN bob
    S->>B: WAIT
    S->>B: START YELLOW
    S->>B: BOARD <state>
    S->>A: START RED
    S->>A: BOARD <state>
    S->>A: YOUR_TURN

    A->>S: PLAY 1
    S->>A: BOARD <state>
    S->>B: BOARD <state>
    S->>B: YOUR_TURN

    B->>S: PLAY 2
    S->>B: BOARD <state>
    S->>A: BOARD <state>
    S->>A: YOUR_TURN

    Note over A,B: Alice plays column 1 and Bob column 2, two more times each

    A->>S: PLAY 1
    S->>A: BOARD <state>
    S->>B: BOARD <state>
    S->>A: WIN
    S->>B: LOSE
    Note over A,B: The server closes both connections
```

### Errors during a game

Alice and Bob are playing, and it is Alice's turn. Column 3 already holds 6
tokens. An error does not change the game: the board and the turn stay the
same, and only the player who sent the message gets an answer.

```mermaid
sequenceDiagram
    participant A as Client (Alice)
    participant S as Server
    participant B as Client (Bob)

    Note over A,B: Game in progress, Alice's turn, column 3 is full

    B->>S: PLAY 4
    S->>B: ERROR NOT_YOUR_TURN

    A->>S: PLAY 3
    S->>A: ERROR COLUMN_FULL

    A->>S: PLAY 9
    S->>A: ERROR INVALID_COLUMN

    A->>S: play 4
    S->>A: ERROR UNKNOWN_COMMAND

    A->>S: PLAY 4
    S->>A: BOARD <state>
    S->>B: BOARD <state>
    S->>B: YOUR_TURN
```

### Errors before a game

A client must send `JOIN` with a free name before it can play.

```mermaid
sequenceDiagram
    participant C as Client (Carol)
    participant S as Server

    Note over C,S: A player named alice is already connected
    C->>S: PLAY 1
    S->>C: ERROR NOT_IN_GAME
    C->>S: JOIN alice
    S->>C: ERROR INVALID_NAME
    C->>S: JOIN carol
    S->>C: WAIT
    C->>S: JOIN carol
    S->>C: ERROR ALREADY_JOINED
```

### An opponent leaves the game

Bob quits during the game, with `QUIT` or by closing the connection. The server
tells Alice and closes her connection.

```mermaid
sequenceDiagram
    participant A as Client (Alice)
    participant S as Server
    participant B as Client (Bob)

    Note over A,B: Game in progress
    B->>S: QUIT
    Note over S,B: The server closes Bob's connection
    S->>A: OPPONENT_LEFT
    Note over A,S: The server closes Alice's connection
```