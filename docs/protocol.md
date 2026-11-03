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
| Port           | 4242 by default                        |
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

The client opens the connection to the server, on port 4242 unless another
port is given. Each player has its own connection, kept open for the whole
session. Either side can close it. When the connection closes, the player's
session ends.

### Messages on the wire

Messages are text, encoded in UTF-8. Each message is one line, ending with a
line feed (`\n`). A message never contains a `\n`, so the receiver reads one
line to get one message.
