# Seen Jeem (سين جيم): Mario edition

CpE 458 Network Programming, Dr. Mohamad Awad. Project 3.
A multiplayer Jeopardy-style quiz game. The server reads its questions from the **jeppdb** MySQL database (353,284 clues) and the players play over TCP on port **1203**.

The look copies our Mario mock-up (live-world-v3) screen by screen. See `screenshots/00-compare-mockup-vs-game.png`.

## What you need

1. MySQL (or MariaDB) running, with the jepp dump loaded as **jeppdb** (see the Setup Guide).
2. `mysql-connector-j-9.1.0.jar` (it is in this folder).
3. Keep the **`images`** and **`fonts`** folders next to the code.

In `Database.java`, line 26, put **your own MySQL password**:

```java
private static final String PASSWORD = "seenjeem123";
```

## How to run

**Terminal (Mac):**

```
javac -encoding UTF-8 -cp .:mysql-connector-j-9.1.0.jar *.java
java -cp .:mysql-connector-j-9.1.0.jar QuizServer
java QuizClient          (one window per player)
```

(On Windows use `;` instead of `:` in `-cp`.)

**Eclipse:** put all the `.java` files in `src`, add the jar to the Build Path (Libraries > Classpath > Add External JARs), copy the `images` and `fonts` folders to the project folder (next to `src`, not inside it), then Run `QuizServer` once and `QuizClient` once for each player.

## The files

Each file starts with a short box that says what it does. The two big ones (`QuizServer`, `QuizClient`) also list every message and have a section map (search for `[S3]`, `[G5]`, `[C6]`...).

**Server (10 files)**

| File | What is inside |
|---|---|
| `QuizServer.java` | main, the accept loop (like MultiEchoServer), the `Vector` of clients, broadcast, kick. **All the messages are listed at the top.** |
| `ClientHandler.java` | one thread per player: reads its lines and calls the game |
| `QuizGame.java` | the rules: groups, START_GAME, turns, PICK, BUZZ (synchronized), ANSWER, items, END GAME |
| `Database.java` | everything JDBC: login, our table + our 2 categories (INSERT), the board and the A/B/C/D choices (SELECT), saving the scores in **one transaction** |
| `GameTimer.java` | a thread that waits, then tells QuizGame (time is up, next turn...) |
| `Pinger.java` | sends PING every 3 s; the answer gives each player's ping |
| `VoiceRelay.java` | push-to-talk voice over **UDP** port 1204 (same as our Brra Al-Salfa project) |
| `FindReply.java` | answers "where is the server?" over **UDP** port 1205 (the textbook's UDPEchoServer steps) |
| `ServerWindow.java`, `ServerArt.java` | the server window (underground) and its drawing kit |

**Player app (24 files)**

| File | What is inside |
|---|---|
| `QuizClient.java` | the window, connect (nickname first), send, **handleMessage** (every server message), the animations |
| `SignIn.java`, `FindServer.java` | the sign-in pop-up; the FIND button (UDP broadcast) |
| `Receiver.java` | the thread that reads the server's messages |
| `Stage.java` + `CharacterScreen`, `LobbyScreen`, `BoardScreen`, `QuestionScreen`, `ResultsScreen` | the drawing: one file per screen |
| `Player`, `Mover`, `Effect` | a player; something that moves (hero, lift); a coin effect |
| `QBlock`, `Tile`, `Swatch`, `ItemButton`, `ChatBox` | the Mario buttons and the chat |
| `VoiceChat.java` | push-to-talk: microphone → UDP → speakers |
| `Sounds.java` | Mario beeps made in code |
| `ClientArt.java`, `Sprites.java` | the drawing kit and the pixel art |

## The player app (6 screens)

1. **Sign in**: name, **server IP** (the grey hint inside the field says "leave empty if this laptop"; or press **FIND** to fill it in by itself), country.
2. **Character**: LONG / SHORT (pick the colours), our team (Meryem, Nour, Alrayyan), or the Mario crew.
3. **Lobby**: hit a ? block to join RED, GREEN, BLUE or YELLOW. Online list, chat (MY GROUP / EVERYONE), START GAME, HOLD TO TALK.
4. **Board**: 5 categories × 5 blocks. The picker walks to the block. For a high block they walk to the lift (it waits on the ground), ride it up, walk on the row below and jump. The lift goes back down. Items: mushroom (×2), star (skip), ? block (2 wrong answers disappear for your group). **END GAME** ends the game at once (to show the results).
5. **Question**: press BUZZ! (or SPACE). The first buzzer hits **A, B, C or D** (or presses the key). Everybody sees that hero walk to the block and hit it. Right = coins and points. Wrong = minus points, the hero shrinks, that answer is crossed out, and the next buzzer can steal.
6. **Course clear!**: ranking, MVP, fastest buzz, what was saved. The winners walk into the castle, the flag rises, fireworks.

## The server app

* **SERVER LOG**: coloured log, players by group with their **ping** under each face (**click a face to kick** that player), START GAME / NEXT TURN, END GAME, SAVE LOG, STOP SERVER. One turtle per player thread.
* **QUESTION BANK**: this game's clues (table `clue`), `seenjeem_scores`, `category`, and the 4 SQL steps (the last one is the COMMIT).

## Extras (beyond the brief)

| Extra | Where | From the course? |
|---|---|---|
| Voice chat over UDP | `VoiceChat`, `VoiceRelay` | Ch2 UDP (DatagramSocket) |
| FIND the server with a UDP broadcast | `FindServer`, `FindReply` | Ch2 UDP steps 1-9 |
| Scores saved in one transaction (commit / rollback) | `Database.saveScores` | Ch7 transactions |
| Ping (round-trip time) of every player | `Pinger`, `ClientHandler` (PONG) | extra |
| Kick a player from the server window | `ServerWindow`, `QuizServer.kick` | extra |
| Groups + group chat (TEAMCHAT) | `ClientHandler`, `QuizServer.sendToGroup` | extra |
| Sounds made in code, a click on every button, and our own background music (MIDI synthesizer, no files) | `Sounds` | extra |
| TV screen for the projector: type **TV** as the nickname, the window only watches | `ClientHandler.watchAsTV`, `QuizServer.screens` | extra |
| Send a photo in the chat (JPEG as Base64 text over TCP, pops up on every screen) | `QuizClient.sendPhoto`, `ChatBox` (PIC) | extra |
| Private messages: type `@Nour hello` (only Nour gets it) | `QuizServer.sendPrivate` | unicast vs broadcast |
| Fair buzz: the server takes away half of each player's ping, and waits 0.25 s for buzzes still on the network | `QuizGame.buzz`, `firstBuzzer` | latency compensation |
| Rejoin: leave during a game, come back with the same name, keep your score and group | `QuizServer.welcomeBack` | extra |
| ANNOUNCE from the server window: a message on every screen | `ServerWindow` | broadcast |
| Hall of Fame: games, best and total of every player, from all saved games | `Database.hallOfFame` | Ch7 GROUP BY |

## What is different from the brief

* Answers are **choices A/B/C/D** (like our mock-up), not a typed text field. The 3 wrong choices are other answers from the same category in the database. The server still checks the answer and ignores upper/lower case.
* `QUESTION` has 3 more fields (the picker, ×2, and the choices) and `ANSWER:` sends the choice number (0-3).

## Brief requirements and where they are

| Requirement | Where |
|---|---|
| S1 Login to MySQL, print error + SQLState, stop | `Database.connect` |
| S2 Port 1203, thread per player, `Vector` of clients | `QuizServer [S1] [S3]`, `ClientHandler` |
| S3 Nickname first, "has joined", scores | `ClientHandler.run` |
| S4 Chat broadcast | `ClientHandler.handle` (CHAT:, TEAMCHAT:), `QuizServer.broadcast` |
| S5 Board from the database (hint queries) | `Database.readBoard` |
| S6 Our own category with INSERT | `Database.setUp` / `addCategory`: ARABIC DIALECTS (لهجات) and NETWORK PROGRAMMING (one of the 5 columns) |
| S7 Question to everyone, synchronized buzz | `QuizGame.pick`, `sendQuestion`, `buzz` |
| S8 Check the answer, scores, result | `QuizGame.answer`, `check` |
| S9 Save scores in our table, announce winner | `Database.saveScores`, `QuizGame.endGame` |
| S10 Disconnect: remove from Vector, tell everyone | `QuizServer.removePlayer` |
| C1 Board, question, Buzz, answer, scores, Start Game, chat | `QuizClient [C3]`, drawn by the `...Screen` files |
| C2 Nickname pop-up, sent to the server | `SignIn` (a modal `JDialog`) and `QuizClient.connect` |
| C3 Separate thread for server messages | `Receiver` |
| C4 Client never touches the database | no client file imports `java.sql` |

## Folders

* `images/`, `fonts/`: the pictures and fonts.
* `screenshots/`: a full test game with 5 players.
* `.test-harness/`: the test that plays that game (E2E.java) and Shot1.java.
* `old-v3-two-files/`: the version before this one (2 big files, typed answers). `old-v1/`: the first version.
