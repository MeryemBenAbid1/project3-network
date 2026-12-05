/* =====================================================================
 *  Sprites.java  -  the pixel art: the heroes, our team, the professor, items, icons, flags.
 * ===================================================================== */

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.*;

class Sprites {
	static final String[] SKINS = {"f3c9a3", "e9b48a", "c98e62", "a86f4a"};
	static final String[] HAIRS = {"1c1410", "3a2416", "6b3a12", "8a4a20", "c8a060"};
	static final String[] SHIRTS = {"-", "f0782b", "2bb1a6", "6a4fc6", "f6c945", "e86f8f", "3a9c35"};
	static final String[] BACKS = {"2b2763", "1a7d76", "4a3591", "9c2f5a", "3f7a28", "2f6fd0"};

	//Our team's names get our own characters
	//The Mario crew (pictures in the images folder)
	static final String[] CREW = {"mario", "luigi", "peach", "daisy", "toad", "waluigi", "yoshi", "koopa"};

	//Only LONG and SHORT take the skin / hair / shirt colours
	static boolean canColour(String kind) {
		return kind.equals("L") || kind.equals("S");
	}

	static String teamKind(String name) {
		String n = name.toLowerCase();
		if (n.startsWith("meryem") || n.startsWith("maryam")) return "M";
		if (n.startsWith("nour")) return "N";
		if (n.startsWith("alrayyan") || n.startsWith("rayan") || n.startsWith("rayyan")) return "A";
		return "L";
	}

	//Pixel art from rows of letters; palette like "k=000000 r=e40058"
	static void pixels(Graphics2D g2, String[] rows, String palette, int x, int y, double px) {
		HashMap<Character, Color> colors = new HashMap<Character, Color>();
		for (String pair : palette.split(" "))
			colors.put(pair.charAt(0), new Color(Integer.parseInt(pair.substring(2), 16)));
		for (int r = 0; r < rows.length; r++) {
			int y1 = y + (int) Math.round(r * px), y2 = y + (int) Math.round((r + 1) * px);
			for (int c = 0; c < rows[r].length(); c++) {
				Color color = colors.get(rows[r].charAt(c));
				if (color == null)
					continue;
				int x1 = x + (int) Math.round(c * px), x2 = x + (int) Math.round((c + 1) * px);
				g2.setColor(color);
				g2.fillRect(x1, y1, x2 - x1, y2 - y1);
			}
		}
	}

	//A player 16 pixels wide: (x, top) is the corner, px = size of one pixel
	static void draw(Graphics2D g2, Player p, int x, int top, double px) {
		if (p == null)
			return;
		double size = 16 * px;
		if (p.kind.length() > 1) {
			//A Mario crew picture (images/crew-mario.png...), same height as the team
			BufferedImage img = ClientArt.picture("crew-" + p.kind + ".png", 1);
			if (img != null) {
				int h = (int) (size * 1.1);
				int w = img.getWidth() * h / img.getHeight();
				Object hint = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
				g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
						RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g2.drawImage(img, x + (int) (size / 2) - w / 2, top + (int) size - h, w, h, null);
				if (hint != null)
					g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
				return;
			}
		}
		if (p.kind.equals("M") || p.kind.equals("N") || p.kind.equals("A")) {
			String[] rows = p.kind.equals("M") ? MERYEM : p.kind.equals("N") ? NOUR : ALRAYYAN;
			String[] colors = p.kind.equals("M") ? MERYEM_COLORS : p.kind.equals("N") ? NOUR_COLORS
					: ALRAYYAN_COLORS;
			double height = size * 1.1;
			double scale = height / rows.length;
			int w = (int) (rows[0].length() * scale);
			ClientArt.sprite(g2, rows, colors, x + (int) (size / 2) - w / 2,
					top + (int) (size - height), scale);
			return;
		}
		String shirt = p.shirt;
		if (shirt.equals("-"))
			shirt = p.group >= 0 ? String.format("%06x", QuizClient.GROUP_COLORS[p.group].getRGB() & 0xffffff)
					: "fcfcfc";
		String palette = "k=000000 s=" + p.skin + " H=" + p.hair + " J=" + shirt
				+ " r=c8404a W=ffffff P=1d3f8f B=6b3a12";
		pixels(g2, p.kind.equals("S") ? HERO_S : HERO_L, palette, x, top, px);
	}

	//Same, but smaller (scale 0.6 = shrunk after a wrong answer), feet stay on the ground
	static void drawScaled(Graphics2D g2, Player p, int x, int top, double px, double scale) {
		if (scale >= 1) {
			draw(g2, p, x, top, px);
			return;
		}
		AffineTransform old = g2.getTransform();
		double size = 16 * px;
		g2.translate(x + size / 2, top + size);
		g2.scale(scale, scale);
		draw(g2, p, (int) (-size / 2), (int) -size, px);
		g2.setTransform(old);
	}

	static void item(Graphics2D g2, String name, int x, int y, double px) {
		if (name.equals("dbl"))
			pixels(g2, MUSHROOM, MUSHROOM_PAL, x, y, px);
		else if (name.equals("skip"))
			pixels(g2, STAR, STAR_PAL, x, y, px);
		else
			pixels(g2, BLOCK, BLOCK_PAL, x, y, px);
	}

	//A small icon over each category, chosen from words in its name
	static String iconFor(String category) {
		String c = category.toUpperCase();
		if (c.contains("KUWAIT")) return "kuwait";
		if (c.contains("NETWORK") || c.contains("PROGRAM") || c.contains("INVENTION")) return "java";
		if (c.contains("FOOD") || c.contains("FRUIT") || c.contains("DRINK")) return "food";
		if (c.contains("SPORT")) return "sports";
		if (c.contains("GAME")) return "movies";
		if (c.contains("LANGUAGE") || c.contains("DIALECT")) return "lahjat";
		if (c.contains("SCIENCE") || c.contains("ASTRONOMY") || c.contains("BODY")
				|| c.contains("WEATHER") || c.contains("DINOSAUR")) return "science";
		return "globe";
	}

	static void icon(Graphics2D g2, String name, int x, int y, double px) {
		if (name.equals("food")) pixels(g2, ICON_FOOD, ICON_FOOD_PAL, x, y, px);
		else if (name.equals("kuwait")) pixels(g2, ICON_KUWAIT, ICON_KUWAIT_PAL, x, y, px);
		else if (name.equals("movies")) pixels(g2, ICON_MOVIES, ICON_MOVIES_PAL, x, y, px);
		else if (name.equals("sports")) pixels(g2, ICON_SPORTS, ICON_SPORTS_PAL, x, y, px);
		else if (name.equals("science")) pixels(g2, ICON_SCIENCE, ICON_SCIENCE_PAL, x, y, px);
		else if (name.equals("java")) pixels(g2, ICON_JAVA, ICON_JAVA_PAL, x, y, px);
		else if (name.equals("lahjat")) pixels(g2, ICON_LAHJAT, ICON_LAHJAT_PAL, x, y, px);
		else pixels(g2, ICON_GLOBE, ICON_GLOBE_PAL, x, y, px);
	}

	//Small flags (10 x 6 pixels)
	static void flag(Graphics2D g2, String code, int x, int y, double px) {
		String[] rows = null;
		String pal = null;
		if (code.equals("KW")) { rows = FLAG_KW; pal = "k=000000 g=00a800 w=fcfcfc r=d82800"; }
		if (code.equals("TN")) { rows = FLAG_TN; pal = "r=d82800 w=fcfcfc"; }
		if (code.equals("LB")) { rows = FLAG_LB; pal = "r=d82800 w=fcfcfc g=00a800"; }
		if (code.equals("SA")) { rows = FLAG_SA; pal = "g=006c35 w=fcfcfc"; }
		if (code.equals("EG")) { rows = FLAG_EG; pal = "r=d82800 w=fcfcfc k=000000 y=c09300"; }
		if (rows == null)
			return;
		g2.setColor(Color.BLACK);
		g2.fillRect(x - 1, y - 1, (int) (10 * px) + 2, (int) (6 * px) + 2);
		if (code.equals("TN")) {
			tunisia(g2, x, y, 10 * px, 6 * px);
			return;
		}
		pixels(g2, rows, pal, x, y, px);
	}

	//Tunisia's crescent and star are too round for pixels: drawn with shapes
	static void tunisia(Graphics2D g2, int x, int y, double w, double h) {
		Graphics2D g = (Graphics2D) g2.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.translate(x, y);
		Color red = new Color(0xe70013);
		g.setColor(red);
		g.fill(new Rectangle2D.Double(0, 0, w, h));
		double cx = w / 2, cy = h / 2, d = h * 0.6;
		g.setColor(Color.WHITE);
		g.fill(new Ellipse2D.Double(cx - d / 2, cy - d / 2, d, d));
		//The crescent: a red circle with a white circle cut out of its right side
		double r1 = d * 0.38, r2 = d * 0.31;
		g.setColor(red);
		g.fill(new Ellipse2D.Double(cx - d * 0.05 - r1, cy - r1, 2 * r1, 2 * r1));
		g.setColor(Color.WHITE);
		g.fill(new Ellipse2D.Double(cx + d * 0.06 - r2, cy - r2, 2 * r2, 2 * r2));
		//The star, inside the crescent
		g.setColor(red);
		Path2D.Double star = new Path2D.Double();
		double sr = d * 0.17, sx = cx + d * 0.1;
		for (int i = 0; i < 10; i++) {
			double a = Math.PI / 5 * i - Math.PI / 2 - Math.PI / 10 + Math.PI / 2;
			double rr = i % 2 == 0 ? sr : sr * 0.42;
			double px = sx + Math.cos(a - Math.PI / 2) * rr, py = cy + Math.sin(a - Math.PI / 2) * rr;
			if (i == 0)
				star.moveTo(px, py);
			else
				star.lineTo(px, py);
		}
		star.closePath();
		g.fill(star);
		g.dispose();
	}

	static final String[] FLAG_KW = {"kkgggggggg", "kkkggggggg", "kkkwwwwwww", "kkkwwwwwww", "kkkrrrrrrr", "kkrrrrrrrr"};
	static final String[] FLAG_TN = {"rrrrrrrrrr", "rrrrwwwrrr", "rrrwrrwwrr", "rrrwrrwwrr", "rrrrwwwrrr", "rrrrrrrrrr"};
	static final String[] FLAG_LB = {"rrrrrrrrrr", "wwwwggwwww", "wwwggggwww", "wwggggggww", "wwwwggwwww", "rrrrrrrrrr"};
	static final String[] FLAG_SA = {"gggggggggg", "ggwgwwgwgg", "ggwwwwwwgg", "gggggggggg", "ggwwwwwwwg", "gggggggggg"};
	static final String[] FLAG_EG = {"rrrrrrrrrr", "rrrrrrrrrr", "wwwwyywwww", "wwwwyywwww", "kkkkkkkkkk", "kkkkkkkkkk"};

	static final String ICON_GLOBE_PAL = "k=000000 b=0078f8 g=00a800";
	static final String[] ICON_GLOBE = {"....kkkk....", "..kkbbggkk..", ".kbbbgggbbk.", ".kbbggbbbbk.",
		"kbbbggbbgbbk", "kbbbbbbgggbk", "kbggbbbgggbk", "kbgggbbbgbbk", ".kbggbbbbbk.", ".kbbbbbbbbk.",
		"..kkbbbbkk..", "....kkkk...."};

	//The players' heroes: L = long hair, S = short hair (H hair, s skin, J shirt)
	static final String[] HERO_L = {
		".....HHHHHH.....", "....HHHHHHHH....", "...HHHHHHHHHH...", "...HHssssssHH...",
		"...HskssssksH...", "...HssssssssH...", "...HHssrrssHH...", "...HH.ssss.HH...",
		"...HJJJWWJJJH...", "..sJJJJWWJJJJs..", "..sJJJJJJJJJJs..", "....JJJJJJJJ....",
		"....PPPPPPPP....", "....PPP..PPP....", "....PPP..PPP....", "...BBBB..BBBB..."};
	static final String[] HERO_S = {
		"................", "....HHHHHHHH....", "...HHHHHHHHHH...", "...HHHHHHHHHH...",
		"....skssssks....", "....ssssssss....", "....sssrrsss....", ".....ssssss.....",
		"....JJJWWJJJ....", "..sJJJJWWJJJJs..", "..sJJJJJJJJJJs..", "....JJJJJJJJ....",
		"....PPPPPPPP....", "....PPP..PPP....", "....PPP..PPP....", "...BBBB..BBBB..."};
	static final String MUSHROOM_PAL = "k=000000 r=e40058 w=ffffff s=fcd8a8";
	static final String[] MUSHROOM = {"....kkkkkk....", "..kkrrrrwwkk..", ".krrrrrwwwwrk.", ".kwwrrrwwwwrk.", "kwwwwrrrrrrrrk", "kwwwwrrrrrwwrk", "krwwrrrrrwwwwk", "krrrrrrrrwwwwk", ".kkkkkkkkkkkk.", "..kssssssssk..", "..kssksskssk..", "..kssksskssk..", "..kssssssssk..", "...kkkkkkkk..."};
	static final String STAR_PAL = "k=000000 y=fcd030 o=fc9838";
	static final String[] STAR = {"......kk......", ".....kyyk.....", ".....kyyk.....", "....kyyyyk....", "kkkkkyyyykkkkk", "kyyyyyyyyyyyyk", ".kyyykyykyyyk.", "..kyykyykyyk..", "...kyyyyyyk...", "...kyyyyyyk...", "..kyyyyyyyyk..", "..kyyykkyyyk..", ".kyyk....kyyk.", ".kkk......kkk."};
	static final String BLOCK_PAL = "k=000000 o=fc9838 d=ac7c00 w=ffffff";
	static final String[] BLOCK = {".kkkkkkkkkkkk.", "kooooooooooook", "kodoooooooodok", "kooooowwwooook", "koooowwowwkook", "kooookooowkook", "koooooowwkoook", "koooooowkooook", "kooooooooooook", "koooooowkooook", "koooooowkooook", "kodoooooooodok", "kooooooooooook", ".kkkkkkkkkkkk."};
	static final String ICON_FOOD_PAL = "k=000000 w=fcfcfc b=0078f8 y=fcd030 r=e40058";
	static final String[] ICON_FOOD = {"............", "...w.w..w...", "..wwwwwwww..", ".wwwywwwwww.", ".wwwwwwrwww.", "kkkkkkkkkkkk", "kbbbbbbbbbbk", ".kbbbbbbbbk.", "..kbbbbbbk..", "...kkkkkk...", "....kkkk....", "............"};
	static final String ICON_KUWAIT_PAL = "k=000000 b=0078f8 g=00a800 w=fcfcfc s=5c94fc";
	static final String[] ICON_KUWAIT = {"....k.......", "...kbk......", "..kbbbk.....", "..kbgbk..k..", "...kbk..kbk.", "....k...kbk.", "....k....k..", "....k....k..", "....k....k..", "...kwk..kwk.", "..kwwwkkwwwk", "kkkkkkkkkkkk"};
	static final String ICON_MOVIES_PAL = "k=000000 w=fcfcfc d=444444";
	static final String[] ICON_MOVIES = {"kkkkkkkkkkkk", "kwkkwkkwkkwk", "kkkkkkkkkkkk", "kdddddddddd.", "kdddddddddk.", "kddwwwwdddk.", "kddwwwwdddk.", "kddwwwwdddk.", "kdddddddddk.", "kdddddddddk.", "kkkkkkkkkkk.", "............"};
	static final String ICON_SPORTS_PAL = "k=000000 w=fcfcfc";
	static final String[] ICON_SPORTS = {"....kkkk....", "..kkwwwwkk..", ".kwwkkkkwwk.", ".kwkkkkkkwk.", "kwwkkkkkkwwk", "kwwwkkkkwwwk", "kwwwwkkwwwwk", "kkwwwwwwwwkk", ".kkwwwwwwkk.", ".kwkkwwkkwk.", "..kkwwwwkk..", "....kkkk...."};
	static final String ICON_SCIENCE_PAL = "k=000000 w=fcfcfc g=00a800 l=80d010";
	static final String[] ICON_SCIENCE = {"....kkkk....", "....kwwk....", "....kwwk....", "....kwwk....", "...kwwwwk...", "...kwwwwk...", "..kwwwwwwk..", "..kgllgggk..", ".kgglggggkk.", ".kgggglgggk.", ".kkkkkkkkkk.", "............"};
	static final String ICON_JAVA_PAL = "k=000000 w=fcfcfc b=8a4a10 s=bbbbbb";
	static final String[] ICON_JAVA = {"...s..s.....", "..s..s......", "...s..s.....", "............", "kkkkkkkkk...", "kwbbbbbbkkk.", "kwbbbbbbk.k.", "kwwwwwwwk.k.", "kwwwwwwwkkk.", ".kwwwwwk....", "..kkkkk.....", "............"};
	static final String ICON_LAHJAT_PAL = "k=000000 w=fcfcfc b=0058f8 r=e40058";
	static final String[] ICON_LAHJAT = {"kkkkkkk.....", "kwwwwwk.....", "kwbwbwk.....", "kwwwwwk.....", "kkkwkkk.....", "..kkkkkkkkk.", "...krrrrrrk.", "...krwrwrrk.", "...krrrrrrk.", "...kkkkrkkk.", ".......kk...", "............"};
	//The professor (Dr. Awad) and the team, drawn for the Seen Jeem design
	static final String[] PROF_COLORS = {"#000000","#16161c","#26262e","#4a4a5c","#fcfcfc","#c8916a","#e4b48c","#2b1e17","#d8eef8","#ffffff","#1a1410","#f0caa6","#4d3a2d","#8a4434","#1f2e5e","#e0484e","#f1a6a8","#34508e","#141f42","#18181c","#a8a8b4","#d8b45a","#5e5e68","#3d3d44","#28282d","#40619a","#5a3a1e","#5a7cb6","#2d4673","#3a2414","#5c3a22"};
	static final String[] PROF = {
		".................aa.................",
		"..............aaabbaaa..............",
		"............aacddddddcaa............",
		"...........accddddddddcca...........",
		"..........acdbdddeeeddbcca..........",
		"..........accbddeeedddbcca..........",
		"..........accbccccccccbcca..........",
		"..........adddddddddddddda..........",
		".........acccccccccccccccca.........",
		"..........abccccccccccccba..........",
		"..........affbbbbbbbbbbffa..........",
		".........aghgaaaaggaaaaghga.........",
		".........afaaaijaaaaijaaafa.........",
		".........agagakialgakiagaga.........",
		"..........aagaaaaffaaaagaa..........",
		"...........amggggffggggma...........",
		"...........ahhghhhhhhghha...........",
		"...........ahmhhhmhhhhmha...........",
		"...........ahhhhnnnnhhhha...........",
		"............ahhmhhhhmhha............",
		".........aaaaahhhhmhhhaaaaa.........",
		"........aooooepffffffqeooooa........",
		".....aaaoooooreeqeqeqeroooooaa......",
		"....aooosooooorqpqpqpqroooosooa.....",
		"....aroosoooooreqeqeqrooooosooa.....",
		"....aroosoooooorpqpqprooooosooa.....",
		"....aroosoooooorqeqerssssoosooaaaaa.",
		"....aroosoooooorpqpqroooooogggttttta",
		"....aroosoooooooreqerooooooggfuaaua.",
		"....aroosooooooorqprooooooooaauaaua.",
		"....aroosoooooooreqrooooooooaauaaua.",
		"....aroosoooooooosooooooooooaauaaua.",
		"....aroosoooooooosvoooooooooaauaaua.",
		"....aroosoooooooosooooooooooawwwwwwa",
		"....aroossssssssssssssssssssaxxxxxya",
		"....aooooazzzzzAAuuAAzzzzzaaaxxxxxya",
		"....aggggazzzzzzzzzzzzzzzza.axuuuuya",
		"....afgggazBzzzzzzzzzzzzBza.axyyyyya",
		".....aaaaazBzzzzCaaCzzzzBza.axywwyya",
		".........azBzzzzCaaCzzzzBza.axyyyyya",
		".........azBzzzzCaaCzzzzBza.axyyyyya",
		".........azBzzzzCaaCzzzzBza.axxxxxya",
		".........azBzzzzCaaCzzzzBza.axxxxxya",
		".........azzzzzzCaaCzzzzzza.axxxxxya",
		"........aDEEEDDDDaaDEEEDDDDa.attatta",
		"........aDDDDDDDDaaDDDDDDDDa.ata.ata",
		".........aaaaaaaa..aaaaaaaa...a...a."
	};

	static final String[] PROF_WAVE_COLORS = {"#000000","#16161c","#26262e","#4a4a5c","#fcfcfc","#c8916a","#e4b48c","#2b1e17","#d8eef8","#ffffff","#1a1410","#f0caa6","#1f2e5e","#4d3a2d","#8a4434","#e0484e","#f1a6a8","#34508e","#141f42","#18181c","#a8a8b4","#d8b45a","#5e5e68","#3d3d44","#28282d","#40619a","#5a3a1e","#5a7cb6","#2d4673","#3a2414","#5c3a22"};
	static final String[] PROF_WAVE = {
		".................aa.................",
		"..............aaabbaaa..............",
		"............aacddddddcaa............",
		"...........accddddddddcca...........",
		"..........acdbdddeeeddbcca..........",
		"..........accbddeeedddbcca..........",
		"..........accbccccccccbcca..........",
		"..........adddddddddddddda..........",
		".........acccccccccccccccca.........",
		"..........abccccccccccccba..........",
		"..........affbbbbbbbbbbffa..........",
		"..aaa....aghgaaaaggaaaaghga.........",
		".aggga...afaaaijaaaaijaaafa.........",
		".aggga...agagakialgakiagaga.........",
		".aggga....aagaaaaffaaaagaa..........",
		".ammmma....anggggffggggna...........",
		".ammmma....ahhghhhhhhghha...........",
		".ammmma....ahnhhhnhhhhnha...........",
		".ammmma....ahhhhoooohhhha...........",
		".ammmma.....ahhnhhhhnhha............",
		".ammmma..aaaaahhhhnhhhaaaaa.........",
		".ammmmaaammmmepffffffqemmmma........",
		".ammmmmmmmmmmreeqeqeqermmmmmaa......",
		".ammmmmmammmmmrqpqpqpqrmmmmsmma.....",
		"..aaammmammmmmreqeqeqrmmmmmsmma.....",
		".....aaaammmmmmrpqpqprmmmmmsmma.....",
		"........ammmmmmrqeqerssssmmsmmaaaaa.",
		"........ammmmmmrpqpqrmmmmmmgggttttta",
		"........ammmmmmmreqermmmmmmggfuaaua.",
		"........ammmmmmmrqprmmmmmmmmaauaaua.",
		"........ammmmmmmreqrmmmmmmmmaauaaua.",
		"........ammmmmmmmsmmmmmmmmmmaauaaua.",
		"........ammmmmmmmsvmmmmmmmmmaauaaua.",
		"........ammmmmmmmsmmmmmmmmmmawwwwwwa",
		"........asssssssssssssssssssaxxxxxya",
		".....aaaaazzzzzAAuuAAzzzzzaaaxxxxxya",
		"....aggggazzzzzzzzzzzzzzzza.axuuuuya",
		"....afgggazBzzzzzzzzzzzzBza.axyyyyya",
		".....aaaaazBzzzzCaaCzzzzBza.axywwyya",
		".........azBzzzzCaaCzzzzBza.axyyyyya",
		".........azBzzzzCaaCzzzzBza.axyyyyya",
		".........azBzzzzCaaCzzzzBza.axxxxxya",
		".........azBzzzzCaaCzzzzBza.axxxxxya",
		".........azzzzzzCaaCzzzzzza.axxxxxya",
		"........aDEEEDDDDaaDEEEDDDDa.attatta",
		"........aDDDDDDDDaaDDDDDDDDa.ata.ata",
		".........aaaaaaaa..aaaaaaaa...a...a."
	};

	static final String[] MERYEM_COLORS = {"#000000","#1a1218","#3b2323","#784e43","#d9a07c","#f0c6a2","#1e120c","#ffffff","#b8665e","#d08a80","#17171c","#2a2a32","#1f2c4c","#f4f4f4","#b4b4c0"};
	static final String[] MERYEM = {
		"............abbbbaaabbbba............",
		"..........aabccccbbbccccbaa..........",
		"........aabbccccccbccccccbbaa........",
		".......abbcccbbbbccbbbbccccbba.......",
		"......abccbccccccbbbccccccbccba......",
		".....abccbbcccbcdcbccccbccbbccba.....",
		".....abcccbcbcbcbbbbbcccbcbcccba.....",
		"....aabccbdcbbccbeeeebccbccbccbaa....",
		"...abbbcbbccbbccbeffebccbbcbbcbbba...",
		"..abdccbcdbbcbcbeffffbbbcbbccbdcdba..",
		"..abdcbbccbbcbbeffffffebccbccbbccba..",
		"...abbbbbbcbbeeffffffffebbcbbbbbbaa..",
		".aabbcbccbbbbcccfffffccccbbbccbcbbba.",
		"abcdcbbccaaaaaaadfffdaaaaaaabcbbccdba",
		"abccbbcbagegffffaafaaffffgfgabdbbccba",
		".abccbcaaegggggffaaaffggggggaacbccba.",
		".abcccbbagghggggfaeafgggghggacbcccba.",
		"abcccbcbagfhggghfafafhggghfgabcbcccba",
		"bddbbcbbbaefffffaeeeafffffdabbccbbddb",
		"bbcbcbbccbaaaaaaeefeeaaaaaabccbbcbcbb",
		"aabccbcccbeeeeefffffffeeeeebcccbccbaa",
		"abcccbcbbbefffffffffffffffebbbcbcccba",
		"bcccbdbbcbefffffiiiiifffffebccbdbccdb",
		"bccccbbccbbefffffjjjfffffebbbccbccccb",
		"abcbbbddbbbbefffffffffffebbccbcbbbcba",
		".abbccccbbcbbefffffffffebbcbbcbccbaa.",
		".abdcccbcbccbbeefffffeebbccbcbcbbcba.",
		"abccccbccbbccbbbbeeebbbbccbbccbcccba.",
		".abbbcbbbcbbcbbbebbbebbbcbbbbbbcbca..",
		"..abbbcbbbbcbbbbeeeeebbbbccbbbcbbbba.",
		"...aabccbbbbbbbbfeeefbbbbbbbbccbabba.",
		".....abbaabbabbbfffffbbbabbaabba.aa..",
		"......aaaaaabbfffffffffbbaaaaaa......",
		".......acccccefffffffffeccccca.......",
		".......akkkkkkkkfffffkkkkkkkka.......",
		".......akkkkkkkkkfffkkkkkkkkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......akklkkkkkkkkkkkkkkklkka.......",
		".......afffmmmmmmmmmmmmmmmfffa.......",
		"........aaammmmmmmmmmmmmmmaaa........",
		"..........ammmmmmmammmmmmma..........",
		"..........ammmmmmmammmmmmma..........",
		"..........ammmmmmmammmmmmma..........",
		"..........ammmmmmmammmmmmma..........",
		"..........ammmmmmmammmmmmma..........",
		".........annnonnnnannnonnnna.........",
		".........aooooooooaooooooooa........."
	};

	static final String[] NOUR_COLORS = {"#000000","#fcfcfc","#e0a97f","#3a2418","#2e1c12","#c98a86","#7a1f30","#a03a50","#d8d8e4","#1c1c22","#2a1c16"};
	static final String[] NOUR = {
		"..........aaaa..........",
		"........aabbbbaa........",
		".......abbbbbbbba.......",
		".......abccccccba.......",
		"......abbddccddbba......",
		"......abbaccccabba......",
		"......abbceccecbba......",
		"......abbceccecbba......",
		"......abbccccccbba......",
		"......abbccffccbba......",
		"......abbbccccbbba......",
		".....aagbbbbbbbbgaa.....",
		"....aggghiiiiiihggga....",
		"....aggghgjjjjghggga....",
		"....aggghgjjjjghggga....",
		"....aggghgjjjjghggga....",
		"....agggggjjjjggggga....",
		"....accajjjjjjjjacca....",
		".....aaajjjjjjjjaaa.....",
		".......ajjjaajjja.......",
		".......ajjjaajjja.......",
		"......akkkkkkkkkka......",
		"......akkkkkkkkkka......"
	};

	static final String[] ALRAYYAN_COLORS = {"#000000","#6e4a2e","#a07450","#f3c9a3","#7a5236","#2e1c12","#c0605a","#22305c","#2f4072","#2c2c36","#e0607a","#f4a0b4","#3a8a3a","#18181e","#a8a8b4","#e4e4ec"};
	static final String[] ALRAYYAN = {
		"........aaaaaaaa........",
		".......abcbbbbcba.......",
		"......abbcbbbbcbba......",
		".....abbbddddddbbba.....",
		"....abbbbeeddeebbbba....",
		"....abbddddddddddbba....",
		"....acbdddfddfdddbca....",
		"...abcbdddfddfdddbcba...",
		"...abcbddddddddddbcba...",
		"...abcbddddggddddbcba...",
		"...abcbaddddddddabcba...",
		"...abcbhhijjjjihhbcba...",
		"...ahcbklijjjjihhbcha...",
		"...ahcbkkijjjjihhbcha...",
		"...ahcbmhijjjjihhbcha...",
		"...ahcbhhijjjjihhbcha...",
		"...ahcbhhijjjjihhbcha...",
		"...ahcbhhinnnnihhbcha...",
		"...addhhhinnnnihhhdda...",
		"....achhhinnnnihhhca....",
		".....aaannnnnnnnaaa.....",
		".......annnnnnnna.......",
		".......annnaannna.......",
		".......annnaannna.......",
		"......aoopoooopooa......",
		"......appppppppppa......"
	};

}
