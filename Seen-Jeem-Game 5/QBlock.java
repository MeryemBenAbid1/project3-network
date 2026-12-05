/* =====================================================================
 *  QBlock.java  -  a ? block or a price block (a JButton). It flashes while you may hit it
 *  and bumps up when it is hit.
 * ===================================================================== */

import java.awt.*;
import javax.swing.*;

class QBlock extends JButton {
	String text;
	int size, col = 0, row = 0;
	boolean used = false, live = false, green = false;
	private long bumpStart = 0;

	QBlock(String text, int size) {
		this.text = text;
		this.size = size;
		setSize(size + 16, size + 28);
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setOpaque(false);
	}

	void bump() {
		bumpStart = System.currentTimeMillis();
	}

	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		long now = System.currentTimeMillis();
		int up = 0;
		if (now - bumpStart < 200)
			up = (int) (Math.sin((now - bumpStart) / 200.0 * Math.PI) * 12);
		int phase = ((col * 7 + row * 3) % 10) * 160;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		if (green) {
			ClientArt.block(g2, 8, 20 - up, size, text, false, false, 0, now, size > 48 ? 16 : 10);
			g2.setColor(new Color(0x80d010));
			g2.fillRect(11, 23 - up, size - 6, size - 6);
			ClientArt.rivets(g2, 8, 20 - up, size);
		} else
			ClientArt.block(g2, 8, 20 - up, size, text, used, live, phase, now,
			        size > 48 ? 16 : (text.length() > 3 ? 9 : 10));
		if (live && getModel().isRollover()) {
			g2.setColor(Color.WHITE);
			g2.setStroke(new BasicStroke(3));
			g2.drawRect(4, 16 - up, size + 7, size + 7);
			g2.setStroke(new BasicStroke(1));
		}
	}
}
