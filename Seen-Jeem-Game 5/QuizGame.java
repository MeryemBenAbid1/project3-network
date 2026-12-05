/* =====================================================================
 *  QuizGame.java  -  the game rules (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  All the methods that change the game are "synchronized": many
 *  ClientHandler threads call them at the same time, and synchronized
 *  lets only ONE thread in at a time. That is how the first BUZZ wins.
 *
 *  HOW A QUESTION GOES
 *   1. TURN      the group whose turn it is: one of its players picks
 *   2. PICK      the picker walks to the block (everyone watches, 4 s)
 *   3. QUESTION  everyone gets the clue and the 4 choices A B C D
 *   4. OPEN      the buzzers open (20 s)
 *   5. BUZZ      the first buzz answers (15 s to choose A, B, C or D)
 *   6. ANSWER    the hero walks to the choice and hits it (everyone watches)
 *   7. RIGHT     + points          WRONG  - points, the next buzzer steals
 *   8. after 25 blocks: save the scores (one transaction), the winner
 *
 *  SECTION MAP
 *   [G1] Game data         [G2] Groups and START_GAME    [G3] Turns
 *   [G4] PICK + QUESTION   [G5] BUZZ                     [G6] ANSWER
 *   [G7] Items             [G8] Timers                   [G9] Game over
 * ===================================================================== */

import java.util.*;

class QuizGame {
	// times in seconds: to buzz, to answer, to steal after a wrong answer
	static final int BUZZ_TIME = 20;
	static final int ANSWER_TIME = 15;
	static final int STEAL_TIME = 10;

	// times in milliseconds: the walk to the block, the walk to the choice,
	// and the pause after an answer (the players watch the result)
	static final int WALK_TIME = 4000;
	static final int CHOOSE_TIME = 2000;
	static final int AFTER_ANSWER = 3200;

	// =================================================================
	// [G1] GAME DATA
	// =================================================================
	static final String[] GROUPS = {"RED", "GREEN", "BLUE", "YELLOW"};
	static final String LETTERS = "ABCD";

	static int[] groupScore = new int[4];
	static int[] groupRight = new int[4]; // right answers of each group
	static int[] pickCount = new int[4]; // so every member gets a turn to pick
	static String[] items = {"111", "111", "111", "111"}; // x2, SKIP, HINT left
	static String[] armed = {"", "", "", ""}; // item waiting for the group's next pick

	// the board (filled by Database.readBoard)
	static String[] categories = new String[5];
	static String[][] clues = new String[5][5];
	static String[][] answers = new String[5][5];
	static String[][][] choices = new String[5][5][];
	static long[][] clueIds = new long[5][5];
	static boolean[][] used = new boolean[5][5];
	static int usedCount = 0;
	static boolean gameRunning = false;

	// whose turn it is
	static int turnGroup = -1;
	static ClientHandler picker = null;

	// the question that is open now
	static boolean picking = false; // the picker is walking to the block
	static boolean questionOpen = false;
	static boolean buzzersOpen = false;
	static boolean checking = false; // the hero is walking to the chosen block
	static int currentCat, currentRow, currentValue, rightChoice, chosen;
	static String currentPicker = "";
	static String wrongChoices = ""; // e.g. "13" = B and D were wrong
	static long openedAt; // when the buzzers opened
	static long timerEnds; // for the server window
	static Vector<ClientHandler> buzzOrder = new Vector<ClientHandler>();
	static Vector<ClientHandler> alreadyTried = new Vector<ClientHandler>();
	static Vector<String> buzzList = new Vector<String>(); // name=time, for the players
	static Vector<Double> buzzTimes = new Vector<Double>(); // the fair time of each buzz
	static boolean buzzWindow = false; // EXTRA fair buzz: the first moments after the first buzz
	static final int FAIR_WINDOW = 250; // ms we wait for buzzes that are still on the network
	static int ticket = 0; // changes every time a timer starts or stops

	// numbers for the results screen
	static int correctCount = 0, stealCount = 0;
	static String fastestName = "";
	static double fastestTime = 99;

	// =================================================================
	// [G2] GROUPS AND START_GAME
	// =================================================================
	public static synchronized void joinGroup(ClientHandler player, int g) {
		if (g < 0 || g > 3 || gameRunning) {
			return;
		}
		player.group = g;
		QuizServer.log("JOIN", player.nickname + " joined " + GROUPS[g]);
		QuizServer.broadcast("CHAT:Server: " + player.nickname + " joined " + GROUPS[g] + ".");
		QuizServer.sendPlayers();
	}

	public static synchronized void startGame(String who) {
		if (gameRunning) {
			QuizServer.broadcast("CHAT:Server: A game is already running. Finish the board first!");
			return;
		}
		if (QuizServer.clients.isEmpty() || !Database.readBoard()) {
			return;
		}

		// players who did not hit a group block go to the smallest group
		synchronized (QuizServer.clients) {
			for (ClientHandler c : QuizServer.clients) {
				c.score = 0;
				c.right = 0;
				if (c.group < 0) {
					c.group = smallestGroup();
				}
			}
		}

		// new game: everybody starts from 0
		for (int g = 0; g < 4; g++) {
			groupScore[g] = 0;
			groupRight[g] = 0;
			pickCount[g] = 0;
			items[g] = "111";
			armed[g] = "";
		}
		for (int col = 0; col < 5; col++) {
			for (int row = 0; row < 5; row++) {
				used[col][row] = false;
			}
		}
		usedCount = 0;
		correctCount = 0;
		stealCount = 0;
		Database.rowsSaved = 0;
		fastestName = "";
		fastestTime = 99;
		QuizServer.leftPlayers.clear();
		picking = false;
		questionOpen = false;
		checking = false;
		gameRunning = true;
		turnGroup = -1;
		ticket++;
		QuizServer.log("GAME", who + " started a new game");
		QuizServer.broadcast("BOARD:" + String.join("|", categories));
		QuizServer.broadcast("CHAT:Server: " + who + " started the game!");
		QuizServer.sendPlayers();
		QuizServer.sendScores();
		sendItems();
		nextTurn();
	}

	static int smallestGroup() {
		int best = 0;
		for (int g = 1; g < 4; g++) {
			if (QuizServer.membersOf(g) < QuizServer.membersOf(best)) {
				best = g;
			}
		}
		return best;
	}

	// a player who joins in the middle of a game gets the board too
	public static synchronized void sendGameState(ClientHandler player) {
		if (!gameRunning) {
			return;
		}
		if (player.group < 0) {
			player.group = smallestGroup();
			QuizServer.sendPlayers();
		}
		player.send("BOARD:" + String.join("|", categories));
		for (int col = 0; col < 5; col++) {
			for (int row = 0; row < 5; row++) {
				if (used[col][row]) {
					player.send("USED:" + col + "," + row);
				}
			}
		}
		QuizServer.sendScores();
		sendItems();
		if (picker != null) {
			player.send("TURN:" + turnGroup + "," + picker.nickname);
		}
		if (questionOpen) {
			player.send(questionMessage(false));
		}
	}

	public static void sendItems() {
		QuizServer.broadcast("ITEMS:" + items[0] + "," + items[1] + "," + items[2] + "," + items[3]);
	}

	// =================================================================
	// [G3] TURNS: the next group with players, and one of its members picks
	// =================================================================
	public static synchronized void nextTurn() {
		if (!gameRunning || questionOpen || picking) {
			return;
		}
		for (int step = 1; step <= 4; step++) {
			int g = (turnGroup + step) % 4;
			Vector<ClientHandler> members = new Vector<ClientHandler>();
			synchronized (QuizServer.clients) {
				for (ClientHandler c : QuizServer.clients) {
					if (c.group == g) {
						members.add(c);
					}
				}
			}
			if (!members.isEmpty()) {
				turnGroup = g;
				picker = members.get(pickCount[g] % members.size());
				pickCount[g]++;
				QuizServer.log("TURN", GROUPS[g] + "  ·  " + picker.nickname + " may pick");
				QuizServer.broadcast("TURN:" + g + "," + picker.nickname);
				QuizServer.window.refresh();
				return;
			}
		}
	}

	// =================================================================
	// [G4] PICK: the picker walks to the block, then everyone gets the question
	// =================================================================
	public static synchronized void pick(ClientHandler player, int col, int row) {
		if (!gameRunning || questionOpen || picking || col < 0 || col > 4 || row < 0 || row > 4
		        || used[col][row]) {
			return;
		}
		if (player != picker) {
			player.send("CHAT:Server: It is " + picker.nickname + "'s turn to pick.");
			return;
		}
		picking = true;
		currentCat = col;
		currentRow = row;
		currentValue = (row + 1) * 200;
		currentPicker = player.nickname;
		QuizServer.log("PICK", player.nickname + " picked " + categories[col] + " " + currentValue);
		QuizServer.broadcast("PICKING:" + player.nickname + "," + col + "," + row);
		QuizServer.broadcast(
		        "CHAT:Server: " + player.nickname + " picked " + categories[col] + " for " + currentValue);
		startDelay("QUESTION", WALK_TIME);
	}

	// QUESTION:category|value|clue|picker|x2|A~B~C~D
	private static String questionMessage(boolean doubled) {
		return "QUESTION:" + categories[currentCat] + "|" + currentValue + "|" + clues[currentCat][currentRow]
		        + "|" + currentPicker + "|" + (doubled ? 1 : 0) + "|"
		        + String.join("~", choices[currentCat][currentRow]);
	}

	// after the walk: everyone gets the question
	public static synchronized void sendQuestion() {
		picking = false;
		questionOpen = true;
		buzzersOpen = false;
		checking = false;
		wrongChoices = "";
		buzzOrder.clear();
		alreadyTried.clear();
		buzzList.clear();
		buzzTimes.clear();
		buzzWindow = false;
		rightChoice = Arrays.asList(choices[currentCat][currentRow]).indexOf(answers[currentCat][currentRow]);

		// mushroom: this question is worth double
		boolean doubled = armed[turnGroup].equals("dbl");
		if (doubled) {
			currentValue *= 2;
		}
		QuizServer.log("SELECT",
		        "clue_id " + clueIds[currentCat][currentRow] + "  →  " + QuizServer.clients.size()
		                + " clients");
		QuizServer.log("ANSWER",
		        "(only the server sees this) " + LETTERS.charAt(rightChoice) + " = "
		                + answers[currentCat][currentRow]);
		QuizServer.broadcast(questionMessage(doubled));
		sendBuzzOrder();

		// ? block: the group sees 2 wrong choices
		if (armed[turnGroup].equals("hint")) {
			String wrong = "";
			for (int i = 0; i < 4 && wrong.length() < 3; i++) {
				if (i != rightChoice) {
					wrong += (wrong.length() > 0 ? "," : "") + i;
				}
			}
			QuizServer.sendToGroup(turnGroup, "HINT:" + wrong);
		}
		armed[turnGroup] = "";

		// the players read the question first (it types out on their screens)
		int readTime = Math.min(4500, 900 + clues[currentCat][currentRow].length() * 22);
		startDelay("OPEN", readTime);
		QuizServer.window.refresh();
	}

	public static synchronized void openBuzzers() {
		buzzersOpen = true;
		openedAt = System.currentTimeMillis();
		QuizServer.broadcast("OPEN");
		startTimer(BUZZ_TIME);
	}

	// =================================================================
	// [G5] BUZZ: synchronized, so only one thread at a time can buzz
	// =================================================================
	public static synchronized void buzz(ClientHandler player) {
		if (!questionOpen || !buzzersOpen || buzzOrder.contains(player) || alreadyTried.contains(player)) {
			return;
		}
		// EXTRA: a FAIR buzz. A player with a slow network arrives late, so we take
		// away half of their ping: the time their BUZZ spent travelling to us.
		double arrived = (System.currentTimeMillis() - openedAt) / 1000.0;
		double seconds = arrived;
		if (player.ping > 0) {
			seconds = Math.max(0, arrived - player.ping / 2000.0);
		}

		// in the window, a faster buzz that arrived later still goes before the others
		int place = buzzOrder.size();
		if (buzzWindow) {
			while (place > 0 && seconds < buzzTimes.get(place - 1)) {
				place--;
			}
		}
		int shown = Math.max(0, buzzList.size() - buzzOrder.size()); // wrong buzzers stay on top of the list
		buzzOrder.add(place, player);
		buzzTimes.add(place, seconds);
		buzzList.add(Math.min(buzzList.size(), shown + place), player.nickname + "=" + String.format("%.2f", seconds));
		if (seconds < fastestTime) {
			fastestTime = seconds;
			fastestName = player.nickname;
		}
		QuizServer.log("BUZZ", player.nickname + " arrived at " + String.format("%.2f", arrived) + "s, ping "
		        + player.ping + " ms  ->  fair time " + String.format("%.2f", seconds) + "s");
		sendBuzzOrder();

		// the first buzz: wait a moment for buzzes still on the way, then the fastest answers
		if (buzzOrder.size() == 1 && !checking) {
			buzzWindow = true;
			startDelay("FIRST", FAIR_WINDOW);
		}
	}

	// the fair window is over: the fastest buzzer answers now
	private static void firstBuzzer() {
		buzzWindow = false;
		if (!questionOpen || buzzOrder.isEmpty()) {
			return;
		}
		QuizServer.log("BUZZ", "Fastest (fair): " + buzzOrder.get(0).nickname);
		QuizServer.broadcast("BUZZED:" + buzzOrder.get(0).nickname);
		startTimer(ANSWER_TIME);
	}

	// BUZZES:Omar=0.21!,Sara=0.48   (! = answered wrong)
	private static void sendBuzzOrder() {
		String list = "";
		for (String b : buzzList) {
			list += b + ",";
		}
		QuizServer.broadcast("BUZZES:" + list);
	}

	// =================================================================
	// [G6] ANSWER: the hero walks to the choice, then we check it
	// =================================================================
	public static synchronized void answer(ClientHandler player, int choice) {
		if (!questionOpen || checking || buzzOrder.isEmpty() || buzzOrder.get(0) != player || choice < 0
		        || choice > 3 || wrongChoices.indexOf("" + choice) >= 0) {
			return;
		}
		checking = true;
		chosen = choice;
		QuizServer.log("CHOSE",
		        player.nickname + " hits " + LETTERS.charAt(choice) + " ("
		                + choices[currentCat][currentRow][choice] + ")");
		QuizServer.broadcast("CHOSE:" + player.nickname + "," + choice);
		startDelay("CHECK", CHOOSE_TIME);
	}

	// after the walk: right or wrong? (choice -1 = the time ran out)
	private static void check(int choice) {
		checking = false;
		ClientHandler player = buzzOrder.get(0);
		String correct = answers[currentCat][currentRow];
		int value = currentValue;

		if (choice == rightChoice) {
			player.score += value;
			player.right++;
			correctCount++;
			if (!alreadyTried.isEmpty()) {
				stealCount++;
			}
			groupScore[player.group] += value;
			groupRight[player.group]++;
			QuizServer.log("RIGHT", player.nickname + " chose " + LETTERS.charAt(choice) + "  +" + value);
			QuizServer.broadcast("RIGHT:" + player.nickname + "," + value + "," + correct + "," + choice);
			QuizServer.broadcast(
			        "RESULT:" + player.nickname + " is correct! +" + value + "  (" + correct + ")");
			QuizServer.sendScores();
			closeQuestion();
			return;
		}

		// wrong answer: lose the points, the next buzzer can steal
		player.score -= value;
		groupScore[player.group] -= value;
		buzzOrder.remove(0);
		if (!buzzTimes.isEmpty()) {
			buzzTimes.remove(0);
		}
		alreadyTried.add(player);
		markWrong(player.nickname);
		if (choice >= 0) {
			wrongChoices += choice;
		}
		String said = choice < 0 ? "no answer" : "" + LETTERS.charAt(choice);
		QuizServer.log("WRONG", player.nickname + " chose " + said + "  -" + value);
		QuizServer.broadcast("WRONG:" + player.nickname + "," + value + "," + choice);
		QuizServer.sendScores();
		sendBuzzOrder();

		if (!buzzOrder.isEmpty()) {
			QuizServer.broadcast("RESULT:" + player.nickname + " is wrong (" + said + "). -" + value + "  "
			        + buzzOrder.get(0).nickname + " can steal!");
			QuizServer.broadcast("BUZZED:" + buzzOrder.get(0).nickname);
			startTimer(ANSWER_TIME);
		} else if (alreadyTried.size() >= QuizServer.clients.size() || wrongChoices.length() >= 3) {
			reveal("RESULT:" + player.nickname + " is wrong (" + said + "). -" + value
			        + "  The answer was: " + correct);
		} else {
			QuizServer.broadcast(
			        "RESULT:" + player.nickname + " is wrong (" + said + "). -" + value + "  Buzz to steal!");
			startTimer(STEAL_TIME);
		}
	}

	// nobody got it: show the right block
	private static void reveal(String result) {
		QuizServer.broadcast(result);
		QuizServer.broadcast("REVEAL:" + answers[currentCat][currentRow] + "," + rightChoice);
		closeQuestion();
	}

	// adds a ! after the name in the buzz list (shown crossed out)
	private static void markWrong(String name) {
		for (int i = 0; i < buzzList.size(); i++) {
			if (buzzList.get(i).startsWith(name + "=")) {
				buzzList.set(i, buzzList.get(i) + "!");
			}
		}
	}

	private static void closeQuestion() {
		used[currentCat][currentRow] = true;
		usedCount++;
		questionOpen = false;
		buzzersOpen = false;
		checking = false;
		buzzOrder.clear();
		buzzTimes.clear();
		QuizServer.broadcast("USED:" + currentCat + "," + currentRow);
		QuizServer.window.refresh();
		// the players watch the result, then the next turn (or the castle)
		startDelay(usedCount == 25 ? "END" : "TURN", AFTER_ANSWER);
	}

	// =================================================================
	// [G7] ITEMS: one of each per group
	// =================================================================
	public static synchronized void useItem(ClientHandler player, String item) {
		int g = player.group;
		int index = "dbl skip hint".indexOf(item) / 4; // dbl = 0, skip = 1, hint = 2
		if (!gameRunning || g != turnGroup || questionOpen || picking || item.length() < 3
		        || "dbl skip hint".indexOf(item) < 0 || items[g].charAt(index) != '1') {
			return;
		}
		char[] left = items[g].toCharArray();
		left[index] = '0';
		items[g] = new String(left);
		QuizServer.log("ITEM", player.nickname + " used " + item.toUpperCase() + " for " + GROUPS[g]);
		sendItems();
		if (item.equals("skip")) {
			QuizServer.broadcast("CHAT:Server: " + GROUPS[g] + " used the star and skipped the turn.");
			nextTurn();
		} else {
			armed[g] = item;
			QuizServer.broadcast("CHAT:Server: " + GROUPS[g] + " used "
			        + (item.equals("dbl") ? "the mushroom: next question x2!" : "a hint block."));
		}
	}

	// =================================================================
	// [G8] TIMERS: every timer gets a ticket. A new timer (or a closed
	//      question) changes the ticket, so the old timer is ignored.
	// =================================================================

	// a countdown the players see (TIME:20)
	private static void startTimer(int seconds) {
		timerEnds = System.currentTimeMillis() + seconds * 1000L;
		startDelay("TIMEUP", seconds * 1000);
		QuizServer.broadcast("TIME:" + seconds);
	}

	private static void startDelay(String step, int milliseconds) {
		ticket++;
		new GameTimer(step, milliseconds, ticket).start();
	}

	// GameTimer calls this when its time is over
	public static synchronized void afterDelay(String step, int delayTicket) {
		if (delayTicket != ticket) {
			return; // an old timer: ignore it
		}
		if (step.equals("QUESTION")) {
			sendQuestion();
		} else if (step.equals("OPEN")) {
			openBuzzers();
		} else if (step.equals("CHECK")) {
			check(chosen);
		} else if (step.equals("TURN")) {
			nextTurn();
		} else if (step.equals("END")) {
			endGame();
		} else if (step.equals("FIRST")) {
			firstBuzzer();
		} else if (step.equals("TIMEUP")) {
			timeUp();
		}
	}

	private static void timeUp() {
		if (!questionOpen) {
			return;
		}
		if (!buzzOrder.isEmpty()) {
			// the player who buzzed did not choose in time
			QuizServer.log("TIME", buzzOrder.get(0).nickname + " ran out of time");
			check(-1);
		} else {
			QuizServer.log("TIME", "Nobody buzzed. Answer: " + answers[currentCat][currentRow]);
			reveal("RESULT:Time's up! The answer was: " + answers[currentCat][currentRow]);
		}
	}

	// =================================================================
	// [G9] GAME OVER: save the scores and announce the winner
	// =================================================================
	public static synchronized void endGame() {
		if (!gameRunning) {
			return;
		}
		gameRunning = false;
		questionOpen = false;
		picking = false;
		ticket++;

		// the winning group: the highest group score
		int win = 0;
		for (int g = 1; g < 4; g++) {
			if (QuizServer.membersOf(g) > 0
			        && (QuizServer.membersOf(win) == 0 || groupScore[g] > groupScore[win])) {
				win = g;
			}
		}

		// MVP: the player with the most right answers
		String mvp = "";
		int mvpRight = -1;
		synchronized (QuizServer.clients) {
			for (ClientHandler c : QuizServer.clients) {
				if (c.right > mvpRight) {
					mvpRight = c.right;
					mvp = c.nickname;
				}
			}
			// every score in our own table, in one transaction
			Database.saveScores(QuizServer.clients);
		}
		QuizServer.broadcast("CHAT:Server: All-time best:" + Database.bestScores());

		if (QuizServer.clients.isEmpty()) {
			return;
		}
		QuizServer.log("WINNER", GROUPS[win] + " with " + groupScore[win] + " points");
		QuizServer.broadcast("STATS:" + win + "," + correctCount + "," + stealCount + "," + Database.rowsSaved
		        + "," + mvp + "," + mvpRight + "," + fastestName + ","
		        + (fastestName.length() > 0 ? String.format("%.2f", fastestTime) : "-") + ","
		        + groupRight[win] + "," + usedCount);
		QuizServer.broadcast("GAMEOVER:" + GROUPS[win] + " wins with " + groupScore[win] + " points!");
		QuizServer.window.refresh();
	}

	// END GAME NOW (for the demo): stop the board here and show the results
	public static synchronized void endNow(String who) {
		if (!gameRunning) {
			return;
		}
		QuizServer.log("GAME", who + " ended the game early");
		QuizServer.broadcast("CHAT:Server: " + who + " ended the game. Off to the castle!");
		endGame();
	}

	// a player left: take them out of the buzz order (and pass the turn on)
	public static synchronized void playerLeft(ClientHandler player) {
		alreadyTried.remove(player);
		boolean wasAnswering = !buzzWindow && !buzzOrder.isEmpty() && buzzOrder.get(0) == player;
		int at = buzzOrder.indexOf(player);
		if (at >= 0 && at < buzzTimes.size()) {
			buzzTimes.remove(at);
		}
		buzzOrder.remove(player);
		if (questionOpen && wasAnswering && !checking) {
			sendBuzzOrder();
			if (!buzzOrder.isEmpty()) {
				QuizServer.broadcast("BUZZED:" + buzzOrder.get(0).nickname);
				startTimer(ANSWER_TIME);
			} else {
				startTimer(STEAL_TIME);
			}
		}
		if (questionOpen && wasAnswering && checking) {
			// they left while walking to the block: the answer still counts as missed
			checking = false;
			sendBuzzOrder();
			startTimer(buzzOrder.isEmpty() ? STEAL_TIME : ANSWER_TIME);
			if (!buzzOrder.isEmpty()) {
				QuizServer.broadcast("BUZZED:" + buzzOrder.get(0).nickname);
			}
		}
		// it was their turn to pick: the turn moves on
		if (gameRunning && player == picker && !questionOpen && !picking) {
			nextTurn();
		}
	}
}
