/* =====================================================================
 *  QuizServer.java  -  "Seen Jeem" (سين جيم) Game Server
 *  CpE 458 - Network Programming - Dr. Mohamad Awad - Project 3
 * ---------------------------------------------------------------------
 *  BIG PICTURE
 *   1. The server logs in to the MySQL server (database jeppdb).
 *      If the login fails, it prints the error + SQLState and stops.
 *   2. The server window opens (the Mario underground).
 *   3. The server waits for players with serverSocket.accept() on
 *      port 1203. Every player gets its OWN ClientHandler thread, and
 *      all the handlers are kept in a Vector called "clients".
 *   4. Every line starts with a prefix (CHAT:, PICK:, BUZZ ...) so the
 *      server and the client know what kind of message it is.
 *
 *  THE FILES OF THE SERVER
 *   QuizServer    -> main, the accept loop, sending to the players  (this file)
 *   ClientHandler -> one thread per player: reads its messages
 *   QuizGame      -> the game rules: turns, pick, buzz, answer, items
 *   Database      -> everything JDBC: login, our tables, the board, the scores
 *   GameTimer     -> a thread that waits, then tells QuizGame (time is up...)
 *   Pinger        -> a thread that measures every player's ping
 *   VoiceRelay    -> push-to-talk voice over UDP (port 1204)
 *   FindReply     -> answers "where is the server?" over UDP (port 1205)
 *   ServerWindow, ServerArt -> the server window (log, players, question bank)
 *
 *  SECTION MAP (search for the tag, e.g. "[S3]")
 *   [S1] Settings      [S2] main      [S3] The accept loop
 *   [S4] Sending to the players       [S5] A player leaves / is kicked
 *   [S6] Names and the log
 *
 *  MESSAGES  (Client -> Server)
 *   <nickname>          first line = the player's name
 *   LOOK:<look>         the character (kind.skin.hair.shirt.back.country)
 *   GROUP:<0-3>         join RED, GREEN, BLUE or YELLOW
 *   CHAT:<text>         chat to everyone      TEAMCHAT:<text>   chat to my group
 *   START_GAME          start a new game     END_GAME   end it now (the results)
 *   PICK:<col>,<row>    the picker chose a block
 *   ITEM:dbl|skip|hint  use the mushroom, the star or the ? block
 *   BUZZ                I know the answer!
 *   ANSWER:<0-3>        my choice: A, B, C or D
 *   PONG:<time>         the answer to PING (to measure the ping)
 *   PRIVATE:<to>:<text> a private message to one player only
 *   PHOTO:<base64 jpg>  a photo for the chat (sent as text over TCP)
 *   FAME                show me the Hall of Fame
 *   #TV                 (instead of a nickname) this window is the TV screen
 *
 *  MESSAGES  (Server -> Client)
 *   WELCOME:<name>                  PLAYERS:<name~group~look>;...
 *   CHAT:<name>: <text>             TEAMCHAT:<name>: <text>
 *   BOARD:<cat1>|...|<cat5>         USED:<col>,<row>
 *   SCORES:<name=points>,...        GROUPS:<red>,<green>,<blue>,<yellow>
 *   ITEMS:<111>,<111>,<111>,<111>   TURN:<group>,<picker>
 *   PICKING:<name>,<col>,<row>      (everyone watches the walk)
 *   QUESTION:<cat>|<value>|<clue>|<picker>|<x2>|<A~B~C~D>
 *   OPEN   TIME:<seconds>   BUZZES:<name=time>,...   BUZZED:<name>
 *   CHOSE:<name>,<choice>           (everyone watches the hero hit the block)
 *   RIGHT:<name>,<points>,<answer>,<choice>     WRONG:<name>,<points>,<choice>
 *   REVEAL:<answer>,<choice>        RESULT:<text>
 *   HINT:<choice>,<choice>          (only to the group: 2 wrong choices)
 *   STATS:...   GAMEOVER:<text>   PING:<time>   KICKED
 *   PRIVATE:<from>><to>: <text>     PHOTO:<name>:<base64 jpg>
 *   ANNOUNCE:<text>   (from the server window, on every screen)
 *   FAME:<name~games~best~total>;...    WELCOME_TV
 *
 *  VOICE  (UDP port 1204, see VoiceRelay)
 *   every packet: [type byte][name (writeUTF)][audio bytes]
 * ===================================================================== */

import java.io.*;
import java.net.*;
import java.util.*;

public class QuizServer {
	// =================================================================
	// [S1] SETTINGS
	// =================================================================
	static final int PORT = 1203; // TCP port for the game
	static final int VOICE_PORT = 1204; // UDP port for push-to-talk voice
	static final int FIND_PORT = 1205; // UDP port for "where is the server?"

	private static ServerSocket serverSocket;

	// all the connected players (one ClientHandler thread each)
	static Vector<ClientHandler> clients = new Vector<ClientHandler>();

	// EXTRA: TV screens (watch only). They get every broadcast but do not play.
	static Vector<ClientHandler> screens = new Vector<ClientHandler>();

	// EXTRA: rejoin. The score and group of players who left during the game
	// (name in lower case -> {score, group, right answers})
	static HashMap<String, int[]> leftPlayers = new HashMap<String, int[]>();

	static VoiceRelay voice = new VoiceRelay();
	static ServerWindow window;
	static int threadCount = 0;

	// =================================================================
	// [S2] main
	// =================================================================
	public static void main(String[] args) {
		// 1. log in to the MySQL server (stops with the error if it fails)
		Database.connect();

		// 2. the server window
		window = new ServerWindow();
		window.setVisible(true);
		log("SQL", "Logged in to " + Database.URL + " as " + Database.USER);

		// 3. our scores table and our own categories
		Database.setUp();

		// 4. the UDP threads: voice chat, "find the server", and the ping
		new Thread(voice).start();
		new FindReply().start();
		new Pinger().start();

		// 5. wait for players
		acceptPlayers();
	}

	// =================================================================
	// [S3] THE ACCEPT LOOP (like MultiEchoServer)
	// =================================================================
	private static void acceptPlayers() {
		try {
			serverSocket = new ServerSocket(PORT);
		} catch (IOException ioEx) {
			System.out.println("\nUnable to set up port " + PORT + "!");
			System.exit(1);
		}
		log("SERVER", "Waiting for players on port " + PORT + "...");

		do {
			try {
				// wait for a player
				Socket client = serverSocket.accept();
				threadCount++;

				// a handler (thread) for this player
				ClientHandler handler = new ClientHandler(client, threadCount);
				clients.add(handler);
				handler.start();
			} catch (IOException ioEx) {
				ioEx.printStackTrace();
			}
		} while (true);
	}

	// =================================================================
	// [S4] SENDING TO THE PLAYERS
	// =================================================================

	// sends a message to every player
	public static void broadcast(String message) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				c.send(message);
			}
		}
		synchronized (screens) {
			for (ClientHandler c : screens) {
				c.send(message);
			}
		}
	}

	// EXTRA: a private message, only to one player (and back to the sender)
	public static void sendPrivate(ClientHandler from, String to, String text) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.equalsIgnoreCase(to)) {
					String message = "PRIVATE:" + from.nickname + ">" + c.nickname + ": " + text;
					c.send(message);
					if (c != from) {
						from.send(message);
					}
					log("PRIVATE", from.nickname + " -> " + c.nickname + " (only they see it)");
					return;
				}
			}
		}
		from.send("CHAT:Server: No player called " + to + ".");
	}

	// sends a message to one group only (group chat, hints)
	public static void sendToGroup(int group, String message) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.group == group) {
					c.send(message);
				}
			}
		}
	}

	// PLAYERS:Meryem~0~L.f3c9a3.3a2416.-.2b2763.KW;Nour~1~mario...
	// (name ~ group ~ look) so every player can draw everybody
	public static void sendPlayers() {
		String list = "";
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.length() > 0) {
					list += c.nickname + "~" + c.group + "~" + c.look + ";";
				}
			}
		}
		broadcast("PLAYERS:" + list);
		window.refresh();
	}

	// SCORES:Ali=400,Sara=-200,...   GROUPS:1400,1000,800,1200
	public static void sendScores() {
		String list = "";
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.length() > 0) {
					list += c.nickname + "=" + c.score + ",";
				}
			}
		}
		broadcast("SCORES:" + list);
		int[] g = QuizGame.groupScore;
		broadcast("GROUPS:" + g[0] + "," + g[1] + "," + g[2] + "," + g[3]);
		window.refresh();
	}

	// how many players are in a group
	public static int membersOf(int group) {
		int n = 0;
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.group == group) {
					n++;
				}
			}
		}
		return n;
	}

	// is this the exact name of a connected player? (used by the voice relay)
	public static boolean isPlayerName(String name) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.equals(name)) {
					return true;
				}
			}
		}
		return false;
	}

	// =================================================================
	// [S5] A PLAYER LEAVES (or the server kicks them)
	// =================================================================
	public static void removePlayer(ClientHandler player) {
		clients.remove(player);
		voice.forget(player.nickname);
		if (QuizGame.gameRunning) {
			// keep the score: if they come back with the same name, they get it back
			leftPlayers.put(player.nickname.toLowerCase(), new int[] {player.score, player.group, player.right});
		}
		log("LEFT", player.nickname + " has left (" + clients.size() + " online)");
		broadcast("CHAT:Server: " + player.nickname + " has left.");
		sendPlayers();
		sendScores();
		QuizGame.playerLeft(player);
	}

	// the server clicked a player's face: tell them, then close their socket
	public static void kick(String name) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.equals(name)) {
					log("KICK", name + " was removed by the server");
					c.send("KICKED");
					c.close(); // their thread ends and calls removePlayer
					return;
				}
			}
		}
	}

	// EXTRA: rejoin. A player who left during this game comes back with the
	// same name: they get their score and their group back.
	public static boolean welcomeBack(ClientHandler player) {
		int[] saved = leftPlayers.remove(player.nickname.toLowerCase());
		if (saved == null || !QuizGame.gameRunning) {
			return false;
		}
		player.score = saved[0];
		player.group = saved[1];
		player.right = saved[2];
		log("REJOIN", player.nickname + " is back: score " + player.score + " and group kept");
		broadcast("CHAT:Server: " + player.nickname + " is back! Score kept: " + player.score);
		return true;
	}

	// =================================================================
	// [S6] NAMES AND THE LOG
	// =================================================================

	// makes a nickname safe for our messages and different from the others
	public static synchronized String uniqueName(String name) {
		name = name.replaceAll("[,=|:;~!]", "").trim();
		if (name.length() == 0) {
			name = "Player";
		}
		if (name.length() > 12) {
			name = name.substring(0, 12);
		}
		String result = name;
		int n = 2;
		while (isTaken(result)) {
			result = name + n;
			n++;
		}
		return result;
	}

	private static boolean isTaken(String name) {
		synchronized (clients) {
			for (ClientHandler c : clients) {
				if (c.nickname.equalsIgnoreCase(name)) {
					return true;
				}
			}
		}
		return false;
	}

	// writes to the window and to the console
	public static void log(String tag, String text) {
		System.out.println("[" + tag + "] " + text);
		if (window != null) {
			window.addLog(tag, text);
		}
	}

	public static void stopServer() {
		log("SERVER", "Server stopped");
		Database.close();
		System.exit(0);
	}
}
