/* =====================================================================
 *  ServerArt.java  -  the drawing kit of the server window
 * ---------------------------------------------------------------------
 *  Fonts, images, coins, blocks, turtles, heroes, white panels, buttons.
 *  Only drawing: no networking and no database here.
 * ===================================================================== */

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

class ServerArt {
	private static Font pixelFont = loadFont("PressStart2P-Regular.ttf");
	private static Font textFont = loadFont("VT323-Regular.ttf");
	private static Font plexFont = loadFont("IBMPlexMono-Regular.ttf");
	private static Font plexBold = loadFont("IBMPlexMono-Bold.ttf");

	//Fonts are in the fonts folder. Without it, Java's Monospaced is used.
	private static Font loadFont(String file) {
		try {
			Font font = Font.createFont(Font.TRUETYPE_FONT, new File("fonts", file));
			GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
			return font;
		} catch (Exception ex) {
			return null;
		}
	}

	//Pictures are in the images folder (the backgrounds of the design)
	private static java.util.HashMap<String, BufferedImage> crewPictures =
	        new java.util.HashMap<String, BufferedImage>();

	//Mario crew pictures, read once
	static BufferedImage crew(String kind) {
		if (!crewPictures.containsKey(kind))
			crewPictures.put(kind, image("crew-" + kind + ".png"));
		return crewPictures.get(kind);
	}

	static BufferedImage image(String file) {
		try {
			return ImageIO.read(new File("images", file));
		} catch (IOException ioEx) {
			return null;
		}
	}

	static Font title(int size) {
		if (pixelFont == null)
			return new Font(Font.MONOSPACED, Font.BOLD, size + 4);
		return pixelFont.deriveFont((float) size);
	}

	static Font body(int size) {
		if (textFont == null)
			return new Font(Font.MONOSPACED, Font.PLAIN, size - 6);
		return textFont.deriveFont((float) size);
	}

	static Font plex(int size, boolean bold) {
		Font f = bold ? plexBold : plexFont;
		if (f == null)
			return new Font(Font.MONOSPACED, bold ? Font.BOLD : Font.PLAIN, size);
		return f.deriveFont((float) size);
	}

	static void shadowText(Graphics2D g2, String text, int x, int y, Color color) {
		g2.setColor(Color.BLACK);
		g2.drawString(text, x + 3, y + 3);
		g2.setColor(color);
		g2.drawString(text, x, y);
	}

	static void coin(Graphics2D g2, int x, int y, int frame) {
		int[] widths = {12, 8, 4, 8};
		int w = widths[frame % 4];
		g2.setColor(Color.BLACK);
		g2.fillRect(x - w / 2 - 2, y - 2, w + 4, 34);
		g2.setColor(new Color(0xfc9838));
		g2.fillRect(x - w / 2, y, w, 30);
		g2.setColor(new Color(0xfcd8a8));
		g2.fillRect(x - w / 2 + 1, y + 3, Math.max(1, w / 4), 22);
	}

	//A numbered block (orange, or brown when the step is done)
	static void block(Graphics2D g2, int x, int y, int size, String text, boolean done) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, size, size);
		g2.setColor(done ? new Color(0xc84c0c) : new Color(0xfc9838));
		g2.fillRect(x + 3, y + 3, size - 6, size - 6);
		g2.setColor(done ? new Color(0xec8a5c) : new Color(0xfcd8a8));
		g2.fillRect(x + 3, y + 3, size - 6, 3);
		g2.setColor(Color.BLACK);
		g2.fillRect(x + 6, y + 6, 3, 3);
		g2.fillRect(x + size - 9, y + 6, 3, 3);
		g2.fillRect(x + 6, y + size - 9, 3, 3);
		g2.fillRect(x + size - 9, y + size - 9, 3, 3);
		g2.setFont(title(12));
		g2.setColor(done ? new Color(0xec8a5c) : Color.BLACK);
		int w = g2.getFontMetrics().stringWidth(text);
		g2.drawString(text, x + (size - w) / 2, y + size / 2 + 6);
	}

	//A small coloured label: SELECT, INSERT...
	static void pill(Graphics2D g2, String text, Color color, int x, int y) {
		g2.setFont(title(8));
		int w = g2.getFontMetrics().stringWidth(text) + 12;
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, w + 4, 20);
		g2.setColor(color);
		g2.fillRect(x + 2, y + 2, w, 16);
		g2.setColor(Color.WHITE);
		g2.drawString(text, x + 8, y + 14);
	}

	//Pixel art from rows of letters. Each letter is a colour from the palette.
	static void pixels(Graphics2D g2, String[] rows, String palette, int x, int y, int px) {
		HashMap<Character, Color> colors = new HashMap<Character, Color>();
		for (String pair : palette.split(" "))
			colors.put(pair.charAt(0), new Color(Integer.parseInt(pair.substring(2), 16)));
		for (int r = 0; r < rows.length; r++)
			for (int c = 0; c < rows[r].length(); c++) {
				Color color = colors.get(rows[r].charAt(c));
				if (color != null) {
					g2.setColor(color);
					g2.fillRect(x + c * px, y + r * px, px, px);
				}
			}
	}

	static final String[] TURTLE = {"..............", "........kkkk..", ".......kyyyyk.", ".......kywkyk.",
	        "..kkkk.kywkyyk", ".kggwgkkyyyyyk", "kgwggwgkkyyyk.", "kggwggwggkkk..", "kgwggwggwgk...",
	        "kwwwwwwwwwwk..", ".kkkkkkkkkkk..", "..koyk.koyk...", "..koyk.koyk...", "..kkkk.kkkk..."};

	static void turtle(Graphics2D g2, int x, int y, int px) {
		pixels(g2, TURTLE, "k=000000 g=00a800 w=ffffff y=fcd030 o=fc9838", x, y, px);
	}

	static final String[] STAR = {"......kk......", ".....kyyk.....", ".....kyyk.....", "....kyyyyk....",
	        "kkkkkyyyykkkkk", "kyyyyyyyyyyyyk", ".kyyykyykyyyk.", "..kyykyykyyk..", "...kyyyyyyk...",
	        "...kyyyyyyk...", "..kyyyyyyyyk..", "..kyyykkyyyk..", ".kyyk....kyyk.", ".kkk......kkk."};

	static void star(Graphics2D g2, int x, int y, int px) {
		pixels(g2, STAR, "k=000000 y=fcd030", x, y, px);
	}

	//The players' heroes (same art as the player app). L = long hair, S = short.
	static final String[] HERO_L = {".....HHHHHH.....", "....HHHHHHHH....", "...HHHHHHHHHH...",
	        "...HHssssssHH...", "...HskssssksH...", "...HssssssssH...", "...HHssrrssHH...",
	        "...HH.ssss.HH...", "...HJJJWWJJJH...", "..sJJJJWWJJJJs..", "..sJJJJJJJJJJs..",
	        "....JJJJJJJJ....", "....PPPPPPPP....", "....PPP..PPP....", "....PPP..PPP....",
	        "...BBBB..BBBB..."};
	static final String[] HERO_S = {"................", "....HHHHHHHH....", "...HHHHHHHHHH...",
	        "...HHHHHHHHHH...", "....skssssks....", "....ssssssss....", "....sssrrsss....",
	        ".....ssssss.....", "....JJJWWJJJ....", "..sJJJJWWJJJJs..", "..sJJJJJJJJJJs..",
	        "....JJJJJJJJ....", "....PPPPPPPP....", "....PPP..PPP....", "....PPP..PPP....",
	        "...BBBB..BBBB..."};

	//look = kind.skin.hair.shirt.back.country
	static void hero(Graphics2D g2, String look, int group, int x, int y, int px) {
		String[] part = look.split("\\.");
		if (part[0].length() > 1) {
			BufferedImage img = crew(part[0]);
			if (img != null) {
				int h = (int) (16 * px * 1.1);
				int w = img.getWidth() * h / img.getHeight();
				g2.setRenderingHint(
				        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g2.drawImage(img, x + 8 * px - w / 2, y + 16 * px - h, w, h, null);
				return;
			}
		}
		String skin = part.length > 1 ? part[1] : "f3c9a3";
		String hair = part.length > 2 ? part[2] : "3a2416";
		String shirt = part.length > 3 && !part[3].equals("-")
		        ? part[3]
		        : String.format("%06x",
		                  (group >= 0 ? ServerWindow.GROUP_COLORS[group] : Color.WHITE).getRGB() & 0xffffff);
		String palette =
		        "k=000000 s=" + skin + " H=" + hair + " J=" + shirt + " r=c8404a W=ffffff P=1d3f8f B=6b3a12";
		pixels(g2, part[0].equals("S") ? HERO_S : HERO_L, palette, x, y, px);
	}

	//White panel, 3px black outline, shadow and a coloured label plate
	static void panel(Graphics2D g2, int x, int y, int w, int h, String label, Color plate) {
		g2.setColor(new Color(0, 0, 0, 90));
		g2.fillRect(x + 5, y + 5, w - 5, h - 5);
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, w - 5, h - 5);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillRect(x + 3, y + 3, w - 11, h - 11);
		g2.setColor(new Color(0xe0e0e0));
		g2.fillRect(x + 3, y + h - 12, w - 11, 4);
		if (label != null) {
			g2.setFont(title(10));
			int lw = g2.getFontMetrics().stringWidth(label) + 28;
			g2.setColor(Color.BLACK);
			g2.fillRect(x + 12, y + 11, lw + 6, 32);
			g2.setColor(plate);
			g2.fillRect(x + 15, y + 14, lw, 26);
			g2.setColor(new Color(255, 255, 255, 110));
			g2.fillRect(x + 15, y + 14, lw, 3);
			g2.setColor(plate == ServerWindow.BLOCK ? Color.BLACK : Color.WHITE);
			g2.drawString(label, x + 29, y + 32);
		}
	}

	//A chunky button: coloured block, black outline, darker bottom edge
	static class Button extends JButton {
		private Color color;

		public Button(String text, Color color) {
			super(text);
			this.color = color;
			setFont(title(10));
			setFocusPainted(false);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		public void setColor(Color c) {
			color = c;
			repaint();
		}

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			int down = getModel().isPressed() ? 2 : 0;
			Color c = isEnabled() ? color : new Color(0xa0a0a0);
			if (getModel().isRollover() && isEnabled() && !c.equals(Color.WHITE))
				c = c.brighter();
			boolean light = c.equals(Color.WHITE);
			g2.setColor(Color.BLACK);
			g2.fillRect(0, down, getWidth(), getHeight() - down);
			g2.setColor(light ? new Color(0xd4d4d4) : c.darker());
			g2.fillRect(3, 3 + down, getWidth() - 6, getHeight() - 6 - down);
			g2.setColor(c);
			g2.fillRect(3, 3 + down, getWidth() - 6, getHeight() - 10 - down);
			g2.setColor(new Color(255, 255, 255, 90));
			g2.fillRect(3, 3 + down, getWidth() - 6, 3);
			g2.setFont(getFont());
			FontMetrics fm = g2.getFontMetrics();
			int tx = (getWidth() - fm.stringWidth(getText())) / 2;
			int ty = (getHeight() - 4 + fm.getAscent() - fm.getDescent()) / 2 + down;
			if (!light) {
				g2.setColor(Color.BLACK);
				g2.drawString(getText(), tx + 2, ty + 2);
			}
			g2.setColor(light ? Color.BLACK : Color.WHITE);
			g2.drawString(getText(), tx, ty);
		}
	}
}
