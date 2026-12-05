/* =====================================================================
 *  ResultsScreen.java  -  draws screen 6 RESULTS: course clear, the ranking, the castle, the flag and the fireworks.
 *  Stage.paintComponent calls ResultsScreen.paintResults(...) when this screen is on.
 *  (Only drawing: the buttons and the messages are in QuizClient.)
 * ===================================================================== */

import java.awt.*;
import java.util.*;

class ResultsScreen {
	//---- 6 RESULTS: course clear ----
	static void paintResults(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		ClientArt.background(g2, "results");
		ClientArt.clouds(g2, new double[][] {{560, 60, .7}});
		String[] st = game.stats;
		int win = st != null ? Integer.parseInt(st[0]) : 0;
		g2.setFont(ClientArt.title(20));
		ClientArt.shadowCentered(g2, "COURSE CLEAR!", 374, 60, Color.WHITE, 3);
		g2.setFont(ClientArt.body(28));
		ClientArt.shadowCentered(g2,
		        "THANK YOU " + QuizClient.GROUPS[win] + " GROUP! · SCORES SAVED TO THE DATABASE", 374, 96,
		        new Color(0xfcd8a8), 2);

		//Final ranking of the groups
		ClientArt.boxInside(g2, 40, 118, 660, 364, "FINAL RANKING");
		Integer[] order = {0, 1, 2, 3};
		Arrays.sort(order, new Comparator<Integer>() {
			public int compare(Integer a, Integer b) {
				return game.groupScore[b] - game.groupScore[a];
			}
		});
		g2.setFont(ClientArt.title(8));
		g2.setColor(ClientArt.BRICK);
		g2.drawString("#", 70, 176);
		g2.drawString("GROUP", 120, 176);
		g2.drawString("PLAYERS", 260, 176);
		g2.drawString("SCORE", 618, 176);
		g2.setColor(Color.BLACK);
		g2.fillRect(60, 186, 620, 3);
		Color[] medal = {new Color(0xf8b800), new Color(0xd4d4d4), new Color(0xe0a070), new Color(0xfcfcfc)};
		for (int n = 0; n < 4; n++) {
			int gr = order[n];
			int y = 190 + n * 44;
			if (n == 0) {
				g2.setColor(new Color(0xfcd8a8));
				g2.fillRect(60, y, 620, 42);
			}
			ClientArt.dashedLine(g2, 60, y + 43, 620, false);
			g2.setColor(Color.BLACK);
			g2.fillRect(68, y + 7, 28, 28);
			g2.setColor(medal[n]);
			g2.fillRect(71, y + 10, 22, 22);
			g2.setFont(ClientArt.title(11));
			g2.setColor(Color.BLACK);
			ClientArt.centered(g2, String.valueOf(n + 1), 82, y + 28);
			ClientArt.chip(g2, 120, y + 14, QuizClient.GROUP_COLORS[gr]);
			g2.setFont(ClientArt.plex(17, true));
			g2.setColor(Color.BLACK);
			g2.drawString(QuizClient.GROUPS[gr], 144, y + 28);
			Vector<Player> m = game.membersOf(gr);
			for (int k = 0; k < Math.min(7, m.size()); k++)
				Sprites.draw(g2, m.get(k), 258 + k * 34, y + 6, 1.9);
			g2.setFont(ClientArt.title(13));
			g2.setColor(ClientArt.BRICK);
			String sc = String.format("%06d", Math.max(0, game.groupScore[gr]));
			g2.drawString(sc, 668 - g2.getFontMetrics().stringWidth(sc), y + 30);
		}
		g2.setColor(Color.BLACK);
		g2.fillRect(60, 372, 620, 3);
		ClientArt.dashedLine(g2, 370, 380, 92, true);
		g2.setFont(ClientArt.title(8));
		g2.setColor(ClientArt.BRICK);
		g2.drawString("MVP", 74, 396);
		g2.drawString("FASTEST BUZZ", 386, 396);
		if (st != null) {
			Player mvp = game.find(st[4]);
			Player fast = game.find(st[6]);
			if (mvp != null)
				Sprites.draw(g2, mvp, 74, 404, 1.9);
			if (fast != null)
				Sprites.draw(g2, fast, 386, 404, 1.9);
			g2.setFont(ClientArt.title(10));
			g2.setColor(Color.BLACK);
			g2.drawString(st[4].toUpperCase(), 112, 428);
			g2.drawString(st[6].length() > 0 ? st[6].toUpperCase() : "NOBODY", 424, 428);
			g2.setFont(ClientArt.plex(14, false));
			g2.setColor(new Color(0x5a5a5a));
			g2.drawString(st[5] + " right answer" + (st[5].equals("1") ? "" : "s"), 74, 462);
			g2.drawString(st[7].equals("-") ? "-" : st[7] + " s", 386, 462);
		}

		//What was saved
		ClientArt.boxInside(g2, 40, 504, 660, 124, "THIS GAME · SAVED TO THE DATABASE");
		int played = st != null && st.length > 9 ? Integer.parseInt(st[9]) : 25;
		String[][] sets = {
		        {"QUESTIONS", String.valueOf(played), played == 25 ? "all blocks used" : "ended early"},
		        {"CORRECT", st == null ? "0" : st[1],
		                st == null ? "" : (played - Integer.parseInt(st[1])) + " missed"},
		        {"STEALS", st == null ? "0" : st[2], "after a miss"},
		        {"SCORES", "COMMIT ✓", (st == null ? "0" : st[3]) + " rows"}};
		Color[] colors = {Color.BLACK, ClientArt.GREEN, ClientArt.BRICK, ClientArt.GREEN};
		for (int i = 0; i < 4; i++) {
			int x = 64 + i * 160;
			if (i > 0)
				ClientArt.dashedLine(g2, x - 14, 552, 66, true);
			g2.setFont(ClientArt.title(8));
			g2.setColor(ClientArt.BRICK);
			g2.drawString(sets[i][0], x, 567);
			g2.setFont(i == 3 ? ClientArt.plex(15, true) : ClientArt.plex(24, false));
			g2.setColor(colors[i]);
			g2.drawString(sets[i][1], x, 591);
			g2.setFont(ClientArt.plex(14, false));
			g2.setColor(new Color(0x5a5a5a));
			g2.drawString(sets[i][2], x, 614);
		}

		//Flag pole, castle, the team walking in, the flag rising, fireworks
		long t = now - game.resultsStart;
		ClientArt.flagpole(g2, 880, 216);
		int walkEnd = 220 * 3 + 1600 + 1500;
		double rise = Math.max(0, Math.min(1, (t - walkEnd) / 900.0));
		ClientArt.bigCastle(g2, 960, QuizClient.GROUP_COLORS[win], rise);
		for (Mover w : game.walkers)
			if (!w.gone)
				Sprites.draw(g2, w.who, (int) w.x, (int) w.y - w.bob(now), 3);
		int shown = 0;
		int[][] spots = {{1000, 150}, {1150, 210}, {930, 260}, {1100, 130}, {1210, 300}, {980, 330},
		        {1060, 230}, {1180, 120}, {900, 180}, {1120, 300}, {1000, 260}, {1220, 180}};
		Color[] fwc = {QuizClient.GROUP_COLORS[win], ClientArt.BLOCK, new Color(0x80d010),
		        new Color(0x5cc8fc), Color.WHITE, ClientArt.PINK};
		for (int k = 0; k < game.fireworks; k++) {
			long ft = t - walkEnd - 900 - k * 550;
			if (ft >= 0) {
				shown++;
				//each firework keeps going off again, like in the mock-up
				ClientArt.firework(g2, spots[k][0], spots[k][1], fwc[k % 6], ft % 2400);
			}
		}
		ClientArt.note(g2, "ONE FIREWORK PER\nCORRECT ANSWER ×" + shown, 720, 136);
		stage.prof(g2, 1188, true, "“BRAVO, " + QuizClient.GROUPS[win] + "!”", true);
	}
}
