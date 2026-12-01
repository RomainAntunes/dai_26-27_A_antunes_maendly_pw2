## Messages

### Client messages

#### `JOIN <name>`

- **Sent by:** the client
- **When:** first message after connecting to the server
- **Parameters:**
    - `name`: the player's name (non-empty, no spaces)
- **Responses:**
    - `WAIT`: the player is registered and waits for an opponent. If an opponent is already waiting, `START <color>` follows at once.
    - `ERROR INVALID_NAME`: the name is empty, contains spaces, or is used by another player
    - `ERROR ALREADY_JOINED`: the client already sent `JOIN`

#### `PLAY <column>`

- **Sent by:** the client
- **When:** only after receiving `YOUR_TURN`
- **Parameters:**
    - `column`: the column to drop the token in, from `1` (left) to `7` (right)
- **Responses:**
    - `BOARD <state>`: the move is accepted; sent to both players. It is followed by:
        - `WIN` to the player and `LOSE` to the opponent if the move wins the game
        - `DRAW` to both players if the board is full
        - `YOUR_TURN` to the opponent otherwise
    - `ERROR NOT_YOUR_TURN`: it is the opponent's turn
    - `ERROR INVALID_COLUMN`: the column is not a number between 1 and 7
    - `ERROR COLUMN_FULL`: the column already has 6 tokens
    - `ERROR NOT_IN_GAME`: the game has not started yet

#### `QUIT`

- **Sent by:** the client
- **When:** at any time
- **Parameters:** none
- **Responses:**
    - none: the server closes the connection
    - the opponent, if any, receives `OPPONENT_LEFT`

### Server messages

#### `WAIT`

- **Sent by:** the server
- **When:** after a valid `JOIN`
- **Parameters:** none
- **Responses:** none expected; the client waits for `START`

#### `START <color>`

- **Sent by:** the server, to both players
- **When:** as soon as two players have joined
- **Parameters:**
    - `color`: `RED` or `YELLOW`, the color of the receiving player. `RED` plays first.
- **Responses:** none expected. Both players then receive `BOARD`, and only the `RED` player receives `YOUR_TURN`.

#### `BOARD <state>`

- **Sent by:** the server, to both players
- **When:** at the start of the game and after every accepted move
- **Parameters:**
    - `state`: the board, see [Board format](#board-format)
- **Responses:** none expected

#### `YOUR_TURN`

- **Sent by:** the server
- **When:** when it is the receiving player's turn to play
- **Parameters:** none
- **Responses:** the client must send `PLAY <column>` or `QUIT`

#### `WIN` / `LOSE` / `DRAW`

- **Sent by:** the server
- **When:** after the move that ends the game
    - `WIN` to the player who aligned 4 tokens
    - `LOSE` to the other player
    - `DRAW` to both players if the board is full without a winner
- **Parameters:** none
- **Responses:** none expected; the server closes the connection

#### `OPPONENT_LEFT`

- **Sent by:** the server
- **When:** the opponent sent `QUIT` or lost the connection
- **Parameters:** none
- **Responses:** none expected; the server closes the connection

#### `ERROR <code>`

- **Sent by:** the server
- **When:** the last client message was refused, or the server is full when the client connects
- **Parameters:**
    - `code`: one of `INVALID_NAME`, `ALREADY_JOINED`, `NOT_YOUR_TURN`, `INVALID_COLUMN`, `COLUMN_FULL`, `NOT_IN_GAME`, `UNKNOWN_COMMAND`, `SERVER_FULL`
- **Responses:** none expected; the client can send a corrected message.
  The game state is unchanged.

### Board format

The board is sent on a single line:

- 6 rows, from top to bottom, separated by `/`
- each row has 7 characters, from column 1 to column 7:
    - `R`: red token
    - `Y`: yellow token
    - `.`: empty cell

Example: red played column 4, then yellow played column 4:

```text
BOARD ......./......./......./......./...Y.../...R...
```