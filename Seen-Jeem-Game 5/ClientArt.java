/* =====================================================================
 *  ClientArt.java  -  the drawing kit: fonts, Mario panels, buttons, tags, bubbles, castle.
 *  Only drawing: no networking here.
 * ===================================================================== */

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

class ClientArt {
	//Original Mario colours
	static final Color SKY = new Color(0x5c94fc);
	static final Color BRICK = new Color(0xc84c0c);
	static final Color BLOCK = new Color(0xfc9838);
	static final Color GREEN = new Color(0x00a800);
	static final Color PINK = new Color(0xe40058);
	static final Color BLUE = new Color(0x0058f8);
	static final Color LIGHT = new Color(0xfcd8a8);

	private static Font pixelFont = loadFont("PressStart2P-Regular.ttf");
	private static Font textFont = loadFont("VT323-Regular.ttf");
	private static Font plexFont = loadFont("IBMPlexMono-Regular.ttf");
	private static Font plexBold = loadFont("IBMPlexMono-Bold.ttf");
	private static Font arabicFont = loadFont("Lalezar-Regular.ttf");
	private static HashMap<String, BufferedImage> pictures = new HashMap<String, BufferedImage>();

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

	static Font arabic(int size) {
		if (arabicFont == null)
			return new Font(Font.DIALOG, Font.BOLD, size);
		return arabicFont.deriveFont((float) size);
	}

	//A picture from the images folder, made 3 times bigger with sharp pixels
	static BufferedImage picture(String file, int scale) {
		String key = file + scale;
		if (!pictures.containsKey(key)) {
			BufferedImage big = null;
			try {
				BufferedImage small = ImageIO.read(new File("images", file));
				big = new BufferedImage(
				        small.getWidth() * scale, small.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = big.createGraphics();
				g.drawImage(small, 0, 0, big.getWidth(), big.getHeight(), null);
				g.dispose();
			} catch (IOException ioEx) {
			}
			pictures.put(key, big);
		}
		return pictures.get(key);
	}

	//The world of a screen: sky, hills, bushes, pipe and the brick ground
	static void background(Graphics2D g2, String screen) {
		BufferedImage bg = picture("bg-" + screen + ".png", 3);
		if (bg != null)
			g2.drawImage(bg, 0, 0, null);
		else {
			g2.setColor(SKY);
			g2.fillRect(0, 0, 1280, 800);
			g2.setColor(BRICK);
			g2.fillRect(0, QuizClient.GY, 1280, 100);
		}
	}

	static void clouds(Graphics2D g2, double[][] list) {
		BufferedImage c = picture("cloud.png", 3);
		if (c == null)
			return;
		for (double[] k : list)
			g2.drawImage(c, (int) k[0], (int) k[1], (int) (162 * k[2]), (int) (90 * k[2]), null);
	}

	//A row of bricks to stand on (the lobby ledges)
	static void ledge(Graphics2D g2, int x, int y, int w) {
		BufferedImage b = picture("ledge.png", 1);
		for (int i = 0; i < w; i += 24)
			if (b != null)
				g2.drawImage(b, x + i, y, Math.min(24, w - i), 24, null);
	}

	static void shadow(Graphics2D g2, String text, int x, int y, Color color, int off) {
		g2.setColor(Color.BLACK);
		g2.drawString(text, x + off, y + off);
		g2.setColor(color);
		g2.drawString(text, x, y);
	}

	static void shadowCentered(Graphics2D g2, String text, int cx, int y, Color color, int off) {
		shadow(g2, text, cx - g2.getFontMetrics().stringWidth(text) / 2, y, color, off);
	}

	static void centered(Graphics2D g2, String text, int cx, int y) {
		g2.drawString(text, cx - g2.getFontMetrics().stringWidth(text) / 2, y);
	}

	static void lines(Graphics2D g2, String text, int x, int y, int lineHeight) {
		for (String line : text.split("\n")) {
			g2.drawString(line, x, y);
			y += lineHeight;
		}
	}

	//Splits a text into lines that fit a width
	static Vector<String> wrap(Graphics2D g2, String text, int width) {
		Vector<String> out = new Vector<String>();
		String line = "";
		for (String word : text.split(" ")) {
			String test = line.length() == 0 ? word : line + " " + word;
			if (g2.getFontMetrics().stringWidth(test) > width && line.length() > 0) {
				out.add(line);
				line = word;
			} else
				line = test;
		}
		if (line.length() > 0)
			out.add(line);
		return out;
	}

	//White panel, black outline, shadow, and an orange plate with the label
	//Same box, with its plate sitting inside the top edge (results screen)
	static void boxInside(Graphics2D g2, int x, int y, int w, int h, String label) {
		box(g2, x, y, w, h, null);
		g2.setFont(title(10));
		int lw = g2.getFontMetrics().stringWidth(label) + 28;
		g2.setColor(Color.BLACK);
		g2.fillRect(x + 22, y + 12, lw + 6, 31);
		g2.setColor(BRICK);
		g2.fillRect(x + 25, y + 15, lw, 25);
		g2.setColor(new Color(0xec8a5c));
		g2.fillRect(x + 25, y + 15, lw, 3);
		g2.setColor(Color.WHITE);
		g2.drawString(label, x + 39, y + 34);
	}

	static void box(Graphics2D g2, int x, int y, int w, int h, String label) {
		g2.setColor(new Color(0, 0, 0, 72));
		g2.fillRect(x + 5, y + 5, w, h);
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, w, h);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillRect(x + 3, y + 3, w - 6, h - 6);
		g2.setColor(new Color(0xe0e0e0));
		g2.fillRect(x + 3, y + h - 7, w - 6, 4);
		if (label == null)
			return;
		g2.setFont(title(10));
		int lw = g2.getFontMetrics().stringWidth(label) + 28;
		g2.setColor(Color.BLACK);
		g2.fillRect(x + 15, y - 13, lw + 6, 31);
		g2.setColor(BRICK);
		g2.fillRect(x + 18, y - 10, lw, 25);
		g2.setColor(new Color(0xec8a5c));
		g2.fillRect(x + 18, y - 10, lw, 3);
		g2.setColor(Color.WHITE);
		g2.drawString(label, x + 32, y + 9);
	}

	//A white label with a thick border: RED 1400, YOUR TURN...
	static void tag(Graphics2D g2, String text, int x, int y, Color border, int size) {
		g2.setFont(plex(size, true));
		int w = g2.getFontMetrics().stringWidth(text) + 22;
		int h = size + 16;
		g2.setColor(new Color(0, 0, 0, 72));
		g2.fillRect(x + 3, y + 3, w, h);
		g2.setColor(border);
		g2.fillRect(x, y, w, h);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillRect(x + 3, y + 3, w - 6, h - 6);
		g2.setColor(Color.BLACK);
		g2.drawString(text, x + 11, y + h / 2 + size / 2 - 2);
	}

	static void tagCentered(Graphics2D g2, String text, int cx, int y, Color border) {
		g2.setFont(plex(16, true));
		tag(g2, text, cx - (g2.getFontMetrics().stringWidth(text) + 22) / 2, y, border, 16);
	}

	//Yellow pixel text with a black shadow (notes in the world)
	static void note(Graphics2D g2, String text, int x, int y) {
		g2.setFont(title(10));
		int ly = y + 12;
		for (String line : text.split("\n")) {
			if (line.startsWith("WARP")) {
				shadow(g2, "WARP", x, ly, LIGHT, 2);
				//A small arrow down
				int ax = x + 50;
				g2.setColor(Color.BLACK);
				g2.fillPolygon(new int[] {ax + 2, ax + 14, ax + 8}, new int[] {ly - 4, ly - 4, ly + 4}, 3);
				g2.setColor(LIGHT);
				g2.fillPolygon(new int[] {ax, ax + 12, ax + 6}, new int[] {ly - 6, ly - 6, ly + 2}, 3);
				g2.fillRect(ax + 4, ly - 12, 4, 6);
			} else
				shadow(g2, line, x, ly, LIGHT, 2);
			ly += 16;
		}
	}

	//Speech bubble (chat messages over the heroes); y = bottom of the bubble
	static void bubbleAt(Graphics2D g2, String text, int x, int y) {
		g2.setFont(body(20));
		int w = g2.getFontMetrics().stringWidth(text) + 24;
		int h = 30;
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y - h, w, h);
		g2.fillPolygon(new int[] {x + 14, x + 26, x + 14}, new int[] {y, y, y + 12}, 3);
		g2.setColor(Color.WHITE);
		g2.fillRect(x + 3, y - h + 3, w - 6, h - 6);
		g2.setColor(Color.BLACK);
		g2.drawString(text, x + 12, y - 9);
	}

	//The professor's bubble: y = bottom; right = the bubble ends at x
	static void profBubble(Graphics2D g2, String text, int x, int y, boolean right) {
		g2.setFont(plex(15, true));
		int w = g2.getFontMetrics().stringWidth(text) + 26;
		int h = 34;
		int left = right ? x - w : x;
		g2.setColor(new Color(0, 0, 0, 72));
		g2.fillRect(left + 3, y - h + 3, w, h);
		g2.setColor(Color.BLACK);
		g2.fillRect(left, y - h, w, h);
		int tail = right ? left + w - 48 : left + 58;
		g2.fillPolygon(new int[] {tail, tail + 14, tail}, new int[] {y, y, y + 12}, 3);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillRect(left + 3, y - h + 3, w - 6, h - 6);
		g2.setColor(Color.BLACK);
		g2.drawString(text, left + 13, y - 11);
	}

	//The SEEN JEEM sign: brick plate, light inner frame, rivets
	static void titlePlate(Graphics2D g2, int x, int y, int w, int h) {
		g2.setColor(new Color(0, 0, 0, 77));
		g2.fillRect(x + 6, y + 6, w, h);
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, w, h);
		g2.setColor(BRICK);
		g2.fillRect(x + 4, y + 4, w - 8, h - 8);
		g2.setColor(new Color(0xfcbcb0));
		g2.setStroke(new BasicStroke(5));
		g2.drawRect(x + 6, y + 6, w - 13, h - 13);
		g2.setColor(Color.BLACK);
		g2.setStroke(new BasicStroke(4));
		g2.drawRect(x + 11, y + 11, w - 22, h - 22);
		g2.setStroke(new BasicStroke(1));
		int[][] rivets = {{14, 14}, {w - 34, 14}, {14, h - 34}, {w - 34, h - 34}};
		for (int[] r : rivets) {
			g2.setColor(Color.BLACK);
			g2.fillOval(x + r[0], y + r[1], 20, 20);
			g2.setColor(new Color(0xfcbcb0));
			g2.fillOval(x + r[0] + 3, y + r[1] + 3, 14, 14);
		}
		g2.setFont(title(43));
		g2.setColor(Color.BLACK);
		centered(g2, "SEEN JEEM", x + w / 2 + 5, y + 63 + 5);
		g2.setColor(LIGHT);
		centered(g2, "SEEN JEEM", x + w / 2, y + 63);
		//Arabic title right under it, inside the plate (Lalezar sits high, so its baseline is low)
		g2.setFont(arabic(60));
		g2.setColor(Color.BLACK);
		centered(g2, "سين جيم", x + w / 2 + 4, y + 112 + 4);
		g2.setColor(Color.WHITE);
		centered(g2, "سين جيم", x + w / 2, y + 112);
	}

	//A character tile (white, orange when chosen)
	static void tile(Graphics2D g2, int x, int y, int w, int h, boolean on) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x + 3, y + 3, w, h);
		g2.fillRect(x, y, w, h);
		g2.setColor(on ? BLOCK : new Color(0xfcfcfc));
		g2.fillRect(x + 3, y + 3, w - 6, h - 6);
		g2.setColor(on ? BRICK : new Color(0xd4d4d4));
		g2.fillRect(x + 3, y + h - 7, w - 6, 4);
	}

	//A ? block / price block: orange, rivets, flashing while live, brown when used
	static void block(Graphics2D g2, int x, int y, int size, String text, boolean used, boolean live,
	        int phase, long now, int fontSize) {
		Color face = BLOCK;
		if (live) {
			double p = ((now + phase) % 1600) / 1600.0;
			if (p >= .55 && p < .62)
				face = new Color(0xfc9838);
			else if (p >= .62 && p < .70)
				face = new Color(0xfcb050);
			else if (p >= .70 && p < .78)
				face = new Color(0xfcc878);
			else if (p >= .78 && p < .86)
				face = new Color(0xfcb050);
		}
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, size, size);
		g2.setColor(used ? BRICK : face);
		g2.fillRect(x + 3, y + 3, size - 6, size - 6);
		g2.setColor(used ? new Color(0xec8a5c) : LIGHT);
		g2.fillRect(x + 3, y + 3, size - 6, 3);
		g2.setColor(used ? new Color(0x8a2a00) : BRICK);
		g2.fillRect(x + 3, y + size - 6, size - 6, 3);
		rivets(g2, x, y, size);
		g2.setFont(title(fontSize));
		FontMetrics fm = g2.getFontMetrics();
		int tx = x + (size - fm.stringWidth(text)) / 2 + 1;
		int ty = y + (size + fm.getAscent()) / 2 - 1;
		if (!used) {
			g2.setColor(LIGHT);
			g2.drawString(text, tx + 1, ty + 1);
		}
		g2.setColor(used ? new Color(0xec8a5c) : Color.BLACK);
		g2.drawString(text, tx, ty);
	}

	static void rivets(Graphics2D g2, int x, int y, int size) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x + 6, y + 6, 3, 3);
		g2.fillRect(x + size - 9, y + 6, 3, 3);
		g2.fillRect(x + 6, y + size - 9, 3, 3);
		g2.fillRect(x + size - 9, y + size - 9, 3, 3);
	}

	static void miniBlock(Graphics2D g2, int x, int y, String text) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, 34, 28);
		g2.setColor(BLOCK);
		g2.fillRect(x + 2, y + 2, 30, 24);
		g2.setFont(title(7));
		g2.setColor(Color.BLACK);
		centered(g2, text, x + 17, y + 18);
	}

	static void timeSegment(Graphics2D g2, int x, int y, int w, int h, boolean on) {
		g2.setColor(on ? Color.BLACK : new Color(0x9a9a9a));
		g2.fillRect(x, y, w, h);
		g2.setColor(on ? BLOCK : new Color(0xe4e4e4));
		g2.fillRect(x + 3, y + 3, w - 6, h - 6);
		g2.setColor(on ? BRICK : new Color(0xc8c8c8));
		g2.fillRect(x + 3, y + h - 6, w - 6, 3);
	}

	static void chip(Graphics2D g2, int x, int y, Color c) {
		chip(g2, x, y, c, 14);
	}

	static void chip(Graphics2D g2, int x, int y, Color c, int size) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, size + 4, size + 4);
		g2.setColor(c);
		g2.fillRect(x + 2, y + 2, size, size);
	}

	//Darker group colours for text on white
	static Color darkGroup(int g) {
		Color[] c = {new Color(0xc84c0c), new Color(0x00a800), new Color(0x0058f8), new Color(0xac7c00)};
		return c[g];
	}

	static void chipx(Graphics2D g2, String text, int x, int y) {
		g2.setFont(title(9));
		int w = g2.getFontMetrics().stringWidth(text) + 52;
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, w, 38);
		g2.setColor(LIGHT);
		g2.fillRect(x + 3, y + 3, w - 6, 32);
		Sprites.item(g2, "dbl", x + 10, y + 7, 1.7);
		g2.setColor(Color.BLACK);
		g2.drawString(text, x + 42, y + 24);
	}

	static void hintTag(Graphics2D g2, String text, int x, int y) {
		g2.setFont(plex(14, true));
		int w = g2.getFontMetrics().stringWidth(text) + 18;
		g2.setColor(BRICK);
		g2.fillRect(x, y, w, 28);
		g2.setColor(Color.WHITE);
		g2.fillRect(x + 2, y + 2, w - 4, 24);
		g2.setColor(BRICK);
		g2.drawString(text, x + 9, y + 19);
	}

	//A player's face in a fixed square (buzzer order)
	static void avatarBox(Graphics2D g2, Player p, int x, int y, int size) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x - 2, y - 2, size + 4, size + 4);
		g2.setColor(p == null ? new Color(0xeeeeee) : new Color(0xfcfcfc));
		g2.fillRect(x, y, size, size);
		if (p == null)
			return;
		g2.setColor(Color.decode("#" + p.back));
		g2.fillRect(x + 3, y + 3, size - 6, size - 6);
		Shape old = g2.getClip();
		g2.clipRect(x + 3, y + 3, size - 6, size - 6);
		Sprites.draw(g2, p, x + 4, y + 5, 1.9);
		g2.setClip(old);
	}

	static void dashedLine(Graphics2D g2, int x, int y, int length, boolean vertical) {
		g2.setColor(new Color(0xd0d0d0));
		for (int i = 0; i < length; i += 8)
			if (vertical)
				g2.fillRect(x, y + i, 2, Math.min(4, length - i));
			else
				g2.fillRect(x + i, y, Math.min(4, length - i), 2);
	}

	static void dashedBox(Graphics2D g2, int x, int y, int w, int h) {
		g2.setColor(Color.WHITE);
		g2.fillRect(x, y, w, h);
		g2.setColor(Color.BLACK);
		g2.setStroke(
		        new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {8, 6}, 0));
		g2.drawRect(x + 1, y + 1, w - 3, h - 3);
		g2.setStroke(new BasicStroke(1));
	}

	static void arrow(Graphics2D g2, int x, int y, int size, Color c) {
		g2.setColor(Color.BLACK);
		g2.fillPolygon(
		        new int[] {x + 2, x + 2, x + size + 2}, new int[] {y + 2, y + size + 2, y + size / 2 + 2}, 3);
		g2.setColor(c);
		g2.fillPolygon(new int[] {x, x, x + size}, new int[] {y, y + size, y + size / 2}, 3);
	}

	//A coin: x = its middle. frame 0..3 makes it spin.
	static void coin(Graphics2D g2, int cx, int y, int frame, int w, int h) {
		double[] spin = {1, .5, .15, .5};
		int cw = Math.max(4, (int) (w * spin[frame % 4]));
		g2.setColor(Color.BLACK);
		g2.fillRect(cx - cw / 2 - 3, y - 3, cw + 6, h + 6);
		g2.setColor(BLOCK);
		g2.fillRect(cx - cw / 2, y, cw, h);
		g2.setColor(LIGHT);
		g2.fillRect(cx - cw / 2, y, Math.max(1, cw / 4), h);
	}

	static void lift(Graphics2D g2, int x, int y) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x, y, 48, 12);
		for (int i = 0; i < 44; i += 12) {
			g2.setColor(BLOCK);
			g2.fillRect(x + 2 + i, y + 2, Math.min(9, 44 - i), 8);
			g2.setColor(new Color(0xfcfcfc));
			if (i + 9 < 44)
				g2.fillRect(x + 2 + i + 9, y + 2, 3, 8);
		}
	}

	static void rail(Graphics2D g2, int x, int top, int bottom) {
		g2.setColor(new Color(255, 255, 255, 128));
		for (int y = top; y < bottom; y += 8)
			g2.fillRect(x, y, 2, 4);
	}

	//The flag pole of the level (the white flag waits at the top)
	static void flagpole(Graphics2D g2, int x, int top) {
		int gy = QuizClient.GY;
		g2.setColor(Color.BLACK);
		g2.fillRect(x - 2, top, 12, gy - top);
		g2.setColor(new Color(0x80d010));
		g2.fillRect(x, top, 8, gy - top);
		g2.setColor(Color.BLACK);
		g2.fillOval(x - 7, top - 15, 23, 23);
		g2.setColor(GREEN);
		g2.fillOval(x - 4, top - 12, 17, 17);
		g2.setColor(Color.BLACK);
		g2.fillPolygon(new int[] {x + 1, x - 47, x + 1}, new int[] {top + 15, top + 36, top + 57}, 3);
		g2.setColor(new Color(0xfcfcfc));
		g2.fillPolygon(new int[] {x - 2, x - 39, x - 2}, new int[] {top + 21, top + 36, top + 51}, 3);
		g2.setColor(Color.BLACK);
		g2.fillRect(x - 14, gy - 18, 36, 18);
		g2.setColor(BRICK);
		g2.fillRect(x - 12, gy - 16, 32, 16);
	}

	//Bricks drawn as a grid of black lines on orange-brown
	static void brickWall(Graphics2D g2, int x, int y, int w, int h, int cell) {
		g2.setColor(Color.BLACK);
		g2.fillRect(x - 2, y - 2, w + 4, h + 4);
		g2.setColor(BRICK);
		g2.fillRect(x, y, w, h);
		g2.setColor(Color.BLACK);
		for (int i = 0; i < h; i += cell)
			g2.fillRect(x, y + i, w, 2);
		for (int i = 0; i < w; i += cell)
			g2.fillRect(x + i, y, 2, h);
	}

	static void smallCastle(Graphics2D g2, int x) {
		int gy = QuizClient.GY;
		brickWall(g2, x, gy - 112, 140, 112, 16);
		brickWall(g2, x + 30, gy - 176, 80, 64, 16);
		g2.setColor(Color.BLACK);
		g2.fillRoundRect(x + 54, gy - 56, 32, 40, 32, 32);
		g2.fillRect(x + 54, gy - 40, 32, 40);
		g2.fillRect(x + 46, gy - 152, 12, 20);
		g2.fillRect(x + 82, gy - 152, 12, 20);
	}

	//The big castle of the results; rise 0..1 raises the winner's flag
	static void bigCastle(Graphics2D g2, int x, Color flag, double rise) {
		int gy = QuizClient.GY;
		int poleTop = gy - 264 - (int) (64 * rise);
		if (rise > 0) {
			g2.setColor(Color.BLACK);
			g2.fillRect(x + 116, poleTop, 8, gy - 264 - poleTop);
			g2.fillRect(x + 124, poleTop, 40, 30);
			g2.setColor(flag);
			g2.fillRect(x + 127, poleTop + 3, 34, 24);
		}
		brickWall(g2, x, gy - 168, 240, 168, 24);
		for (int i = 0; i < 8; i++)
			brickWall(g2, x + i * 30, gy - 186, 18, 18, 30);
		brickWall(g2, x + 50, gy - 264, 144, 96, 24);
		for (int i = 0; i < 5; i++)
			brickWall(g2, x + 50 + i * 30, gy - 282, 18, 18, 30);
		g2.setColor(Color.BLACK);
		g2.fillRoundRect(x + 96, gy - 84, 48, 60, 48, 48);
		g2.fillRect(x + 96, gy - 60, 48, 60);
		g2.fillRect(x + 74, gy - 232, 18, 30);
		g2.fillRect(x + 152, gy - 232, 18, 30);
	}

	//A firework: two rings of squares that grow and fade (t = ms since start)
	static void firework(Graphics2D g2, int cx, int cy, Color c, long t) {
		double step = Math.floor(Math.min(1, t / 1100.0) * 6) / 6;
		double scale = .2 + 1.2 * step;
		float alpha = step < .8 ? 1f : (float) Math.max(0, 1 - (step - .8) / .2);
		Composite old = g2.getComposite();
		g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		for (int i = 0; i < 12; i++) {
			double a = i / 12.0 * Math.PI * 2;
			int[] radii = {26, 48};
			for (int r : radii) {
				int px = (int) Math.round(Math.cos(a) * r / 4) * 4;
				int py = (int) Math.round(Math.sin(a) * r / 4) * 4;
				g2.setColor(r > 30 ? c : Color.WHITE);
				int s = (int) Math.max(2, 8 * scale);
				g2.fillRect(cx + (int) (px * scale), cy + (int) (py * scale), s, s);
			}
		}
		g2.setComposite(old);
	}

	//Draws pixel art from rows of letters (a = colour 0, b = colour 1, ...)
	static void sprite(Graphics2D g2, String[] rows, String[] colors, int x, int y, double scale) {
		String letters = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
		for (int r = 0; r < rows.length; r++) {
			int y1 = y + (int) Math.round(r * scale);
			int y2 = y + (int) Math.round((r + 1) * scale);
			for (int c = 0; c < rows[r].length(); c++) {
				int index = letters.indexOf(rows[r].charAt(c));
				if (index < 0)
					continue;
				int x1 = x + (int) Math.round(c * scale);
				int x2 = x + (int) Math.round((c + 1) * scale);
				g2.setColor(Color.decode(colors[index]));
				g2.fillRect(x1, y1, x2 - x1, y2 - y1);
			}
		}
	}

	//A white panel as a Swing component (sign-in pop-up, chat, how to play)
	static class Panel extends JPanel {
		private String label;

		Panel(String label) {
			this.label = label;
			setLayout(null);
			setOpaque(false);
		}

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			if (isOpaque()) {
				g2.setColor(getBackground());
				g2.fillRect(0, 0, getWidth(), getHeight());
			}
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			box(g2, 0, 16, getWidth() - 6, getHeight() - 22, label);
		}
	}

	//The chunky Mario button: brick (or green), light top edge, dark bottom edge
	static class Button extends JButton {
		private Color color;
		private boolean arrow;

		Button(String text, Color color, boolean arrow) {
			super(text);
			this.color = color;
			this.arrow = arrow;
			setFont(title(10));
			setFocusPainted(false);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			int w = getWidth() - 3, h = getHeight() - 3;
			boolean hover = getModel().isRollover() && isEnabled();
			Color c = !isEnabled()           ? new Color(0x9a9a9a)
			        : hover&& color == BRICK ? BLOCK
			        : hover                  ? color.brighter()
			                                 : color;
			int down = getModel().isPressed() ? 2 : 0;
			g2.setColor(Color.BLACK);
			g2.fillRect(3, 3, w, h);
			g2.fillRect(down, down, w, h);
			g2.setColor(c);
			g2.fillRect(3 + down, 3 + down, w - 6, h - 6);
			g2.setColor(color == GREEN      ? new Color(0x58d854)
			                : color == PINK ? new Color(0xf878f8)
			                                : new Color(0xfcbcb0));
			g2.fillRect(3 + down, 3 + down, w - 6, 3);
			g2.setColor(color == GREEN      ? new Color(0x006800)
			                : color == PINK ? new Color(0xa00038)
			                                : new Color(0x8a2a00));
			g2.fillRect(3 + down, h - 6 + down, w - 6, 3);
			g2.setFont(getFont());
			FontMetrics fm = g2.getFontMetrics();
			int tw = fm.stringWidth(getText()) + (arrow ? 20 : 0);
			int tx = (w - tw) / 2 + down + (arrow ? 20 : 0);
			int ty = (h + fm.getAscent()) / 2 - 1 + down;
			Color text = color == BRICK && !hover ? LIGHT : Color.WHITE;
			if (arrow)
				ClientArt.arrow(g2, tx - 20, ty - 10, 10, text);
			g2.setColor(Color.BLACK);
			g2.drawString(getText(), tx + 2, ty + 2);
			g2.setColor(text);
			g2.drawString(getText(), tx, ty);
		}
	}

	//MY GROUP / EVERYONE tabs of the chat
	static class TabButton extends JButton {
		boolean on = false;

		TabButton(String text) {
			super(text);
			setFont(title(8));
			setFocusPainted(false);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			g2.setColor(Color.BLACK);
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setColor(on ? BLOCK : new Color(0xfcfcfc));
			g2.fillRect(3, 3, getWidth() - 6, getHeight() - 3);
			g2.setFont(getFont());
			g2.setColor(on ? Color.BLACK : new Color(0x6a6a6a));
			centered(g2, getText(), getWidth() / 2, getHeight() / 2 + 5);
		}
	}

	//The small orange SEND button
	static class SmallButton extends JButton {
		SmallButton(String text) {
			super(text);
			setFont(title(8));
			setFocusPainted(false);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			g2.setColor(Color.BLACK);
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setColor(getModel().isRollover() ? LIGHT : BLOCK);
			g2.fillRect(3, 3, getWidth() - 6, getHeight() - 6);
			g2.setFont(getFont());
			g2.setColor(Color.BLACK);
			centered(g2, getText(), getWidth() / 2, getHeight() / 2 + 4);
		}
	}
}
