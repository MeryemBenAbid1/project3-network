/* =====================================================================
 *  Database.java  -  everything JDBC (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  The jepp database (jeppdb) has 2 tables that we use:
 *     category (category_id, name)
 *     clue     (clue_id, game_id, category_id, question, answer)
 *  and we add our own table:
 *     seenjeem_scores (score_id, nickname, score, played_on)
 *
 *   connect()     DriverManager.getConnection, or print the error + stop
 *   setUp()       CREATE TABLE seenjeem_scores + INSERT our 2 categories (ARABIC DIALECTS, NETWORK PROGRAMMING)
 *   readBoard()   SELECT 5 categories and 5 clues each, and the choices
 *   saveScores()  INSERT every score in ONE transaction (commit / rollback)
 *   bestScores()  SELECT the all-time best 3
 *
 *  Only the server uses the database. The client never imports java.sql.
 * ===================================================================== */

import java.sql.*;
import java.util.*;

class Database {
	// change the password to your own MySQL password
	static final String URL = "jdbc:mysql://localhost:3306/jeppdb";
	static final String USER = "root";
	private static final String PASSWORD = "seenjeem123";

	private static Connection link;
	private static Statement statement;
	private static ResultSet results;

	// the topics our group chose from the category table
	private static final String TOPICS = "'WORLD CAPITALS','WORLD GEOGRAPHY','ASIAN GEOGRAPHY','ISLANDS',"
	        + "'MOUNTAINS','ASTRONOMY','SCIENCE','THE HUMAN BODY','WEATHER',"
	        + "'DINOSAURS','FOOD','FOOD & DRINK','FRUITS & VEGETABLES','SPORTS',"
	        + "'VIDEO GAMES','LANGUAGES','INVENTIONS','GAMES'";

	// our own categories (added with INSERT in setUp)
	private static final String OUR_TOPICS = "'ARABIC DIALECTS','NETWORK PROGRAMMING'";

	// skip the clues that need a picture or a video
	private static final String NO_MEDIA = "c.question NOT LIKE '%Clue Crew%'"
	        + " AND c.question NOT LIKE '%seen here%' AND c.question NOT LIKE '%<%'";

	// numbers for the server window
	static int rowsSaved = 0;
	static String lastSave = ""; // "COMMIT" or "ROLLBACK"

	// =================================================================
	// 1. LOG IN (if it fails: the error, the SQLState, and stop)
	// =================================================================
	public static void connect() {
		try {
			link = DriverManager.getConnection(URL, USER, PASSWORD);
		} catch (SQLException sqlEx) {
			System.out.println("* Unable to connect to the database! *");
			System.out.println("Error: " + sqlEx.getMessage());
			System.out.println("SQLState: " + sqlEx.getSQLState());
			System.exit(1);
		}
		System.out.println("Logged in to " + URL + " as " + USER);
	}

	public static void close() {
		try {
			link.close();
		} catch (SQLException sqlEx) {
			// closing anyway
		}
	}

	// =================================================================
	// 2. OUR TABLE AND OUR OWN CATEGORIES
	// =================================================================
	public static void setUp() {
		try {
			statement = link.createStatement();

			results = statement.executeQuery("SELECT COUNT(*) FROM clue");
			results.next();
			QuizServer.log("SELECT", "jeppdb has " + String.format("%,d", results.getInt(1)) + " clues");

			// our own table for the final scores
			statement.executeUpdate("CREATE TABLE IF NOT EXISTS seenjeem_scores ("
			        + "score_id INT AUTO_INCREMENT PRIMARY KEY, "
			        + "nickname VARCHAR(50), score INT, played_on DATETIME)");
			QuizServer.log("CREATE", "Table seenjeem_scores is ready");

			// our own categories (5 questions each)
			// our dialects category (لهجات): the reason every team adds its own category
			addCategory("ARABIC DIALECTS",
			        new String[][] {
			                {"In the Kuwaiti dialect, a guest is greeted with \"hala wallah\", which means this",
			                        "Welcome"},
			                {"In Egyptian Arabic, \"ana mabsoot\" means \"I am\" this", "Happy"},
			                {"In Tunisian Arabic, \"barsha\" means this", "A lot"},
			                {"In the Kuwaiti dialect, \"baachir\" is this day", "Tomorrow"},
			                {"In Lebanese Arabic, you ask a friend this with \"kifak?\"", "How are you?"}});

			addCategory("NETWORK PROGRAMMING",
			        new String[][] {
			                {"This Java class waits for clients with its accept() method", "ServerSocket"},
			                {"This protocol is reliable and connection-oriented, unlike UDP", "TCP"},
			                {"In Brra Al-Salfa, the server kept its connected clients in this collection",
			                        "Vector"},
			                {"This JDBC method runs a SELECT and gives back a ResultSet", "executeQuery"},
			                {"This Java keyword lets only one thread at a time run a method",
			                        "synchronized"}});
		} catch (SQLException sqlEx) {
			QuizServer.log("ERROR", "Database set-up failed: " + sqlEx.getMessage());
		}
	}

	// adds one category and its 5 clues, only if it is not there yet
	private static void addCategory(String name, String[][] qa) throws SQLException {
		results = statement.executeQuery("SELECT COUNT(*) FROM category WHERE name = '" + name + "'");
		results.next();
		if (results.getInt(1) > 0) {
			QuizServer.log("SELECT", "Our category " + name + " is already in the database");
			return;
		}

		statement.executeUpdate("INSERT INTO category (name) VALUES ('" + name + "')");
		results = statement.executeQuery("SELECT MAX(category_id) FROM category");
		results.next();
		int categoryId = results.getInt(1);

		// a clue_id that is not used yet
		results = statement.executeQuery("SELECT MAX(clue_id) FROM clue");
		results.next();
		long clueId = results.getLong(1) + 1;

		for (int i = 0; i < 5; i++) {
			statement.executeUpdate("INSERT INTO clue VALUES (" + (clueId + i) + ", 1, " + categoryId + ", '"
			        + sql(qa[i][0]) + "', '" + sql(qa[i][1]) + "')");
		}
		QuizServer.log("INSERT", "Added our category " + name + " (id " + categoryId + ") with 5 clues");
	}

	// doubles the ' so a text can go inside an SQL string
	private static String sql(String text) {
		return text.replace("'", "''");
	}

	// =================================================================
	// 3. THE BOARD: 5 categories x 5 clues, and 4 choices for each clue
	//    (fills QuizGame.categories, clues, answers, choices, clueIds)
	// =================================================================
	public static boolean readBoard() {
		try {
			statement = link.createStatement();

			// a. 4 random categories from our topics (5 clues or more, no repeated names)
			results = statement.executeQuery("SELECT k.category_id, k.name FROM category k JOIN clue c "
			        + "ON k.category_id = c.category_id "
			        + "WHERE k.name IN (" + TOPICS + ") AND " + NO_MEDIA + " "
			        + "GROUP BY k.category_id, k.name HAVING COUNT(*) >= 5 "
			        + "ORDER BY RAND() LIMIT 30");
			int[] ids = new int[5];
			int found = 0;
			while (found < 4 && results.next()) {
				String name = results.getString(2);
				if (!Arrays.asList(QuizGame.categories).subList(0, found).contains(name)) {
					ids[found] = results.getInt(1);
					QuizGame.categories[found] = name;
					found++;
				}
			}

			// b. one of our own categories is always on the board
			results = statement.executeQuery("SELECT category_id, name FROM category "
			        + "WHERE name IN (" + OUR_TOPICS + ") ORDER BY RAND() LIMIT 1");
			results.next();
			ids[4] = results.getInt(1);
			QuizGame.categories[4] = results.getString(2);
			QuizServer.log("SELECT", "5 random categories: " + String.join(" | ", QuizGame.categories));

			// c. 5 clues for each category
			for (int col = 0; col < 5; col++) {
				results = statement.executeQuery("SELECT c.clue_id, c.question, c.answer FROM clue c "
				        + "WHERE c.category_id = " + ids[col] + " AND " + NO_MEDIA
				        + " ORDER BY c.clue_id LIMIT 5");
				int row = 0;
				while (results.next()) {
					QuizGame.clueIds[col][row] = results.getLong(1);
					QuizGame.clues[col][row] = results.getString(2);
					QuizGame.answers[col][row] = shortAnswer(results.getString(3));
					row++;
				}
			}
			QuizServer.log("SELECT", "Read 25 clues (5 per category)");

			// d. the wrong choices: other answers from the same category name
			for (int col = 0; col < 5; col++) {
				results = statement.executeQuery("SELECT DISTINCT c.answer FROM clue c "
				        + "JOIN category k ON k.category_id = c.category_id "
				        + "WHERE k.name = '" + sql(QuizGame.categories[col]) + "' ORDER BY RAND() LIMIT 40");
				Vector<String> pool = new Vector<String>();
				while (results.next()) {
					pool.add(shortAnswer(results.getString(1)));
				}
				for (int row = 0; row < 5; row++) {
					QuizGame.choices[col][row] = makeChoices(QuizGame.answers[col][row], pool, col);
				}
			}
			QuizServer.log("SELECT", "Read the wrong choices (other answers of the same category)");
			return true;
		} catch (SQLException sqlEx) {
			QuizServer.log("ERROR", "Cannot read the board: " + sqlEx.getMessage());
			return false;
		}
	}

	// the right answer + 3 wrong ones, in a random order
	private static String[] makeChoices(String correct, Vector<String> pool, int col) {
		Vector<String> list = new Vector<String>();
		list.add(correct);
		for (String a : pool) {
			addChoice(list, a);
		}
		// not enough? take answers from the other columns of the board
		for (int c = 0; c < 5 && list.size() < 4; c++) {
			for (int r = 0; r < 5; r++) {
				if (c != col && QuizGame.answers[c][r] != null) {
					addChoice(list, QuizGame.answers[c][r]);
				}
			}
		}
		Collections.shuffle(list);
		return list.toArray(new String[0]);
	}

	private static void addChoice(Vector<String> list, String answer) {
		if (list.size() >= 4 || answer.length() == 0 || answer.length() > 28) {
			return;
		}
		for (String a : list) {
			if (a.equalsIgnoreCase(answer)) {
				return;
			}
		}
		list.add(answer);
	}

	// "(Abraham) Lincoln" -> "Lincoln", and no characters that break our messages
	private static String shortAnswer(String answer) {
		String a = answer.replaceAll("\\(.*?\\)", "").replace("\\", "").replaceAll("[~|,]", " ").trim();
		if (a.length() == 0) {
			a = answer.replaceAll("[()~|,\\\\]", "").trim();
		}
		return a.replaceAll(" +", " ");
	}

	// =================================================================
	// 4. SAVE THE SCORES: one transaction, all the rows or none (Ch7)
	// =================================================================
	public static void saveScores(Vector<ClientHandler> players) {
		try {
			statement = link.createStatement();
			link.setAutoCommit(false);
			try {
				for (ClientHandler c : players) {
					statement.executeUpdate("INSERT INTO seenjeem_scores (nickname, score, played_on) "
					        + "VALUES ('" + sql(c.nickname) + "', " + c.score + ", NOW())");
					QuizServer.log("INSERT", "seenjeem_scores: " + c.nickname + " = " + c.score);
				}
				link.commit();
				rowsSaved = players.size();
				lastSave = "COMMIT";
				QuizServer.log("COMMIT", rowsSaved + " rows saved together");
			} catch (SQLException sqlEx) {
				link.rollback();
				rowsSaved = 0;
				lastSave = "ROLLBACK";
				QuizServer.log("ROLLBACK", "SQL error! Changes aborted: " + sqlEx.getMessage());
			}
			link.setAutoCommit(true);
		} catch (SQLException sqlEx) {
			QuizServer.log("ERROR", "Cannot save the scores: " + sqlEx.getMessage());
		}
	}

	// EXTRA: the Hall of Fame. One row per player from ALL the games ever saved:
	// games played, best score, total points (GROUP BY + COUNT, MAX, SUM)
	// FAME:Omar~4~2400~5200;Sara~2~1800~2600;...
	public static String hallOfFame() {
		String rows = "";
		try {
			statement = link.createStatement();
			results = statement.executeQuery("SELECT nickname, COUNT(*), MAX(score), SUM(score) "
			        + "FROM seenjeem_scores GROUP BY nickname ORDER BY MAX(score) DESC LIMIT 8");
			while (results.next()) {
				rows += results.getString(1) + "~" + results.getInt(2) + "~" + results.getInt(3) + "~"
				        + results.getInt(4) + ";";
			}
			QuizServer.log("SELECT", "Hall of Fame: GROUP BY nickname");
		} catch (SQLException sqlEx) {
			QuizServer.log("ERROR", "Cannot read the Hall of Fame: " + sqlEx.getMessage());
		}
		return rows;
	}

	// the all-time best 3 from our table, e.g. "  1. Omar 2400  2. Sara 1800"
	public static String bestScores() {
		String top = "";
		try {
			statement = link.createStatement();
			results = statement.executeQuery("SELECT nickname, score FROM seenjeem_scores "
			        + "ORDER BY score DESC LIMIT 3");
			int place = 1;
			while (results.next()) {
				top += "  " + place + ". " + results.getString(1) + " " + results.getInt(2);
				place++;
			}
			QuizServer.log("SELECT", "All-time best:" + top);
		} catch (SQLException sqlEx) {
			QuizServer.log("ERROR", "Cannot read the best scores: " + sqlEx.getMessage());
		}
		return top;
	}
}
