/* =====================================================================
 *  ClientHandler.java  -  one thread per player (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  Like the ClientHandler of MultiEchoServer: it gets the player's socket,
 *  makes a Scanner (to read) and a PrintWriter (to write), and its run()
 *  reads the player's lines one by one until the player leaves.
 *  Every line starts with a prefix, so run() knows what to do with it.
 * ===================================================================== */

import java.io.*;
import java.net.*;
import java.util.*;

class ClientHandler extends Thread {
	private Socket client;
	private Scanner input;
	private PrintWriter output;

	String nickname = "";
	int score = 0;
	int right = 0; // right answers in this game (for the MVP)
	int group = -1; // 0 RED, 1 GREEN, 2 BLUE, 3 YELLOW, -1 = no group yet
	String look = "L.f3c9a3.3a2416.-.2b2763.KW"; // kind.skin.hair.shirt.back.country
	int number; // thread number shown in the server window (T1, T2...)
	long lastMessage = 0; // when this player last sent something (the turtle jumps)
	int ping = -1; // round trip time in ms (from PING / PONG)
	boolean tv = false; // EXTRA: a TV screen (watch only)

	public ClientHandler(Socket socket, int threadNumber) {
		client = socket;
		number = threadNumber;
		try {
			input = new Scanner(client.getInputStream(), "UTF-8");
			output = new PrintWriter(new OutputStreamWriter(client.getOutputStream(), "UTF-8"), true);
		} catch (IOException ioEx) {
			ioEx.printStackTrace();
		}
	}

	public void send(String message) {
		output.println(message);
	}

	public void run() {
		try {
			// the first line is the nickname ("#TV" = a TV screen that only watches)
			String first = input.nextLine();
			if (first.equals("#TV")) {
				watchAsTV();
				return;
			}
			nickname = QuizServer.uniqueName(first);
			QuizServer.log("JOIN",
			        nickname + " joined on thread T" + number + "  ("
			                + client.getInetAddress().getHostAddress() + ")");
			send("WELCOME:" + nickname);
			if (!QuizServer.welcomeBack(this)) {
				QuizServer.broadcast("CHAT:Server: " + nickname + " has joined.");
			}
			QuizServer.sendPlayers();
			QuizServer.sendScores();
			QuizGame.sendGameState(this);

			String message = input.nextLine();
			while (true) {
				lastMessage = System.currentTimeMillis();
				handle(message);
				message = input.nextLine();
			}
		} catch (NoSuchElementException noSuchEx) {
			// the player closed the game (or was kicked)
		}

		if (nickname.length() > 0) {
			QuizServer.removePlayer(this);
		} else {
			QuizServer.clients.remove(this);
		}
		close();
	}

	// EXTRA: the TV screen. It is moved from "clients" to "screens", so it gets
	// every broadcast but never plays (no name, no group, no turn).
	private void watchAsTV() {
		tv = true;
		QuizServer.clients.remove(this);
		QuizServer.screens.add(this);
		QuizServer.log("TV", "A TV screen joined on thread T" + number);
		send("WELCOME_TV");
		QuizServer.sendPlayers();
		QuizServer.sendScores();
		QuizGame.sendGameState(this);
		try {
			while (true) {
				input.nextLine(); // the TV sends nothing important: just wait
			}
		} catch (NoSuchElementException noSuchEx) {
			// the TV window was closed
		}
		QuizServer.screens.remove(this);
		QuizServer.log("TV", "The TV screen closed");
		close();
	}

	// one message from the player
	private void handle(String message) {
		try {
			if (message.startsWith("CHAT:")) {
				QuizServer.log("CHAT", nickname + ": " + message.substring(5));
				QuizServer.broadcast("CHAT:" + nickname + ": " + message.substring(5));
			} else if (message.startsWith("TEAMCHAT:") && group >= 0) {
				QuizServer.log("CHAT " + QuizGame.GROUPS[group], nickname + ": " + message.substring(9));
				QuizServer.sendToGroup(group, "TEAMCHAT:" + nickname + ": " + message.substring(9));
			} else if (message.startsWith("PRIVATE:")) {
				// PRIVATE:Nour:see you at the castle
				String rest = message.substring(8);
				int colon = rest.indexOf(':');
				QuizServer.sendPrivate(this, rest.substring(0, colon).trim(), rest.substring(colon + 1).trim());
			} else if (message.startsWith("PHOTO:")) {
				// a small JPEG picture, as Base64 text, sent to everyone
				QuizServer.log("PHOTO", nickname + " sent a photo (" + (message.length() * 3 / 4 / 1024) + " KB)");
				QuizServer.broadcast("PHOTO:" + nickname + ":" + message.substring(6));
			} else if (message.equals("FAME")) {
				send("FAME:" + Database.hallOfFame());
			} else if (message.startsWith("LOOK:")) {
				look = message.substring(5).replaceAll("[;~]", "");
				QuizServer.sendPlayers();
			} else if (message.startsWith("GROUP:")) {
				QuizGame.joinGroup(this, Integer.parseInt(message.substring(6).trim()));
			} else if (message.equals("START_GAME")) {
				QuizGame.startGame(nickname);
			} else if (message.equals("END_GAME")) {
				QuizGame.endNow(nickname);
			} else if (message.startsWith("PICK:")) {
				String[] parts = message.substring(5).split(",");
				QuizGame.pick(this, Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
			} else if (message.startsWith("ITEM:")) {
				QuizGame.useItem(this, message.substring(5).trim());
			} else if (message.equals("BUZZ")) {
				QuizGame.buzz(this);
			} else if (message.startsWith("ANSWER:")) {
				QuizGame.answer(this, Integer.parseInt(message.substring(7).trim()));
			} else if (message.startsWith("PONG:")) {
				// ping = now - the time we sent in PING
				ping = (int) (System.currentTimeMillis() - Long.parseLong(message.substring(5).trim()));
			}
		} catch (NumberFormatException numEx) {
			// a broken message: ignore it
		} catch (StringIndexOutOfBoundsException textEx) {
			// a broken message: ignore it
		} catch (ArrayIndexOutOfBoundsException indexEx) {
			// a broken message: ignore it
		}
	}

	public void close() {
		try {
			client.close();
		} catch (IOException ioEx) {
			// already closed
		}
	}
}
