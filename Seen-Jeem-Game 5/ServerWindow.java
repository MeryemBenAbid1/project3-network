/* =====================================================================
 *  ServerWindow.java  -  the server window (Mario underground)
 * ---------------------------------------------------------------------
 *  Tab SERVER LOG:    the coloured log, the players online by group
 *                     (with their ping: click a face to kick the player),
 *                     the controls, and one turtle per player thread.
 *  Tab QUESTION BANK: the clues of this game (table clue), the tables
 *                     seenjeem_scores and category, and the 4 SQL steps.
 *  The drawing kit (fonts, coins, turtles, heroes) is in ServerArt.java.
 * ===================================================================== */

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.swing.*;
import javax.swing.text.*;

class ServerWindow extends JFrame implements ActionListener {
	//Original Mario colours
	static final Color BRICK = new Color(0xc84c0c);
	static final Color BLOCK = new Color(0xfc9838);
	static final Color UNDER = new Color(0x0058f8);
	static final Color UNDER_LIGHT = new Color(0x5cc8fc);
	static final Color GREEN = new Color(0x00a800);
	static final Color PINK = new Color(0xe40058);
	static final Color GOLD = new Color(0xf8b800);
	static final Color LOG_BG = new Color(0x111111);
	static final Color[] GROUP_COLORS = {
	        new Color(0xd82800), new Color(0x00a800), new Color(0x0058f8), new Color(0xf8b800)};

	private JTextPane logPane;
	private JButton logTab, bankTab;
	private JButton turnButton, endButton, saveButton, stopButton, announceButton;
	private JPanel logPanel, bankPanel, stepsPanel, scoresPanel, categoryPanel;
	private Stage stage;
	private SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss");
	private boolean showBank = false;
	private Panel players;
	//Where each face is drawn in the PLAYERS ONLINE panel (to click it)
	private Vector<Rectangle> faces = new Vector<Rectangle>();
	private Vector<String> faceNames = new Vector<String>();
	private String hovered = "";

	public ServerWindow() {
		super("Seen Jeem Server - port " + QuizServer.PORT);
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		stage = new Stage();
		stage.setLayout(null);
		stage.setPreferredSize(new Dimension(1280, 800));
		setContentPane(stage);

		//Tabs at the top
		logTab = new ServerArt.Button("SERVER LOG", BRICK);
		bankTab = new ServerArt.Button("QUESTION BANK", Color.WHITE);
		logTab.setBounds(524, 60, 128, 32);
		bankTab.setBounds(664, 60, 158, 32);

		//SERVER LOG panel (left)
		logPanel = new Panel("SERVER LOG", BRICK);
		logPanel.setBounds(66, 126, 676, 500);
		logPane = new JTextPane();
		logPane.setEditable(false);
		logPane.setBackground(LOG_BG);
		logPane.setFont(ServerArt.body(22));
		logPane.setMargin(new Insets(8, 12, 8, 12));
		JScrollPane scroll = new JScrollPane(logPane);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.setBounds(12, 50, 646, 384);
		logPanel.add(scroll);

		//QUESTION BANK panels (left, shown with the tab)
		bankPanel = new Panel("TABLE clue", UNDER);
		bankPanel.setBounds(66, 126, 692, 380);
		scoresPanel = new Panel("TABLE seenjeem_scores", GREEN);
		scoresPanel.setBounds(66, 538, 330, 86);
		categoryPanel = new Panel("TABLE category", BLOCK);
		categoryPanel.setBounds(424, 538, 334, 86);
		stepsPanel = new Panel("SQL STEPS OF THIS GAME", BRICK);
		stepsPanel.setBounds(784, 126, 434, 498);

		//Players and controls (right)
		players = new Panel("PLAYERS ONLINE", BRICK);
		players.setBounds(762, 126, 456, 290);
		players.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				String name = faceAt(e);
				if (name.length() == 0)
					return;
				int ok = JOptionPane.showConfirmDialog(ServerWindow.this,
				        "Remove " + name + " from the game?", "Kick player", JOptionPane.YES_NO_OPTION);
				if (ok == JOptionPane.YES_OPTION)
					QuizServer.kick(name);
			}
		});
		players.addMouseMotionListener(new MouseMotionAdapter() {
			public void mouseMoved(MouseEvent e) {
				hovered = faceAt(e);
				players.setCursor(Cursor.getPredefinedCursor(
				        hovered.length() > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});
		Panel controls = new Panel("CONTROLS", BRICK);
		controls.setBounds(762, 446, 456, 180);
		turnButton = new ServerArt.Button("START GAME", GREEN);
		endButton = new ServerArt.Button("END GAME", BRICK);
		saveButton = new ServerArt.Button("SAVE LOG", UNDER);
		stopButton = new ServerArt.Button("STOP", PINK);
		announceButton = new ServerArt.Button("ANNOUNCE", GOLD);
		turnButton.setBounds(14, 50, 204, 40);
		endButton.setBounds(232, 50, 204, 40);
		saveButton.setBounds(14, 108, 136, 40);
		announceButton.setBounds(160, 108, 136, 40);
		stopButton.setBounds(306, 108, 130, 40);
		JButton[] buttons = {turnButton, endButton, saveButton, stopButton, announceButton};
		for (JButton b : buttons) {
			b.addActionListener(this);
			controls.add(b);
		}
		logTab.addActionListener(this);
		bankTab.addActionListener(this);

		stage.add(logTab);
		stage.add(bankTab);
		stage.add(logPanel);
		stage.add(players);
		stage.add(controls);
		stage.add(bankPanel);
		stage.add(scoresPanel);
		stage.add(categoryPanel);
		stage.add(stepsPanel);
		players.setName("players");
		showTab(false);

		//Repaint 20 times a second for the turtles and coins
		new javax.swing.Timer(50, this).start();

		pack();
		setResizable(false);
		setLocationRelativeTo(null);
	}

	//The name of the player whose face is under the mouse ("" if none)
	private String faceAt(MouseEvent e) {
		Point p = new Point(e.getX() + players.getX(), e.getY() + players.getY());
		for (int i = 0; i < faces.size(); i++)
			if (faces.get(i).contains(p))
				return faceNames.get(i);
		return "";
	}

	private void showTab(boolean bank) {
		showBank = bank;
		logPanel.setVisible(!bank);
		for (Component c : stage.getComponents())
			if ("players".equals(c.getName()) || (c instanceof Panel && ((Panel) c).label.equals("CONTROLS")))
				c.setVisible(!bank);
		bankPanel.setVisible(bank);
		scoresPanel.setVisible(bank);
		categoryPanel.setVisible(bank);
		stepsPanel.setVisible(bank);
		((ServerArt.Button) logTab).setColor(bank ? Color.WHITE : BRICK);
		((ServerArt.Button) bankTab).setColor(bank ? BRICK : Color.WHITE);
		stage.repaint();
	}

	public void actionPerformed(ActionEvent event) {
		Object source = event.getSource();
		if (source == turnButton) {
			//START GAME when no game runs, NEXT TURN during a game
			new Thread() {
				public void run() {
					if (QuizGame.gameRunning) {
						QuizServer.log("TURN", "The host moved to the next turn");
						QuizGame.nextTurn();
					} else
						QuizGame.startGame("The host");
				}
			}.start();
		} else if (source == endButton)
			new Thread() {
				public void run() {
					QuizGame.endGame();
				}
			}.start();
		else if (source == saveButton)
			saveLog();
		else if (source == announceButton) {
			//EXTRA: a message from the host that pops up on every screen (and the TV)
			String text = JOptionPane.showInputDialog(this, "Message to every screen:", "Announce",
			        JOptionPane.PLAIN_MESSAGE);
			if (text != null && text.trim().length() > 0) {
				QuizServer.log("ANNOUNCE", text.trim());
				QuizServer.broadcast("ANNOUNCE:" + text.trim());
			}
		} else if (source == stopButton)
			QuizServer.stopServer();
		else if (source == logTab)
			showTab(false);
		else if (source == bankTab)
			showTab(true);
		else {
			//The animation timer
			turnButton.setText(QuizGame.gameRunning ? "NEXT TURN" : "START GAME");
			stage.repaint();
		}
	}

	//Adds one coloured line: [time] TAG text
	public void addLog(final String tag, final String text) {
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				StyledDocument doc = logPane.getStyledDocument();
				try {
					doc.insertString(doc.getLength(), "[" + clock.format(new java.util.Date()) + "] ",
					        style(new Color(0x9a9a9a), null));
					if (tag.equals("PICK") || tag.equals("GAME") || tag.equals("SERVER") || tag.equals("TIME")
					        || tag.equals("BUZZ"))
						doc.insertString(
						        doc.getLength(), tag + " " + text + "\n", style(textColor(tag), null));
					else {
						//The tag is a small pixel badge, like in the design
						SimpleAttributeSet badge = style(tag.equals("TURN") || tag.startsWith("CHAT")
						                        || tag.equals("ITEM") || tag.equals("CHOSE")
						                ? Color.BLACK
						                : Color.WHITE,
						        tagColor(tag));
						StyleConstants.setFontFamily(badge, ServerArt.title(10).getFamily());
						StyleConstants.setFontSize(badge, 10);
						doc.insertString(doc.getLength(), " " + tag.replace('_', ' ') + " ", badge);
						doc.insertString(doc.getLength(), " " + text + "\n", style(textColor(tag), null));
					}
				} catch (BadLocationException badEx) {
				}
				logPane.setCaretPosition(doc.getLength());
			}
		});
	}

	private SimpleAttributeSet style(Color text, Color back) {
		SimpleAttributeSet set = new SimpleAttributeSet();
		StyleConstants.setForeground(set, text);
		if (back != null)
			StyleConstants.setBackground(set, back);
		return set;
	}

	//SQL steps keep the colours of the design: SELECT blue, INSERT green...
	private Color tagColor(String tag) {
		if (tag.equals("SELECT"))
			return UNDER;
		if (tag.equals("INSERT") || tag.equals("JOIN") || tag.equals("RIGHT"))
			return GREEN;
		if (tag.equals("CREATE") || tag.equals("SQL"))
			return new Color(0x0088a8);
		if (tag.equals("TURN") || tag.equals("ITEM") || tag.equals("CHOSE"))
			return GOLD;
		if (tag.startsWith("CHAT"))
			return new Color(0xfcbcb0);
		if (tag.equals("COMMIT") || tag.equals("FIND") || tag.equals("VOICE"))
			return GREEN;
		if (tag.equals("WRONG") || tag.equals("ERROR") || tag.equals("LEFT") || tag.equals("KICK")
		        || tag.equals("ROLLBACK"))
			return PINK;
		if (tag.equals("WINNER"))
			return PINK;
		return new Color(0x505050);
	}

	private Color textColor(String tag) {
		if (tag.startsWith("CHAT"))
			return UNDER_LIGHT;
		if (tag.equals("ANSWER"))
			return new Color(0x787878);
		if (tag.equals("WINNER") || tag.equals("PICK") || tag.equals("GAME"))
			return new Color(0xf8d878);
		if (tag.equals("RIGHT") || tag.equals("JOIN"))
			return new Color(0x80d010);
		if (tag.equals("INSERT"))
			return new Color(0x80d010);
		if (tag.equals("SELECT"))
			return new Color(0xfc9838);
		if (tag.equals("WRONG"))
			return new Color(0xff6a6a);
		return new Color(0xfcfcfc);
	}

	private void saveLog() {
		try {
			PrintWriter file = new PrintWriter(new FileWriter("server_log.txt"));
			file.print(logPane.getText());
			file.close();
			QuizServer.log("SERVER", "Log saved to server_log.txt");
		} catch (IOException ioEx) {
			QuizServer.log("ERROR", "Cannot save the log");
		}
	}

	//Called when the players, scores or board change
	public void refresh() {
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				stage.repaint();
			}
		});
	}

	//This computer's address on the network, for the players to type
	static String myAddress() {
		try {
			Enumeration<NetworkInterface> cards = NetworkInterface.getNetworkInterfaces();
			while (cards.hasMoreElements()) {
				Enumeration<InetAddress> addresses = cards.nextElement().getInetAddresses();
				while (addresses.hasMoreElements()) {
					InetAddress a = addresses.nextElement();
					if (a instanceof Inet4Address && !a.isLoopbackAddress())
						return a.getHostAddress();
				}
			}
		} catch (SocketException sockEx) {
		}
		return "127.0.0.1";
	}

	//The whole window: underground background, title, coins, turtles
	class Stage extends JPanel {
		private BufferedImage background = ServerArt.image("bg-console.png");

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			if (background != null)
				g2.drawImage(background, 0, 0, 1284, 804, null);
			else {
				g2.setColor(Color.BLACK);
				g2.fillRect(0, 0, getWidth(), getHeight());
			}

			//Title and address
			g2.setFont(ServerArt.title(18));
			ServerArt.shadowText(g2, "SEEN JEEM SERVER", 64, 76, Color.WHITE);
			g2.setFont(ServerArt.body(26));
			g2.setColor(UNDER_LIGHT);
			g2.drawString(myAddress() + " · port " + QuizServer.PORT + " · MySQL jeppdb", 64, 106);

			//Coins = database rows
			long now = System.currentTimeMillis();
			for (int i = 0; i < 6; i++)
				ServerArt.coin(g2, 974 + i * 38, 64, (int) ((now / 150 + i) % 4));
			g2.setFont(ServerArt.body(20));
			g2.setColor(UNDER_LIGHT);
			g2.drawString("coins = rows in the database", 960, 112);

			paintTurtles(g2, now);
		}

		//Called by each white panel to draw what is inside it (clipped to the panel)
		void paintInside(Graphics2D g2) {
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			if (showBank)
				paintBank(g2);
			else
				paintLogExtras(g2);
		}

		//Under the log: the question number and its time bar. Players: by group.
		private void paintLogExtras(Graphics2D g2) {
			g2.setFont(ServerArt.plex(12, false));
			g2.setColor(new Color(0x6a6a6a));
			String saved = "ALSO SAVED TO server_log.txt";
			g2.drawString(saved, 722 - g2.getFontMetrics().stringWidth(saved), 158);

			//Question progress (bottom of the log panel)
			int x = 66 + 18, y = 126 + 470;
			g2.setFont(ServerArt.body(24));
			g2.setColor(new Color(0xac7c00));
			String text = "NO GAME RUNNING  ·  " + QuizServer.clients.size() + " ONLINE";
			int left = 0;
			if (QuizGame.gameRunning) {
				text = "QUESTION " + Math.min(25, QuizGame.usedCount + 1) + "/25";
				if (QuizGame.questionOpen && QuizGame.buzzersOpen) {
					left = (int) Math.max(0, (QuizGame.timerEnds - System.currentTimeMillis()) / 1000);
					text += " · 0:" + String.format("%02d", left);
				} else if (QuizGame.picker != null)
					text += " · " + QuizGame.GROUPS[QuizGame.turnGroup] + " picks";
			}
			g2.drawString(text, x, y);
			int segX = x + g2.getFontMetrics().stringWidth(text) + 16;
			for (int i = 0; i < 20 && segX + i * 18 < 726; i++) {
				g2.setColor(i < left ? new Color(0x80d010) : new Color(0x222222));
				g2.fillRect(segX + i * 18, y - 18, 15, 20);
			}

			//Players online, one row per group
			int px = 762, py = 126;
			Vector<ClientHandler> list = new Vector<ClientHandler>(QuizServer.clients);
			faces.clear();
			faceNames.clear();
			g2.setFont(ServerArt.plex(15, true));
			g2.setColor(Color.BLACK);
			String count = list.size() + " ONLINE";
			g2.drawString(count, px + 436 - g2.getFontMetrics().stringWidth(count), py + 34);
			for (int gr = -1; gr < 4; gr++) {
				int rowY = py + 88 + gr * 48;
				if (gr == -1)
					rowY = py + 262;
				int sx = px + 140;
				int members = 0;
				for (ClientHandler c : list)
					if (c.group == gr) {
						if (members < 7) {
							int hx = sx + members * 34;
							ServerArt.hero(g2, c.look, gr, hx, rowY - 26, 2);
							faces.add(new Rectangle(hx - 2, rowY - 30, 34, 44));
							faceNames.add(c.nickname);
							//The ping under the face (green fast, orange slow)
							g2.setFont(ServerArt.plex(10, true));
							g2.setColor(c.ping < 0 ? new Color(0x9a9a9a) : c.ping < 80 ? GREEN : BRICK);
							String ms = c.ping < 0 ? "..." : c.ping + "ms";
							g2.drawString(ms, hx + 16 - g2.getFontMetrics().stringWidth(ms) / 2, rowY + 12);
						}
						members++;
					}
				if (gr == -1) {
					if (members > 0) {
						g2.setFont(ServerArt.plex(14, false));
						g2.setColor(new Color(0x6a6a6a));
						g2.drawString("no group yet:", px + 18, rowY);
					}
					continue;
				}
				g2.setColor(GROUP_COLORS[gr]);
				g2.fillRect(px + 18, rowY - 18, 16, 16);
				g2.setColor(Color.BLACK);
				g2.drawRect(px + 18, rowY - 18, 16, 16);
				g2.setFont(ServerArt.body(28));
				g2.drawString(QuizGame.GROUPS[gr], px + 44, rowY);
				g2.setColor(BRICK);
				String s = String.valueOf(QuizGame.groupScore[gr]);
				g2.drawString(s, px + 436 - g2.getFontMetrics().stringWidth(s), rowY);
				if (QuizGame.gameRunning && QuizGame.turnGroup == gr)
					ServerArt.star(g2, px + 380, rowY - 22, 2);
				g2.setColor(Color.BLACK);
				g2.fillRect(px + 18, rowY + 14, 418, 2);
			}
			g2.setFont(ServerArt.body(22));
			g2.setColor(new Color(0x6a6a6a));
			String note = "Host: DR. AWAD · click a face to kick";
			if (hovered.length() > 0) {
				g2.setColor(PINK);
				note = "Click to kick " + hovered;
			}
			g2.drawString(note, px + 18, py + 276);
		}

		//QUESTION BANK tab: the 25 clues of this game and the SQL steps
		private void paintBank(Graphics2D g2) {
			int x = 66 + 18, y = 126 + 64;
			g2.setFont(ServerArt.title(9));
			g2.setColor(Color.BLACK);
			g2.drawString("ID", x, y);
			g2.drawString("CATEGORY", x + 110, y);
			g2.drawString("PTS", x + 290, y);
			g2.drawString("QUESTION", x + 350, y);
			g2.fillRect(x - 4, y + 8, 664, 3);
			g2.setFont(ServerArt.plex(13, false));
			g2.drawString(QuizGame.gameRunning || QuizGame.usedCount > 0
			                ? "25 ROWS · SELECT ... ORDER BY RAND()"
			                : "NO BOARD YET",
			        x + 330, y - 30);

			if (QuizGame.categories[0] == null) {
				g2.setFont(ServerArt.plex(16, false));
				g2.setColor(new Color(0x6a6a6a));
				g2.drawString("Start a game: the board is read from jeppdb.", x, y + 50);
			} else {
				//Show the column of the current question (or the first column)
				int col = QuizGame.questionOpen || QuizGame.picking ? QuizGame.currentCat : 0;
				for (int pass = 0; pass < 2; pass++) {
					int c = pass == 0 ? col : (col + 1) % 5;
					for (int r = 0; r < 5; r++) {
						int ry = y + 38 + (pass * 5 + r) * 30;
						boolean now = (QuizGame.questionOpen || QuizGame.picking) && c == QuizGame.currentCat
						        && r == QuizGame.currentRow;
						if (now) {
							g2.setColor(BLOCK);
							g2.fillRect(x - 4, ry - 21, 664, 30);
						}
						boolean seen = QuizGame.used[c][r];
						g2.setColor(now ? Color.BLACK : new Color(seen ? 0xaaaaaa : 0x6a6a6a));
						g2.setFont(ServerArt.plex(14, false));
						g2.drawString(String.valueOf(QuizGame.clueIds[c][r]), x, ry);
						g2.drawString(cut(QuizGame.categories[c], 15, g2), x + 110, ry);
						g2.drawString(String.valueOf((r + 1) * 200), x + 290, ry);
						g2.setColor(now ? Color.BLACK : (seen ? new Color(0xaaaaaa) : Color.BLACK));
						String q = cut(QuizGame.clues[c][r], 30, g2);
						g2.drawString(q, x + 350, ry);
						if (seen)
							g2.drawLine(
							        x + 350, ry - 5, x + 350 + g2.getFontMetrics().stringWidth(q), ry - 5);
						g2.setColor(seen ? PINK : GREEN);
						g2.fillRect(x + 620, ry - 15, 16, 16);
						g2.setColor(Color.BLACK);
						g2.drawRect(x + 620, ry - 15, 16, 16);
						g2.setStroke(new BasicStroke(
						        1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {4, 4}, 0));
						g2.setColor(new Color(0xd0d0d0));
						g2.drawLine(x - 4, ry + 9, x + 660, ry + 9);
						g2.setStroke(new BasicStroke(1));
					}
				}
			}

			//Small tables: last saved scores, our categories
			g2.setFont(ServerArt.body(24));
			g2.setColor(Color.BLACK);
			g2.drawString(Database.rowsSaved > 0 ? Database.rowsSaved + " rows INSERTed this game"
			                                     : "saved when all 25 are used",
			        66 + 18, 538 + 66);
			g2.drawString("ARABIC DIALECTS · NETWORK PROGRAMMING", 424 + 18, 538 + 66);

			//The SQL steps (right)
			String[][] steps = {{"SELECT", "SELECT k.category_id, k.name", "FROM category k JOIN clue c ...",
			                            "ORDER BY RAND() LIMIT 30", "-- 4 random categories"},
			        {"SELECT", "SELECT c.clue_id, c.question,", "c.answer FROM clue c WHERE",
			                "c.category_id = ? LIMIT 5", "-- 5 clues + 3 wrong choices"},
			        {"INSERT", "INSERT INTO category (name)", "VALUES ('ARABIC DIALECTS')",
			                "INSERT INTO clue VALUES (...)", "-- our own category"},
			        {"COMMIT", "link.setAutoCommit(false);", "INSERT INTO seenjeem_scores ...",
			                "link.commit(); // or rollback()", "-- all scores in 1 transaction"}};
			Color[] colors = {UNDER, UNDER, GREEN, GREEN};
			int current = !QuizGame.gameRunning ? (Database.rowsSaved > 0 ? 3 : 2)
			                                    : (QuizGame.questionOpen || QuizGame.picking ? 1 : 0);
			for (int i = 0; i < 4; i++) {
				int sx = 784 + 16, sy = 126 + 54 + i * 108;
				g2.setColor(new Color(0x151515));
				g2.fillRect(sx, sy, 402, 104);
				g2.setColor(colors[i]);
				g2.fillRect(sx, sy, 8, 104);
				ServerArt.block(g2, sx + 26, sy + 14, 44, String.valueOf(i + 1), i < current);
				ServerArt.pill(g2, steps[i][0], colors[i], sx + 20, sy + 66);
				g2.setFont(ServerArt.body(21));
				for (int l = 1; l < 5; l++) {
					g2.setColor(l == 4 ? new Color(0x80d010)
					                   : (i == current ? new Color(0xfcd8a8) : UNDER_LIGHT));
					g2.drawString(steps[i][l], sx + 94, sy + 4 + l * 22);
				}
			}
		}

		private String cut(String text, int max, Graphics2D g2) {
			if (text == null)
				return "";
			return text.length() > max ? text.substring(0, max - 1) + "…" : text;
		}

		//One turtle per player thread: it jumps when its player sends a message
		private void paintTurtles(Graphics2D g2, long now) {
			Vector<ClientHandler> list = new Vector<ClientHandler>(QuizServer.clients);
			int x = 120;
			g2.setFont(ServerArt.title(8));
			for (ClientHandler c : list) {
				long since = now - c.lastMessage;
				int jump = 0;
				if (since < 500)
					jump = (int) (Math.sin(since / 500.0 * Math.PI) * 26);
				g2.setColor(Color.WHITE);
				String label = "T" + c.number;
				g2.drawString(label, x + 22 - g2.getFontMetrics().stringWidth(label) / 2, 660);
				ServerArt.turtle(g2, x, 670 - jump, 3);
				x += (list.indexOf(c) % 2 == 0) ? 52 : 92;
				if (x > 1000)
					break;
			}
			//The note on the bottom bricks
			g2.setFont(ServerArt.plex(19, true));
			String note = list.isEmpty()
			        ? "WAITING FOR PLAYERS ON PORT " + QuizServer.PORT
			        : "EACH TURTLE = ONE PLAYER'S THREAD · IT JUMPS WHEN ITS PLAYER SENDS A MESSAGE";
			int w = g2.getFontMetrics().stringWidth(note) + 24;
			g2.setColor(Color.BLACK);
			g2.fillRect(64, 718, w + 6, 40);
			g2.setColor(Color.WHITE);
			g2.fillRect(67, 721, w, 34);
			g2.setColor(Color.BLACK);
			g2.drawString(note, 79, 745);
		}
	}

	//A white panel with a black outline and a coloured plate label on top
	class Panel extends JPanel {
		String label;
		private Color plate;

		public Panel(String label, Color plate) {
			this.label = label;
			this.plate = plate;
			setLayout(null);
			setOpaque(false);
		}

		protected void paintComponent(Graphics g) {
			ServerArt.panel((Graphics2D) g, 0, 0, getWidth(), getHeight(), label, plate);
			Graphics2D inside = (Graphics2D) g.create();
			inside.translate(-getX(), -getY());
			stage.paintInside(inside);
			inside.dispose();
		}
	}
}
