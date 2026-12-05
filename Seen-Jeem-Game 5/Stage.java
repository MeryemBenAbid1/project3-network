/* =====================================================================
 *  Stage.java  -  the world of every screen (a JPanel). It draws the HUD, the bottom bar,
 *  the professor and the effects, and calls one ...Screen class per screen.
 * ===================================================================== */

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;

//[C8] Stage: draws the world of every screen ------------------------
class Stage extends JPanel implements MouseListener {
	//The board level: 5 rows of blocks, each row is a floor you can stand on
	static final int[] ROWTOP = {558, 454, 350, 246, 142};
	static final int AT = QuizClient.GY - 192, BX = 1080; //Question screen: block top, BUZZ x
	static final int GY = QuizClient.GY;

	static int colX(int c) {
		return 220 + c * 190;
	}

	//x of the answer blocks A, B, C, D on the question screen
	static int choiceX(int i) {
		return 360 + i * 160;
	}

	static int liftX(int c) {
		return colX(c) - 78;
	}

	//Where you stand to hit a block of row r: the ground, or the row below
	static int surface(int r) {
		return r == 0 ? GY : ROWTOP[r - 1];
	}

	QuizClient game;

	Stage(QuizClient game) {
		this.game = game;
	}

	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		long now = System.currentTimeMillis();
		String s = game.screen;
		if (s.equals(QuizClient.SIGN_IN))
			paintSignIn(g2, now);
		else if (s.equals(QuizClient.CHARACTER))
			CharacterScreen.paintCharacter(this, g2, now);
		else if (s.equals(QuizClient.LOBBY))
			LobbyScreen.paintLobby(this, g2, now);
		else if (s.equals(QuizClient.BOARD))
			BoardScreen.paintBoard(this, g2, now);
		else if (s.equals(QuizClient.QUESTION))
			QuestionScreen.paintQuestion(this, g2, now);
		else
			ResultsScreen.paintResults(this, g2, now);
	}

	//Drawn after the buttons, so chat bubbles and coins are never hidden behind a block
	protected void paintChildren(Graphics g) {
		super.paintChildren(g);
		Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		long now = System.currentTimeMillis();
		if (game.screen.equals(QuizClient.BOARD))
			BoardScreen.paintRunnerTags(this, g2);
		if (game.screen.equals(QuizClient.BOARD) && !game.popChat.isVisible())
			BoardScreen.paintChatBubble(this, g2, now);
		if (game.screen.equals(QuizClient.LOBBY) && !game.joinedGroup)
			ClientArt.bubbleAt(g2, "HIT A ? BLOCK TO JOIN A GROUP!", 300, 252);
		paintTalking(g2);
		paintEffects(g2, now);
		paintExtras(g2, now);
	}

	//EXTRAS on top of everything: the photo, the Hall of Fame, the announcement, the TV tag
	void paintExtras(Graphics2D g2, long now) {
		//A photo from the chat pops up for 5 seconds, like a Polaroid
		if (game.photoShown != null && now - game.photoTime < 5000) {
			Image p = game.photoShown;
			int w = p.getWidth(null) + 24, h = p.getHeight(null) + 64;
			int x = 640 - w / 2, y = 120;
			ClientArt.box(g2, x, y, w, h, "PHOTO FROM " + game.photoFrom.toUpperCase());
			g2.drawImage(p, x + 12, y + 26, null);
		}

		//The Hall of Fame: every player of every game, from MySQL (GROUP BY)
		if (game.fame != null && now - game.fameTime < 15000) {
			int x = 300, y = 150, w = 640, h = 110 + Math.max(1, game.fame.size()) * 34;
			ClientArt.box(g2, x, y, w, h, "HALL OF FAME  (ALL GAMES)");
			g2.setFont(ClientArt.plex(15, true));
			g2.setColor(ClientArt.BRICK);
			String[] head = {"#", "PLAYER", "GAMES", "BEST", "TOTAL"};
			int[] cx = {x + 30, x + 80, x + 330, x + 440, x + 540};
			for (int i = 0; i < 5; i++)
				g2.drawString(head[i], cx[i], y + 56);
			g2.setColor(Color.BLACK);
			g2.fillRect(x + 24, y + 66, w - 48, 3);
			if (game.fame.isEmpty())
				g2.drawString("No games saved yet. Play one!", x + 30, y + 100);
			for (int r = 0; r < game.fame.size(); r++) {
				String[] row = game.fame.get(r);
				int ry = y + 100 + r * 34;
				g2.setFont(ClientArt.plex(17, r == 0));
				g2.setColor(r == 0 ? ClientArt.BRICK : Color.BLACK);
				g2.drawString(String.valueOf(r + 1), cx[0], ry);
				for (int i = 0; i < 4; i++)
					g2.drawString(row[i], cx[i + 1], ry);
			}
		}

		//A message from the server window: big, in the middle, for 6 seconds
		if (game.announceText.length() > 0 && now - game.announceTime < 6000) {
			g2.setColor(new Color(0, 0, 0, 110));
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setFont(ClientArt.plex(26, true));
			Vector<String> lines = ClientArt.wrap(g2, game.announceText, 760);
			int w = 820, h = 90 + lines.size() * 36, x = 640 - w / 2, y = 250;
			ClientArt.box(g2, x, y, w, h, "MESSAGE FROM THE SERVER");
			g2.setFont(ClientArt.plex(26, true));
			g2.setColor(Color.BLACK);
			int ly = y + 62;
			for (String line : lines) {
				ClientArt.centered(g2, line, 640, ly);
				ly += 36;
			}
			prof(g2, x - 60, true, null, false);
		}

		//The TV screen shows that it only watches
		if (game.tv && !game.screen.equals(QuizClient.SIGN_IN))
			ClientArt.tag(g2, "TV SCREEN · WATCH ONLY", 1040, 764, ClientArt.BLUE, 12);
	}

	//Voice chat: who is talking now (top left, under the HUD)
	void paintTalking(Graphics2D g2) {
		if (game.screen.equals(QuizClient.SIGN_IN) || game.talking.isEmpty())
			return;
		String text = "";
		for (String n : game.talking)
			text += (text.length() > 0 ? ", " : "") + (n.equals(game.myName) ? "YOU" : n.toUpperCase());
		ClientArt.tag(g2,
		        "VOICE: " + text + (game.talking.size() == 1 && !text.equals("YOU") ? " IS" : " ARE")
		                + " TALKING",
		        24, 66, ClientArt.BLUE, 14);
	}

	//The professor stands on the ground; his speech bubble sits above his head
	void prof(Graphics2D g2, int x, boolean wave, String text, boolean right) {
		ClientArt.sprite(g2, wave ? Sprites.PROF_WAVE : Sprites.PROF,
		        wave ? Sprites.PROF_WAVE_COLORS : Sprites.PROF_COLORS, x, GY - 114, 114.0 / 47);
		if (text != null)
			ClientArt.profBubble(g2, text, right ? x + 86 : x - 4, GY - 132, right);
	}

	//---- 1 SIGN IN: the title plate; the pop-up sits under it ----
	void paintSignIn(Graphics2D g2, long now) {
		ClientArt.background(g2, "signin");
		ClientArt.clouds(g2, new double[][] {{60, 40, .9}, {1010, 90, .8}, {600, 30, .6}});
		ClientArt.titlePlate(g2, 300, 40, 680, 156);
		ClientArt.tagCentered(
		        g2, "TYPE YOUR NAME AND THE SERVER'S IP, THEN CONNECT", 640, GY - 118, ClientArt.GREEN);
		prof(g2, 130, true, "“AHLA W SAHLA! SIGN IN TO PLAY”", false);
	}

	//---- HUD: the 4 groups, the world, the time ----
	void hud(Graphics2D g2, int timeLeft) {
		g2.setFont(ClientArt.title(13));
		int[] column = {0, 1, 4, 5};
		for (int gr = 0; gr < 4; gr++) {
			Point p = hudPoint(gr);
			String name = QuizClient.GROUPS[gr];
			String score = String.format("%06d", Math.max(0, game.shownScore[gr]));
			Color c = gr == game.me.group ? new Color(0xfcd8a8) : Color.WHITE;
			int align = column[gr] == 0 ? -1 : column[gr] == 5 ? 1 : 0;
			int nx = p.x, sxp = p.x;
			FontMetrics fm = g2.getFontMetrics();
			if (align == 0) {
				nx = p.x - fm.stringWidth(name) / 2;
				sxp = p.x - fm.stringWidth(score) / 2;
			} else if (align == 1) {
				nx = p.x - fm.stringWidth(name);
				sxp = p.x - fm.stringWidth(score);
			}
			if (gr == game.turnGroup) {
				ClientArt.arrow(g2, nx - 16, 16, 11, c);
			}
			ClientArt.shadow(g2, name, nx, 28, c, 2);
			ClientArt.shadow(g2, score, sxp, 50, c, 2);
		}
		int left = 0;
		for (boolean[] col : game.used)
			for (boolean u : col)
				if (!u)
					left++;
		ClientArt.shadowCentered(g2, "WORLD 1-1", 24 + 205 * 2 + 102, 28, Color.WHITE, 2);
		ClientArt.coin(g2, 24 + 205 * 2 + 62, 34, (int) ((System.currentTimeMillis() / 250) % 4), 12, 18);
		ClientArt.shadow(g2, "×" + String.format("%02d", left), 24 + 205 * 2 + 84, 50, Color.WHITE, 2);
		ClientArt.shadowCentered(g2, "TIME", 24 + 205 * 3 + 102, 28, Color.WHITE, 2);
		ClientArt.shadowCentered(
		        g2, timeLeft < 0 ? "--" : String.valueOf(timeLeft), 24 + 205 * 3 + 102, 50, Color.WHITE, 2);
	}

	//Where a group's score is on the HUD (the flying coins go there)
	Point hudPoint(int gr) {
		if (gr == 0)
			return new Point(24, 50);
		if (gr == 1)
			return new Point(24 + 205 + 102, 50);
		if (gr == 2)
			return new Point(24 + 205 * 4 + 102, 50);
		return new Point(1256, 50);
	}

	//---- The bar at the bottom: items + chat, and the turn tag ----
	void bottomBar(Graphics2D g2, String tag, Color tagColor) {
		int x = 130, y = GY + 10;
		g2.setColor(new Color(0, 0, 0, 72));
		g2.fillRect(x + 4, y + 4, 606, 56);
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, 606, 56);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillRect(x + 3, y + 3, 600, 50);
		g2.setColor(new Color(0xe0e0e0));
		g2.fillRect(x + 3, y + 49, 600, 4);
		g2.setFont(ClientArt.title(9));
		g2.setColor(ClientArt.BRICK);
		g2.drawString(
		        (game.me.group >= 0 ? QuizClient.GROUPS[game.me.group] : "YOUR") + " ITEMS", x + 14, y + 33);
		if (tag != null)
			ClientArt.tag(g2, tag, 744, GY + 14, tagColor, 16);
	}

	//---- Coins, notes and fireworks on top of everything ----
	void paintEffects(Graphics2D g2, long now) {
		for (Effect e : new Vector<Effect>(game.effects)) {
			long t = now - e.start - e.delay;
			if (t < 0)
				continue;
			if (e.kind == Effect.COIN) {
				//The coin jumps out of the block, spins and fades; the points float up
				double p = Math.min(1, t / 700.0);
				double dy, sx;
				if (p < .4) {
					dy = -60 * p / .4;
					sx = 1 - .8 * p / .4;
				} else if (p < .7) {
					dy = -60 - 16 * (p - .4) / .3;
					sx = .2 + .8 * (p - .4) / .3;
				} else {
					dy = -76 + 46 * (p - .7) / .3;
					sx = 1 - .7 * (p - .7) / .3;
				}
				if (t < 700)
					ClientArt.coin(g2, e.x + 10, (int) (e.y + dy), 0, (int) (20 * sx), 30);
				double q = Math.min(1, t / 1300.0);
				float alpha = q < .8 ? 1f : (float) (1 - (q - .8) / .2);
				Composite old = g2.getComposite();
				g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, alpha)));
				ClientArt.note(g2, e.text, e.x + 28, (int) (e.y + 6 - 50 * Math.min(1, q / .8)));
				g2.setComposite(old);
			} else if (e.kind == Effect.FLY && t < 650) {
				//A coin flies to the group's score in the HUD
				double p = Math.pow(t / 650.0, 2);
				int x = (int) (e.x + (e.tx - e.x) * p), y = (int) (e.y + (e.ty - e.y) * p);
				ClientArt.coin(g2, x + 9, y, 0, 18, 28);
			}
		}
	}

	//The mouse over a block: show the dotted path (only on your turn)
	public void mouseEntered(MouseEvent e) {
		if (e.getSource() instanceof QBlock) {
			QBlock b = (QBlock) e.getSource();
			if (b.live) {
				game.pathCol[0] = b.col;
				game.pathCol[1] = b.row;
			}
		}
	}

	public void mouseExited(MouseEvent e) {
		game.pathCol[0] = -1;
	}

	public void mouseClicked(MouseEvent e) {}
	public void mousePressed(MouseEvent e) {}
	public void mouseReleased(MouseEvent e) {}
}
