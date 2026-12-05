/* =====================================================================
 *  Swatch.java  -  a colour square on the CHARACTER screen (skin, hair, shirt, background).
 * ===================================================================== */

import java.awt.*;
import javax.swing.*;

class Swatch extends JButton {
	int row;
	String color;
	private QuizClient game;

	Swatch(QuizClient game, int row, String color) {
		this.game = game;
		this.row = row;
		this.color = color;
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	void pick(Player p) {
		if (row == 0)
			p.skin = color;
		if (row == 1)
			p.hair = color;
		if (row == 2)
			p.shirt = color;
		if (row == 3)
			p.back = color;
	}

	boolean on() {
		Player p = game.me;
		String[] now = {p.skin, p.hair, p.shirt, p.back};
		return now[row].equals(color);
	}

	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		boolean team = !Sprites.canColour(game.me.kind) && row < 3;
		g2.setColor(on() ? ClientArt.BLOCK : Color.WHITE);
		g2.fillRect(0, 0, 24, 24);
		g2.setColor(Color.BLACK);
		g2.fillRect(2, 2, 20, 20);
		if (color.equals("-")) {
			//Your group's colour
			for (int i = 0; i < 4; i++) {
				g2.setColor(QuizClient.GROUP_COLORS[i]);
				g2.fillRect(4 + (i % 2) * 8, 4 + (i / 2) * 8, 8, 8);
			}
		} else {
			g2.setColor(Color.decode("#" + color));
			g2.fillRect(4, 4, 16, 16);
		}
		if (team) {
			g2.setColor(new Color(255, 255, 255, 170));
			g2.fillRect(0, 0, 24, 24);
		}
	}
}
