/* =====================================================================
 *  ItemButton.java  -  an item in the bottom bar: mushroom x2, star SKIP, ? block HINT.
 * ===================================================================== */

import java.awt.*;
import javax.swing.*;

class ItemButton extends JButton {
	String item;
	boolean left = true, armed = false;

	ItemButton(QuizClient game, String item) {
		this.item = item;
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		if (!left)
			g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, .25f));
		Sprites.item(g2, item, 4, 6, 2);
		g2.setFont(ClientArt.title(9));
		g2.setColor(Color.BLACK);
		g2.drawString(item.equals("dbl") ? "×2" : item.toUpperCase(), 40, 27);
		if (armed) {
			g2.setColor(ClientArt.BLOCK);
			g2.setStroke(new BasicStroke(3));
			g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
		}
	}
}
