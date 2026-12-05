/* =====================================================================
 *  Tile.java  -  a character tile on the CHARACTER screen.
 * ===================================================================== */

import java.awt.*;
import javax.swing.*;

class Tile extends JButton {
	String kind;
	private QuizClient game;

	Tile(QuizClient game, String kind) {
		this.game = game;
		this.kind = kind;
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		boolean on = game.me.kind.equals(kind);
		ClientArt.tile(g2, 0, 0, getWidth() - 3, getHeight() - 3, on || getModel().isRollover());
		if (getModel().isRollover() && !on) {
			g2.setColor(new Color(0xfcd8a8));
			g2.fillRect(3, 3, getWidth() - 9, getHeight() - 13);
		}
		Player p = new Player("");
		p.setLook(game.me.look());
		p.kind = kind;
		p.group = -2;
		Sprites.draw(g2, p, 13, 10, 3.9);
		g2.setFont(ClientArt.title(8));
		g2.setColor(Color.BLACK);
		String[] names = {"LONG", "SHORT", "MERYEM", "NOUR", "ALRAYYAN"};
		String n = kind.length() == 1 ? names["LSMNA".indexOf(kind)] : kind.toUpperCase();
		ClientArt.centered(g2, n, (getWidth() - 3) / 2, getHeight() - 18);
	}
}
