/* =====================================================================
 *  QuizClient.java  -  "Seen Jeem" (سين جيم) Player App
 *  CpE 458 - Network Programming - Dr. Mohamad Awad - Project 3
 * ---------------------------------------------------------------------
 *  BIG PICTURE
 *   1. The sign-in pop-up asks for the nickname and the server's IP.
 *   2. connect() opens a Socket to the server (port 1203), makes a
 *      Scanner + PrintWriter, and sends the nickname as the first line.
 *   3. A Receiver thread reads the server's lines, and handleMessage()
 *      changes the game (on the Swing thread).
 *   4. The client NEVER touches the database (no java.sql here).
 *
 *  THE FILES OF THE PLAYER APP
 *   QuizClient    -> the window, the buttons, connect, handleMessage (this file)
 *   SignIn        -> the sign-in pop-up (a modal JDialog)   FindServer -> FIND (UDP)
 *   Receiver      -> the thread that reads the server's messages
 *   Stage         -> draws the world; one file per screen:
 *                    CharacterScreen, LobbyScreen, BoardScreen, QuestionScreen, ResultsScreen
 *   Player, Mover, Effect          -> a player, something that moves, a coin effect
 *   QBlock, Tile, Swatch, ItemButton, ChatBox -> the Mario buttons and the chat
 *   VoiceChat     -> push-to-talk voice over UDP (port 1204)
 *   Sounds        -> Mario beeps made in code
 *   ClientArt, Sprites -> the drawing kit (fonts, panels, castle, heroes, flags)
 *
 *  THE 6 SCREENS
 *   1 SIGN IN   2 CHARACTER   3 LOBBY (groups + chat)   4 BOARD (pick a block)
 *   5 QUESTION  (BUZZ first, then hit A, B, C or D)     6 RESULTS (the castle)
 *
 *  SECTION MAP (search for the tag, e.g. "[C6]")
 *   [C1] Settings and game data     [C2] main + connect     [C3] Building the window
 *   [C4] Changing screens           [C5] Clicks and keys    [C6] Messages from the server
 *   [C7] Animations (the walk, the lift, the coins, the castle)
 *  The messages are listed at the top of QuizServer.java.
 * ===================================================================== */

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class QuizClient extends JFrame implements ActionListener {
	//[C1] Settings ------------------------------------------------
	static final int PORT = 1203;
	static final int GY = 702; //Top of the ground (the bricks)
	static final String[] GROUPS = {"RED", "GREEN", "BLUE", "YELLOW"};
	static final Color[] GROUP_COLORS = {
	        new Color(0xd82800), new Color(0x00a800), new Color(0x0058f8), new Color(0xf8b800)};
	static final int GOAL = 3000; //Score that puts a runner at the flag

	//The screens
	static final String SIGN_IN = "SIGN IN", CHARACTER = "CHARACTER", LOBBY = "LOBBY", BOARD = "BOARD",
	                    QUESTION = "QUESTION", RESULTS = "RESULTS";
	String screen = SIGN_IN;

	//Network
	private Socket socket;
	private Scanner input;
	private PrintWriter output;
	String myName = "";
	String serverName = "localhost";

	//Players: name, group and look (from the PLAYERS message)
	Vector<Player> players = new Vector<Player>();
	Player me = new Player("You");
	HashMap<String, Integer> scores = new HashMap<String, Integer>();
	int[] groupScore = new int[4];
	int[] shownScore = new int[4]; //HUD score (counts up as coins arrive)
	String[] items = {"111", "111", "111", "111"};
	String armedItem = "";
	boolean joinedGroup = false;

	//The board
	String[] categories = new String[5];
	boolean[][] used = new boolean[5][5];
	boolean gameRunning = false;
	int turnGroup = -1;
	String pickerName = "";
	boolean busy = false; //Someone is walking to a block

	//The open question
	int qCat, qRow, qValue;
	String qText = "", qPicker = "";
	boolean qDouble = false;
	int typed = 0; //Letters of the question shown so far
	long typeStart;
	boolean buzzersOpen = false, iBuzzed = false, iTried = false, iAnswer = false;
	Vector<String[]> buzzList = new Vector<String[]>(); //name, time, "!" if wrong
	String answering = "";
	long timerEnds = 0;
	int timerTotal = 20;
	String status = "", rule = "", answerShown = "", hint = "";
	Color ruleColor = new Color(0x6a6a6a);
	boolean answerGreen = false;
	String[] choices = {"", "", "", ""}; //The 4 answers under A, B, C, D
	boolean[] crossed = new boolean[4]; //Wrong (or removed by the hint)
	int rightChoice = -1;

	//Results
	String[] stats = null; //winner, correct, steals, rows, mvp...
	String gameOverText = "";
	long resultsStart;

	//Voice chat (UDP): who is talking now
	VoiceChat voice;
	Vector<String> talking = new Vector<String>();

	//Chat
	Vector<String[]> chatAll = new Vector<String[]>(); //name, text, group
	Vector<String[]> chatGroup = new Vector<String[]>();
	HashMap<String, String> bubbleText = new HashMap<String, String>();
	HashMap<String, Long> bubbleTime = new HashMap<String, Long>();

	//EXTRAS: the TV screen, photos in the chat, announcements, the Hall of Fame, music
	boolean tv = false; //This window is the TV screen (type TV as the nickname)
	Vector<BufferedImage> photos = new Vector<BufferedImage>();
	BufferedImage photoShown; //The photo that pops up for a few seconds
	String photoFrom = "";
	long photoTime = 0;
	String announceText = "";
	long announceTime = 0;
	Vector<String[]> fame = null; //name, games, best, total (null = hidden)
	long fameTime = 0;
	boolean musicOn = true;

	//Animation
	Stage stage;
	Mover[] runners = new Mover[4]; //One runner per group on the board
	Mover[] lifts = new Mover[5];
	Mover hero; //Me on the question screen
	Vector<Mover> walkers = new Vector<Mover>(); //The team walking into the castle
	Vector<Effect> effects = new Vector<Effect>();
	int[] pathCol = {-1, -1}; //Block under the mouse (dotted path)
	javax.swing.Timer animation;
	long joinTime = 0;
	int fireworks = 0;

	//[C3] Components
	JButton startButton, joinButton, againButton, lobbyButton, endButton, talkButton;
	JButton buzzButton, chatButton, howButton, howClose, castleButton, fameButton, musicButton;
	QBlock[] choiceBlocks = new QBlock[4]; //A, B, C, D on the question screen
	QBlock[][] blocks = new QBlock[5][5];
	QBlock[] groupBlocks = new QBlock[4];
	ItemButton[] itemButtons = new ItemButton[3];
	JButton[] tiles = new JButton[13];
	Vector<JButton> swatches = new Vector<JButton>();
	ChatBox lobbyChat, popChat;
	JPanel howPanel;

	//[C2] main ----------------------------------------------------
	public static void main(String[] args) {
		QuizClient frame = new QuizClient();
		frame.setVisible(true);
		frame.connect();
	}

	//Shows the sign-in pop-up until the client is connected
	private void connect() {
		SignIn popUp = new SignIn(this);
		while (socket == null) {
			popUp.setVisible(true); //Waits here until CONNECT is pressed
			String handle = popUp.nameField.getText().trim();
			String host = popUp.serverField.getText().trim();
			if (host.length() == 0)
				host = "localhost";
			if (handle.length() == 0) {
				popUp.error("Please type your nickname.");
				continue;
			}
			try {
				socket = new Socket(host, PORT);
				input = new Scanner(socket.getInputStream(), "UTF-8");
				output = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
				myName = handle;
				serverName = host;
				me.country = popUp.country();
			} catch (IOException ioEx) {
				socket = null;
				popUp.error("No server at " + host + " (port " + PORT + ").");
			}
		}

		//EXTRA: the TV screen. Type TV as the nickname: this window only watches
		if (myName.equalsIgnoreCase("TV")) {
			tv = true;
			joinedGroup = true;
			output.println("#TV");
			setTitle("Seen Jeem - TV");
			showScreen(LOBBY);
			new Receiver(input, this).start();
			return;
		}

		//The first line we send is the nickname
		output.println(myName);
		setTitle("Seen Jeem - " + myName);
		me.name = myName;
		me.kind = Sprites.teamKind(myName); //Meryem, Nour, Alrayyan: our own characters
		showScreen(CHARACTER);
		Sounds.music(true);

		//A separate thread receives the server's messages
		Receiver receiver = new Receiver(input, this);
		receiver.start();
	}

	void send(String message) {
		if (output != null)
			output.println(message);
	}

	//[C3] Building the window --------------------------------------
	public QuizClient() {
		super("Seen Jeem");
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		stage = new Stage(this);
		stage.setLayout(null);
		stage.setPreferredSize(new Dimension(1280, 800));
		setContentPane(stage);

		//CHARACTER: row 1 = make your own + the team, row 2 = the Mario crew
		String[] kinds = {"L", "S", "M", "N", "A"};
		for (int i = 0; i < 13; i++) {
			if (i < 5) {
				tiles[i] = new Tile(this, kinds[i]);
				tiles[i].setBounds(i < 2 ? 56 + i * 100 : 277 + (i - 2) * 100, 111, 88, 132);
			} else {
				tiles[i] = new Tile(this, Sprites.CREW[i - 5]);
				tiles[i].setBounds(56 + (i - 5) * 100, 279, 88, 132);
			}
			tiles[i].addActionListener(this);
			stage.add(tiles[i]);
		}
		String[][] rows = {Sprites.SKINS, Sprites.HAIRS, Sprites.SHIRTS, Sprites.BACKS};
		for (int r = 0; r < 4; r++)
			for (int i = 0; i < rows[r].length; i++) {
				JButton sw = new Swatch(this, r, rows[r][i]);
				sw.setBounds(982 + i * 30, 332 + r * 32, 24, 24);
				sw.addActionListener(this);
				swatches.add(sw);
				stage.add(sw);
			}
		joinButton = new ClientArt.Button("JOIN GAME", ClientArt.BRICK, true);
		joinButton.setBounds(1004, 462, 184, 42);

		//LOBBY: one ? block per group, START GAME, the chat
		for (int g = 0; g < 4; g++) {
			groupBlocks[g] = new QBlock("?", 64);
			groupBlocks[g].setLocation(24 + g * 232 + 82 - 8, 160 - 20);
			groupBlocks[g].addActionListener(this);
			stage.add(groupBlocks[g]);
		}
		startButton = new ClientArt.Button("START GAME", ClientArt.GREEN, true);
		startButton.setBounds(986, 268, 260, 40);
		lobbyChat = new ChatBox(this, false);
		lobbyChat.setBounds(968, 344, 296, GY - 8 - 344);
		stage.add(lobbyChat);

		//BOARD: 25 blocks, the items, the chat pop-up, how to play
		for (int c = 0; c < 5; c++)
			for (int r = 0; r < 5; r++) {
				blocks[c][r] = new QBlock(String.valueOf((r + 1) * 200), 48);
				blocks[c][r].col = c;
				blocks[c][r].row = r;
				blocks[c][r].setLocation(Stage.colX(c) - 8, Stage.ROWTOP[r] - 20);
				blocks[c][r].addActionListener(this);
				blocks[c][r].addMouseListener(stage);
				stage.add(blocks[c][r]);
			}
		String[] itemNames = {"dbl", "skip", "hint"};
		for (int i = 0; i < 3; i++) {
			itemButtons[i] = new ItemButton(this, itemNames[i]);
			itemButtons[i].addActionListener(this);
			stage.add(itemButtons[i]);
		}
		itemButtons[0].setBounds(272, GY + 16, 84, 40);
		itemButtons[1].setBounds(362, GY + 16, 92, 40);
		itemButtons[2].setBounds(458, GY + 16, 96, 40);
		chatButton = new ClientArt.Button("CHAT (0)", ClientArt.BRICK, false);
		chatButton.setBounds(590, GY + 19, 132, 34);
		popChat = new ChatBox(this, true);
		popChat.setBounds(840, 250, 424, 440);
		popChat.setVisible(false);
		howButton = new JButton(); //The warp pipe: how to play
		howButton.setBounds(24, 500, 110, 202);
		castleButton = new JButton(); //The castle: results
		castleButton.setBounds(1150, GY - 210, 130, 210);
		for (JButton b : new JButton[] {howButton, castleButton}) {
			b.setContentAreaFilled(false);
			b.setBorderPainted(false);
			b.setFocusPainted(false);
			b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			b.addActionListener(this);
		}
		howPanel = new ClientArt.Panel("HOW TO PLAY");
		howPanel.setBounds(200, 120, 760, 300);
		howClose = new ClientArt.Button("X", ClientArt.PINK, false);
		howClose.setBounds(712, 12, 34, 30);
		howClose.addActionListener(this);
		howPanel.add(howClose);
		JLabel howText = new JLabel("<html>1. On your group's turn, one of you picks a block.<br>"
		        + "2. Low blocks: just jump. Higher blocks: ride the lift up and walk on the row below.<br>"
		        + "3. Everyone sees the question. Hit the BUZZ block first (or press SPACE).<br>"
		        + "4. Then hit A, B, C or D (or press the key). Wrong? The next buzzer can steal.<br>"
		        + "5. Items: mushroom = next question x2, star = skip your turn, ? = 2 wrong answers "
		          + "gone.<br>"
		        + "6. When all 25 blocks are used (or END GAME), the best group goes into the "
		          + "castle.</html>");
		howText.setFont(ClientArt.plex(17, false));
		howText.setVerticalAlignment(SwingConstants.TOP);
		howText.setBounds(22, 40, 716, 240);
		howPanel.add(howText);
		howPanel.setVisible(false);

		//QUESTION: the BUZZ block and the 4 answer blocks A, B, C, D
		buzzButton = new QBlock("?", 64);
		buzzButton.setLocation(Stage.BX - 8, Stage.AT - 20);
		buzzButton.addActionListener(this);
		for (int i = 0; i < 4; i++) {
			choiceBlocks[i] = new QBlock("ABCD".substring(i, i + 1), 64);
			choiceBlocks[i].setLocation(Stage.choiceX(i) - 8, Stage.AT - 20);
			choiceBlocks[i].addActionListener(this);
			stage.add(choiceBlocks[i]);
		}

		//END GAME (to show the results right away) and the voice chat button
		endButton = new ClientArt.Button("END GAME", ClientArt.PINK, false);
		endButton.setBounds(1136, 66, 128, 30);
		talkButton = new ClientArt.Button("HOLD TO TALK", ClientArt.BLUE, false);
		talkButton.setBounds(1094, GY + 19, 170, 34);
		talkButton.addMouseListener(new MouseAdapter() {
			public void mousePressed(MouseEvent e) {
				if (voice != null && voice.startTalking())
					talking.add(myName);
			}

			public void mouseReleased(MouseEvent e) {
				if (voice != null)
					voice.stopTalking();
				talking.remove(myName);
			}
		});

		//EXTRAS: the Hall of Fame (lobby) and the music on / off
		fameButton = new ClientArt.Button("HALL OF FAME", ClientArt.BRICK, false);
		fameButton.setBounds(590, GY + 19, 190, 34);
		musicButton = new ClientArt.Button("MUSIC ON", ClientArt.GREEN, false);
		musicButton.setBounds(792, GY + 19, 132, 34);

		//RESULTS
		againButton = new ClientArt.Button("PLAY AGAIN (NEW BOARD)", ClientArt.BRICK, true);
		againButton.setBounds(40, GY - 62, 318, 46);
		lobbyButton = new ClientArt.Button("BACK TO THE LOBBY", ClientArt.BRICK, true);
		lobbyButton.setBounds(380, GY - 62, 280, 46);

		JComponent[] rest = {joinButton, startButton, chatButton, howButton, castleButton, howPanel, popChat,
		        buzzButton, againButton, lobbyButton, endButton, talkButton, fameButton, musicButton};
		for (JComponent c : rest) {
			if (c == joinButton || c == startButton || c == chatButton || c == againButton || c == lobbyButton
			        || c == endButton || c == fameButton || c == musicButton)
				((JButton) c).addActionListener(this);
			stage.add(c);
		}
		stage.setComponentZOrder(howPanel, 0);
		stage.setComponentZOrder(popChat, 0);

		//SPACE = BUZZ, and A B C D = choose (when you are not typing in the chat)
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new KeyEventDispatcher() {
			public boolean dispatchKeyEvent(KeyEvent e) {
				if (e.getID() != KeyEvent.KEY_PRESSED || !screen.equals(QUESTION)
				        || e.getComponent() instanceof JTextField)
					return false;
				int key = e.getKeyCode();
				if (key == KeyEvent.VK_SPACE) {
					buzz();
					return true;
				}
				if (key >= KeyEvent.VK_A && key <= KeyEvent.VK_D) {
					choose(key - KeyEvent.VK_A);
					return true;
				}
				return false;
			}
		});

		for (int i = 0; i < 5; i++)
			lifts[i] = new Mover(Stage.liftX(i), GY - 14);

		//About 40 pictures a second for the animations
		animation = new javax.swing.Timer(25, this);
		animation.start();

		showScreen(SIGN_IN);
		pack();
		setResizable(false);
		setLocationRelativeTo(null);
	}

	//[C4] Changing screens -----------------------------------------
	void showScreen(String name) {
		screen = name;
		boolean character = name.equals(CHARACTER), lobby = name.equals(LOBBY), board = name.equals(BOARD),
		        question = name.equals(QUESTION), results = name.equals(RESULTS);
		for (JButton t : tiles)
			t.setVisible(character);
		for (JButton s : swatches)
			s.setVisible(character);
		joinButton.setVisible(character);
		for (QBlock b : groupBlocks)
			b.setVisible(lobby);
		startButton.setVisible(lobby);
		lobbyChat.setVisible(lobby);
		for (int c = 0; c < 5; c++)
			for (int r = 0; r < 5; r++)
				blocks[c][r].setVisible(board);
		for (ItemButton i : itemButtons)
			i.setVisible(board || question);
		chatButton.setVisible(board || question);
		howButton.setVisible(board);
		castleButton.setVisible(board);
		if (!board)
			howPanel.setVisible(false);
		if (!board && !question)
			popChat.setVisible(false);
		buzzButton.setVisible(question);
		for (QBlock b : choiceBlocks)
			b.setVisible(question);
		endButton.setVisible(board || question);
		endButton.setLocation(question ? 40 : 1136, question ? 424 : 66); //Under the question box on the question screen
		talkButton.setVisible(!name.equals(SIGN_IN) && !character);
		againButton.setVisible(results);
		lobbyButton.setVisible(results);
		fameButton.setVisible(lobby);
		musicButton.setVisible(lobby);
		if (tv) {
			//The TV only watches: no buttons that play
			for (JButton b : new JButton[] {startButton, endButton, talkButton, againButton, lobbyButton,
			             chatButton, fameButton, musicButton})
				b.setVisible(false);
			lobbyChat.setVisible(false);
		}
		effects.clear();
		if (board)
			placeRunners();
		updateButtons();
		stage.repaint();
	}

	//Turns buttons on and off for what the player may do now
	void updateButtons() {
		boolean myTurn = gameRunning && me.group == turnGroup && myName.equals(pickerName);
		for (int c = 0; c < 5; c++)
			for (int r = 0; r < 5; r++) {
				blocks[c][r].used = used[c][r];
				blocks[c][r].live = !used[c][r] && myTurn && !busy;
				blocks[c][r].setCursor(Cursor.getPredefinedCursor(
				        blocks[c][r].live ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		for (int g = 0; g < 4; g++) {
			groupBlocks[g].live = !joinedGroup && !gameRunning;
			groupBlocks[g].used = !groupBlocks[g].live;
		}
		String left = me.group >= 0 ? items[me.group] : "000";
		boolean mayUse = gameRunning && me.group == turnGroup && !busy && screen.equals(BOARD);
		for (int i = 0; i < 3; i++) {
			itemButtons[i].left = left.charAt(i) == '1';
			itemButtons[i].setEnabled(itemButtons[i].left && mayUse);
			itemButtons[i].armed = armedItem.equals(itemButtons[i].item);
		}
		startButton.setEnabled(!gameRunning);
		boolean canAnswer = iAnswer && answering.equals(myName);
		for (int i = 0; i < 4; i++) {
			choiceBlocks[i].live = canAnswer && !crossed[i];
			choiceBlocks[i].used = crossed[i];
			choiceBlocks[i].green = i == rightChoice;
		}
		((QBlock) buzzButton).live = buzzersOpen && !iBuzzed && !iTried && !tv;
		((QBlock) buzzButton).used = iBuzzed || iTried;
		chatButton.setText("CHAT (" + (chatAll.size() + chatGroup.size()) + ")");
		stage.repaint();
	}

	//[C5] Button clicks and keys -----------------------------------
	public void actionPerformed(ActionEvent event) {
		Object source = event.getSource();
		if (source == animation) {
			tick();
			return;
		}
		Sounds.play(Sounds.CLICK); //EXTRA: every button clicks
		if (source == fameButton) {
			if (fame == null)
				send("FAME");
			else
				fame = null;
		}
		if (source == musicButton) {
			musicOn = !musicOn;
			Sounds.music(musicOn);
			musicButton.setText(musicOn ? "MUSIC ON" : "MUSIC OFF");
		}
		for (JButton t : tiles)
			if (source == t)
				me.kind = ((Tile) t).kind;
		for (JButton s : swatches)
			if (source == s)
				((Swatch) s).pick(me);
		if (source == joinButton) {
			send("LOOK:" + me.look());
			effects.add(new Effect(Effect.HOP, 0, 0, ""));
			//The hero jumps in the preview, then the lobby
			javax.swing.Timer t = new javax.swing.Timer(450, new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					showScreen(gameRunning ? BOARD : LOBBY);
				}
			});
			t.setRepeats(false);
			t.start();
		}
		for (int g = 0; g < 4; g++)
			if (source == groupBlocks[g] && groupBlocks[g].live) {
				joinedGroup = true;
				me.group = g;
				joinTime = System.currentTimeMillis();
				groupBlocks[g].bump();
				send("GROUP:" + g);
				lobbyChat.tab = 1;
				updateButtons();
			}
		if (source == startButton)
			send("START_GAME");
		for (int c = 0; c < 5; c++)
			for (int r = 0; r < 5; r++)
				if (source == blocks[c][r] && blocks[c][r].live) {
					busy = true; //No double clicks
					send("PICK:" + c + "," + r);
					updateButtons();
				}
		for (ItemButton i : itemButtons)
			if (source == i && i.isEnabled()) {
				armedItem = i.item.equals("skip") ? "" : i.item;
				send("ITEM:" + i.item);
				updateButtons();
			}
		if (source == chatButton) {
			popChat.setVisible(!popChat.isVisible());
			if (popChat.isVisible())
				popChat.field.requestFocusInWindow();
		}
		if (source == howButton)
			howPanel.setVisible(true);
		if (source == howClose)
			howPanel.setVisible(false);
		if (source == castleButton && stats != null)
			showScreen(RESULTS);
		if (source == buzzButton)
			buzz();
		for (int i = 0; i < 4; i++)
			if (source == choiceBlocks[i])
				choose(i);
		if (source == endButton) {
			int ok = JOptionPane.showConfirmDialog(this,
			        "End the game now for everybody\n"
			                + "and go to the results?",
			        "End game", JOptionPane.YES_NO_OPTION);
			if (ok == JOptionPane.YES_OPTION)
				send("END_GAME");
		}
		if (source == againButton)
			send("START_GAME");
		if (source == lobbyButton)
			showScreen(LOBBY);
		stage.repaint();
	}

	//BUZZ: my hero jumps and hits the BUZZ block
	void buzz() {
		if (!buzzersOpen || iBuzzed || iTried)
			return;
		iBuzzed = true;
		send("BUZZ");
		final QBlock block = (QBlock) buzzButton;
		hero.jumpHit(Stage.AT + 64, GY - 48, new Runnable() {
			public void run() {
				block.bump();
				Sounds.play(Sounds.BUMP);
			}
		});
		updateButtons();
	}

	//ANSWER: I choose A, B, C or D. The server sends CHOSE to everybody,
	//and then everybody sees my hero walk to that block and hit it.
	void choose(int i) {
		if (!iAnswer || !answering.equals(myName) || crossed[i])
			return;
		iAnswer = false;
		send("ANSWER:" + i);
		updateButtons();
	}

	//CHOSE: the answering hero walks to the block and jumps to hit it
	void heroChooses(String name, final int i) {
		Player p = find(name);
		if (p != null)
			hero.who = p;
		hero.clear();
		hero.walkTo(Stage.choiceX(i) + 8, GY - 48, 1.2);
		hero.jumpHit(Stage.AT + 64, GY - 48, new Runnable() {
			public void run() {
				choiceBlocks[i].bump();
				Sounds.play(Sounds.BUMP);
			}
		});
		status =
		        (name.equals(myName) ? "YOU HIT " : name.toUpperCase() + " HITS ") + "ABCD".charAt(i) + "...";
	}

	//Voice chat: connect to the server's UDP voice relay (port 1204)
	void startVoice() {
		if (voice != null)
			return;
		voice = new VoiceChat(new VoiceChat.Listener() {
			public void talking(String name, boolean on) {
				talking.remove(name);
				if (on)
					talking.add(name);
			}

			public void problem(String text) {
				chatAll.add(new String[] {"Server", text, "-1"});
				updateButtons();
			}
		});
		voice.start(serverName, myName);
	}

	void sendChat(String text, boolean groupOnly) {
		text = text.trim();
		if (text.length() == 0)
			return;
		//EXTRA: "@Nour hello" is a private message, only Nour gets it
		if (text.startsWith("@") && text.indexOf(' ') > 1) {
			int space = text.indexOf(' ');
			send("PRIVATE:" + text.substring(1, space) + ":" + text.substring(space + 1));
			return;
		}
		send((groupOnly && me.group >= 0 ? "TEAMCHAT:" : "CHAT:") + text);
	}

	//EXTRA: send a photo. It is made small (JPEG, 320 x 240 at most), turned into
	//Base64 text, and sent as ONE line over our TCP socket: PHOTO:<base64>
	void sendPhoto() {
		JFileChooser chooser = new JFileChooser();
		chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
		        "Pictures", "jpg", "jpeg", "png", "gif", "bmp"));
		if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
			return;
		try {
			BufferedImage picture = ImageIO.read(chooser.getSelectedFile());
			if (picture == null)
				throw new IOException("not a picture");
			double scale = Math.min(1, Math.min(320.0 / picture.getWidth(), 240.0 / picture.getHeight()));
			int w = Math.max(1, (int) (picture.getWidth() * scale)), h = Math.max(1, (int) (picture.getHeight() * scale));
			BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
			Graphics2D g2 = small.createGraphics();
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(picture, 0, 0, w, h, null);
			g2.dispose();
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			ImageIO.write(small, "jpg", bytes);
			send("PHOTO:" + Base64.getEncoder().encodeToString(bytes.toByteArray()));
		} catch (IOException ioEx) {
			chatAll.add(new String[] {"Server", "No photo sent: " + ioEx.getMessage(), "-1"});
			updateButtons();
		}
	}

	//[C6] Messages from the server ---------------------------------
	public void handleMessage(String message) {
		if (message.equals("WELCOME_TV")) {
			chatAll.add(new String[] {"Server", "This window is the TV screen.", "-1"});
		} else if (message.startsWith("PRIVATE:")) {
			//PRIVATE:Omar>Nour: see you at the castle  (only Omar and Nour get it)
			String text = message.substring(8);
			int colon = text.indexOf(": ");
			chatAll.add(new String[] {text.substring(0, colon), text.substring(colon + 2), "-2"});
			Sounds.play(Sounds.CHAT);
			updateButtons();
		} else if (message.startsWith("PHOTO:")) {
			//PHOTO:Nour:<base64>  ->  bytes  ->  a picture
			String text = message.substring(6);
			int colon = text.indexOf(':');
			try {
				byte[] bytes = Base64.getDecoder().decode(text.substring(colon + 1));
				BufferedImage picture = ImageIO.read(new ByteArrayInputStream(bytes));
				if (picture != null) {
					String name = text.substring(0, colon);
					Player p = find(name);
					photos.add(picture);
					chatAll.add(new String[] {name, "sent a photo", p == null ? "-1" : String.valueOf(p.group),
					        String.valueOf(photos.size() - 1)});
					photoShown = picture;
					photoFrom = name;
					photoTime = System.currentTimeMillis();
					Sounds.play(Sounds.COIN);
					updateButtons();
				}
			} catch (Exception ex) {
				//A broken photo: ignore it
			}
		} else if (message.startsWith("ANNOUNCE:")) {
			announceText = message.substring(9);
			announceTime = System.currentTimeMillis();
			Sounds.play(Sounds.TURN);
		} else if (message.startsWith("FAME:")) {
			fame = new Vector<String[]>();
			for (String row : message.substring(5).split(";"))
				if (row.split("~").length == 4)
					fame.add(row.split("~"));
			fameTime = System.currentTimeMillis();
		} else if (message.startsWith("WELCOME:")) {
			myName = message.substring(8);
			me.name = myName;
			setTitle("Seen Jeem - " + myName);
			startVoice();
		} else if (message.startsWith("PLAYERS:"))
			readPlayers(message.substring(8));
		else if (message.startsWith("CHAT:") || message.startsWith("TEAMCHAT:")) {
			boolean team = message.startsWith("TEAMCHAT:");
			String text = message.substring(team ? 9 : 5);
			int colon = text.indexOf(": ");
			String name = colon > 0 ? text.substring(0, colon) : "Server";
			String said = colon > 0 ? text.substring(colon + 2) : text;
			Player p = find(name);
			String[] line = {name, said, p == null ? "-1" : String.valueOf(p.group)};
			(team ? chatGroup : chatAll).add(line);
			if (p != null && !name.equals(myName))
				Sounds.play(Sounds.CHAT);
			if (p != null) {
				bubbleText.put(name, said);
				bubbleTime.put(name, System.currentTimeMillis());
			}
			updateButtons();
		} else if (message.startsWith("BOARD:")) {
			categories = message.substring(6).split("\\|");
			used = new boolean[5][5];
			gameRunning = true;
			stats = null;
			busy = false;
			armedItem = "";
			joinedGroup = true;
			showScreen(BOARD);
		} else if (message.startsWith("SCORES:")) {
			scores.clear();
			for (String pair : message.substring(7).split(",")) {
				int eq = pair.indexOf('=');
				if (eq > 0)
					scores.put(pair.substring(0, eq), Integer.parseInt(pair.substring(eq + 1)));
			}
		} else if (message.startsWith("GROUPS:")) {
			String[] s = message.substring(7).split(",");
			for (int g = 0; g < 4; g++)
				groupScore[g] = Integer.parseInt(s[g]);
		} else if (message.startsWith("ITEMS:"))
			items = message.substring(6).split(",");
		else if (message.startsWith("TURN:")) {
			String[] s = message.substring(5).split(",");
			turnGroup = Integer.parseInt(s[0]);
			pickerName = s[1];
			busy = false;
			armedItem = "";
			if (screen.equals(QUESTION) || screen.equals(BOARD))
				showScreen(BOARD);
		} else if (message.startsWith("PICKING:")) {
			String[] s = message.substring(8).split(",");
			if (!screen.equals(BOARD))
				showScreen(BOARD);
			walkToBlock(s[0], Integer.parseInt(s[1]), Integer.parseInt(s[2]));
		} else if (message.startsWith("QUESTION:")) {
			String[] s = message.substring(9).split("\\|");
			qText = s[2];
			qValue = Integer.parseInt(s[1]);
			qPicker = s.length > 3 ? s[3] : "";
			qDouble = s.length > 4 && s[4].equals("1");
			choices = s.length > 5 ? s[5].split("~") : new String[] {"", "", "", ""};
			crossed = new boolean[4];
			rightChoice = -1;
			for (int c = 0; c < 5; c++)
				if (categories[c].equals(s[0]))
					qCat = c;
			qRow = Math.min(4, qValue / (qDouble ? 400 : 200) - 1);
			typed = 0;
			typeStart = System.currentTimeMillis();
			buzzersOpen = false;
			iBuzzed = false;
			iTried = false;
			iAnswer = false;
			answering = "";
			buzzList.clear();
			timerEnds = 0;
			hint = "";
			answerShown = "";
			answerGreen = false;
			status = "READ THE QUESTION...";
			rule = "BUZZERS LOCKED...";
			ruleColor = new Color(0x6a6a6a);
			hero = new Mover(Stage.BX + 8, GY - 48);
			hero.who = me;
			((QBlock) buzzButton).text = "?";
			showScreen(QUESTION);
		} else if (message.equals("OPEN")) {
			buzzersOpen = true;
			typed = qText.length();
			rule = "BUZZERS OPEN · HIT THE BUZZ BLOCK!";
			ruleColor = ClientArt.BRICK;
			status = "HIT BUZZ FIRST TO ANSWER";
			updateButtons();
		} else if (message.startsWith("TIME:")) {
			timerTotal = Integer.parseInt(message.substring(5));
			timerEnds = System.currentTimeMillis() + timerTotal * 1000L;
		} else if (message.startsWith("HINT:")) {
			//Our ? block: 2 wrong choices are taken away (only our group gets this)
			for (String i : message.substring(5).split(","))
				crossed[Integer.parseInt(i)] = true;
			hint = "HINT: 2 WRONG ANSWERS GONE";
		} else if (message.startsWith("PING:"))
			send("PONG:" + message.substring(5)); //The server measures our ping
		else if (message.equals("KICKED")) {
			chatAll.add(new String[] {"Server", "The server removed you from the game.", "-1"});
			status = "THE SERVER REMOVED YOU FROM THE GAME.";
		} else if (message.startsWith("BUZZES:")) {
			buzzList.clear();
			for (String b : message.substring(7).split(",")) {
				int eq = b.indexOf('=');
				if (eq > 0) {
					boolean wrong = b.endsWith("!");
					String time = b.substring(eq + 1).replace("!", "");
					buzzList.add(new String[] {b.substring(0, eq), time + "s", wrong ? "!" : ""});
					if (b.substring(0, eq).equals(myName))
						((QBlock) buzzButton).text = String.valueOf(buzzList.size());
				}
			}
			if (iBuzzed && !answering.equals(myName) && answering.length() > 0)
				status = "YOU ARE #" + ((QBlock) buzzButton).text + ". YOU GET A CHANCE IF THE OTHERS MISS";
		} else if (message.startsWith("BUZZED:")) {
			answering = message.substring(7);
			Player p = find(answering);
			String team = p != null && p.group >= 0 ? GROUPS[p.group] : "";
			boolean steal = buzzListHasWrong();
			if (answering.equals(myName)) {
				iAnswer = true;
				status = steal ? "YOUR CHANCE TO STEAL! HIT A, B, C OR D"
				               : "YOU BUZZED FIRST! HIT A, B, C OR D";
				Sounds.play(Sounds.TURN);
			} else
				status = steal ? answering.toUpperCase() + " CAN STEAL..."
				               : answering.toUpperCase() + " BUZZED FIRST...";
			rule = answering.toUpperCase() + " ANSWERS FOR " + team;
			//The one who answers now goes back to the BUZZ block (full size again)
			hero.who = p != null ? p : me;
			hero.grow();
			hero.clear();
			hero.walkTo(Stage.BX + 8, GY - 48, 1.2);
			ruleColor = ClientArt.GREEN;
			updateButtons();
		} else if (message.startsWith("CHOSE:")) {
			String[] s = message.substring(6).split(",");
			heroChooses(s[0], Integer.parseInt(s[1]));
		} else if (message.startsWith("RIGHT:")) {
			String[] s = message.substring(6).split(",");
			answerShown = s[2];
			rightChoice = Integer.parseInt(s[3]);
			rightAnswer(s[0], Integer.parseInt(s[1]));
		} else if (message.startsWith("WRONG:")) {
			String[] s = message.substring(6).split(",");
			String name = s[0];
			int choice = Integer.parseInt(s[2]);
			if (choice >= 0)
				crossed[choice] = true;
			if (name.equals(myName)) {
				iTried = true;
				iAnswer = false;
			}
			hero.shrink();
			Sounds.play(Sounds.WRONG);
			status = name.equals(myName) ? "WRONG · THE NEXT BUZZER CAN STEAL"
			                             : name.toUpperCase() + " MISSED! BUZZ NOW TO STEAL";
			rule = "NEXT BUZZER CAN STEAL";
			ruleColor = ClientArt.PINK;
			answering = "";
			updateButtons();
		} else if (message.startsWith("RESULT:")) {
			String text = message.substring(7);
			int open = text.lastIndexOf("(");
			if (text.contains(" is correct!") && open > 0)
				answerShown = text.substring(open + 1, text.length() - 1);
		} else if (message.startsWith("REVEAL:")) {
			String[] s = message.substring(7).split(",");
			answerShown = s[0];
			rightChoice = Integer.parseInt(s[1]);
			status = "NOBODY GOT IT! THE ANSWER IS "
			        + "ABCD".charAt(rightChoice);
			rule = "THE ANSWER IS ON THE STRIP";
			ruleColor = new Color(0x6a6a6a);
			answerGreen = true;
			buzzersOpen = false;
			iAnswer = false;
			updateButtons();
		} else if (message.startsWith("USED:")) {
			String[] s = message.substring(5).split(",");
			used[Integer.parseInt(s[0])][Integer.parseInt(s[1])] = true;
			buzzersOpen = false;
			iAnswer = false;
			timerEnds = 0;
			updateButtons();
		} else if (message.startsWith("STATS:"))
			stats = message.substring(6).split(",");
		else if (message.startsWith("GAMEOVER:")) {
			gameOverText = message.substring(9);
			gameRunning = false;
			turnGroup = -1;
			startResults();
		}
		updateButtons();
	}

	boolean buzzListHasWrong() {
		for (String[] b : buzzList)
			if (b[2].equals("!"))
				return true;
		return false;
	}

	//PLAYERS:name~group~look;...
	void readPlayers(String list) {
		Vector<Player> fresh = new Vector<Player>();
		for (String entry : list.split(";")) {
			String[] part = entry.split("~");
			if (part.length < 3)
				continue;
			Player p = new Player(part[0]);
			p.group = Integer.parseInt(part[1]);
			p.setLook(part[2]);
			if (p.name.equals(myName)) {
				me.group = p.group;
				if (me.group >= 0)
					joinedGroup = true;
				p = me;
			}
			fresh.add(p);
		}
		players = fresh;
		updateButtons();
	}

	Player find(String name) {
		for (Player p : players)
			if (p.name.equals(name))
				return p;
		return null;
	}

	Vector<Player> membersOf(int group) {
		Vector<Player> list = new Vector<Player>();
		for (Player p : players)
			if (p.group == group)
				list.add(p);
		return list;
	}

	int scoreOf(String name) {
		Integer s = scores.get(name);
		return s == null ? 0 : s;
	}

	public void connectionLost() {
		status = "THE SERVER STOPPED. CLOSE THE GAME AND TRY AGAIN.";
		chatAll.add(new String[] {"Server", "Connection lost: the server stopped.", "-1"});
		gameRunning = false;
		buzzersOpen = false;
		iAnswer = false;
		updateButtons();
	}

	//[C7] Animations ------------------------------------------------
	//Called 40 times a second by the animation timer
	void tick() {
		long now = System.currentTimeMillis();
		for (Mover m : runners)
			if (m != null)
				m.update(now);
		for (Mover m : lifts)
			m.update(now);
		if (hero != null)
			hero.update(now);
		for (Mover m : walkers)
			m.update(now);

		//The question types out letter by letter
		if (screen.equals(QUESTION) && typed < qText.length())
			typed = (int) Math.min(qText.length(), (now - typeStart) / 22);

		//HUD scores count up as the flying coins arrive
		for (int g = 0; g < 4; g++)
			if (!coinsFlyingTo(g))
				shownScore[g] = groupScore[g];

		//Remove finished effects
		for (int i = effects.size() - 1; i >= 0; i--) {
			Effect e = effects.get(i);
			if (e.kind == Effect.FLY && !e.arrived && now >= e.start + e.delay + 650) {
				e.arrived = true;
				shownScore[e.group] += 100;
			}
			if (now > e.start + e.delay + e.life())
				effects.remove(i);
		}
		stage.repaint();
	}

	boolean coinsFlyingTo(int g) {
		for (Effect e : effects)
			if (e.kind == Effect.FLY && e.group == g)
				return true;
		return false;
	}

	//One runner per group walks toward the flag as the group scores
	void placeRunners() {
		Integer[] order = {0, 1, 2, 3};
		Arrays.sort(order, new Comparator<Integer>() {
			public int compare(Integer a, Integer b) {
				return groupScore[a] - groupScore[b];
			}
		});
		double lastX = -99;
		for (int g : order) {
			if (membersOf(g).isEmpty()) {
				runners[g] = null;
				continue;
			}
			double x = 170 + Math.max(0, Math.min(1, groupScore[g] / (double) GOAL)) * (1060 - 170);
			if (x - lastX < 80)
				x = lastX + 80; //keep the runners (and their score tags) apart
			lastX = x;
			runners[g] = new Mover(x, GY - 48);
			runners[g].who = runnerOf(g);
		}
	}

	//Who runs for the group: the picker, me, or the first member
	Player runnerOf(int g) {
		if (g == turnGroup && find(pickerName) != null)
			return find(pickerName);
		if (g == me.group)
			return me;
		Vector<Player> m = membersOf(g);
		return m.isEmpty() ? null : m.get(0);
	}

	//PICKING: the picker walks, maybe rides a lift, and jumps to hit the block
	void walkToBlock(String name, final int col, final int row) {
		Player p = find(name);
		if (p == null || p.group < 0)
			return;
		busy = true;
		pathCol[0] = -1;
		if (runners[p.group] == null)
			placeRunners();
		final Mover m = runners[p.group];
		m.who = p;
		final double xt = Stage.colX(col);
		final int surface = Stage.surface(row);
		final String hitText = (name.equals(myName) ? "YOU" : name.toUpperCase()) + " HIT " + categories[col]
		        + " " + (row + 1) * 200;
		final Runnable hit = new Runnable() {
			public void run() {
				blocks[col][row].bump();
				blocks[col][row].used = true;
				Sounds.play(Sounds.BUMP);
				effects.add(new Effect(
				        Effect.COIN, (int) xt + 14, Stage.ROWTOP[row] - 34, "+" + (row + 1) * 200));
				status = hitText;
			}
		};
		if (row == 0) {
			m.walkTo(xt, GY - 48, 1.5);
			m.jumpHit(Stage.ROWTOP[0] + 48, GY - 48, hit);
		} else {
			//The lift waits on the ground. The hero walks to it and hops on,
			//they go up TOGETHER, the hero steps off, and the lift goes back down.
			final Mover lift = lifts[col];
			final double lx = Stage.liftX(col);
			m.walkTo(lx, GY - 48, 1.5);
			m.moveTo(lx, GY - 62, 120, false); //hop onto the lift
			m.then(new Runnable() {
				public void run() {
					int ride = (GY - 14 - surface) * 3; //the same time for both
					lift.moveTo(lx, surface, ride, false); //lift top = the row's top
					lift.pause(500);
					lift.moveTo(lx, GY - 14, ride, false); //back down, empty
					m.moveTo(lx, surface - 48, ride, false);
					m.walkTo(xt, surface - 48, 1.5);
					m.jumpHit(Stage.ROWTOP[row] + 48, surface - 48, hit);
				}
			});
		}
		updateButtons();
	}

	//RIGHT: coins pop out of the ? block and fly to the group's score
	void rightAnswer(String name, int points) {
		Player p = find(name);
		status = "CORRECT! +" + points + " FOR "
		        + (p != null && p.group >= 0 ? GROUPS[p.group] : name.toUpperCase());
		rule = (p != null && p.group >= 0 ? GROUPS[p.group] : name.toUpperCase()) + " GETS " + points;
		ruleColor = ClientArt.GREEN;
		answerGreen = true;
		int bx = Stage.choiceX(rightChoice);
		effects.add(new Effect(Effect.COIN, bx + 22, Stage.AT - 40, "+" + points));
		Sounds.play(Sounds.COIN);
		if (p != null && p.group >= 0)
			for (int c = 0; c < Math.min(10, points / 100); c++) {
				Effect fly = new Effect(Effect.FLY, bx + 18, Stage.AT - 20, "");
				fly.group = p.group;
				fly.delay = c * 80;
				Point target = stage.hudPoint(p.group);
				fly.tx = target.x;
				fly.ty = target.y;
				effects.add(fly);
			}
		//The HUD counts up to the new score coin by coin
		if (p != null && p.group >= 0)
			shownScore[p.group] = groupScore[p.group];
		buzzersOpen = false;
		iAnswer = false;
	}

	//RESULTS: the winners walk into the castle, the flag rises, fireworks
	void startResults() {
		resultsStart = System.currentTimeMillis();
		walkers.clear();
		int win = stats != null ? Integer.parseInt(stats[0]) : 0;
		fireworks = Math.min(12, Math.max(3, stats != null ? groupRightOf(win) : 6));
		Vector<Player> team = membersOf(win);
		for (int j = 0; j < Math.min(4, team.size()); j++) {
			Mover w = new Mover(740 + j * 30, GY - 48);
			w.who = team.get(j);
			w.pause(j * 220);
			w.walkTo(1068, GY - 48, 1600.0 / (1068 - 740 - j * 30));
			w.vanish = true;
			walkers.add(w);
		}
		showScreen(RESULTS);
	}

	int groupRightOf(int g) {
		//Correct answers of the winning group: one firework each
		return stats.length > 8 ? Integer.parseInt(stats[8]) : Integer.parseInt(stats[1]);
	}
}
