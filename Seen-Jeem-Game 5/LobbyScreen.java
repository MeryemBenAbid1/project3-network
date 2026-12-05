/* =====================================================================
 *  LobbyScreen.java  -  draws screen 3 LOBBY: hit a ? block to join a group; ONLINE box; THIS GAME box.
 *  Stage.paintComponent calls LobbyScreen.paintLobby(...) when this screen is on.
 *  (Only drawing: the buttons and the messages are in QuizClient.)
 * ===================================================================== */

import java.awt.*;
import java.util.*;
import javax.swing.*;

class LobbyScreen {
	//---- 3 LOBBY: hit a block to join a group ----
	static void paintLobby(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		ClientArt.background(g2, "lobby");
		ClientArt.clouds(g2, new double[][] {{120, 60, .6}, {700, 40, .7}});
		g2.setFont(ClientArt.title(15));
		ClientArt.shadowCentered(g2, "HIT A BLOCK TO JOIN A GROUP", 484, 46, Color.WHITE, 2);
		g2.setFont(ClientArt.body(24));
		ClientArt.shadowCentered(g2, "Pick RED, GREEN, BLUE or YELLOW. Any number of players per group.", 484,
		        78, new Color(0xfcd8a8), 2);

		for (int gr = 0; gr < 4; gr++) {
			int x = 24 + gr * 232;
			ClientArt.tagCentered(
			        g2, QuizClient.GROUPS[gr] + " GROUP", x + 114, 112, QuizClient.GROUP_COLORS[gr]);
			Vector<Player> m = game.membersOf(gr);
			g2.setFont(ClientArt.body(22));
			ClientArt.shadowCentered(g2,
			        m.size() + " PLAYER" + (m.size() == 1 ? "" : "S")
			                + (m.size() > 8 ? " · +" + (m.size() - 8) + " MORE" : ""),
			        x + 114, 246, Color.WHITE, 2);
			ClientArt.ledge(g2, x + 18, Stage.GY - 192, 192);
			for (int k = 0; k < Math.min(8, m.size()); k++) {
				Player p = m.get(k);
				int cx = x + 18 + (k % 4) * 48;
				int top = k < 4 ? Stage.GY - 48 : Stage.GY - 192 - 48;
				int drawTop = top;
				if (p == game.me && now - game.joinTime < 700) {
					//Just joined: jump out of the block and land here
					double t = (now - game.joinTime) / 700.0;
					drawTop = (int) (160 + (top - 160) * t * t);
				}
				Sprites.draw(g2, p, cx, drawTop, 3);
				String n = p.name.toUpperCase();
				if (n.length() > 9)
					n = n.substring(0, 9);
				g2.setFont(ClientArt.body(n.length() > 6 ? 14 : 17));
				int tw = Math.max(52, g2.getFontMetrics().stringWidth(n) + 6);
				g2.setColor(p == game.me ? ClientArt.BLOCK : Color.BLACK);
				g2.fillRect(cx + 24 - tw / 2, top + 52, tw, 18);
				g2.setColor(p == game.me ? Color.BLACK : Color.WHITE);
				ClientArt.centered(g2, n, cx + 24, top + 66);
				Sprites.flag(g2, p.country, cx + 17, drawTop - 14, 1.4);
			}
		}

		//THIS GAME: what the host set up
		ClientArt.box(g2, 40, 270, 888, 180, "THIS GAME · FROM THE DATABASE");
		int[] sx = {58, 226, 392, 556, 706};
		String[] heads = {"BOARD", "TIME", "GOAL", "ITEMS", ""};
		for (int i = 0; i < 5; i++) {
			if (i > 0)
				ClientArt.dashedLine(g2, sx[i] - 14, 304, 120, true);
			g2.setFont(ClientArt.title(8));
			g2.setColor(ClientArt.BRICK);
			g2.drawString(heads[i], sx[i], 318);
		}
		for (int i = 0; i < 3; i++)
			ClientArt.miniBlock(g2, sx[0] + i * 38, 330, String.valueOf((i + 1) * 200));
		for (int i = 0; i < 8; i++)
			ClientArt.timeSegment(g2, sx[1] + i * 17, 330, 12, 20, true);
		g2.setColor(new Color(0x80d010));
		g2.fillRect(sx[2], 326, 5, 30);
		g2.setColor(Color.BLACK);
		g2.drawRect(sx[2], 326, 5, 30);
		g2.setColor(Color.WHITE);
		g2.fillRect(sx[2] + 6, 326, 18, 13);
		g2.setColor(Color.BLACK);
		g2.drawRect(sx[2] + 6, 326, 18, 13);
		g2.setFont(ClientArt.title(11));
		g2.drawString("TOP", sx[2] + 32, 346);
		Sprites.item(g2, "dbl", sx[3], 326, 2);
		Sprites.item(g2, "skip", sx[3] + 36, 326, 2);
		Sprites.item(g2, "hint", sx[3] + 72, 326, 2);
		g2.setFont(ClientArt.plex(13, false));
		g2.setColor(new Color(0x5a5a5a));
		ClientArt.lines(g2, "5 categories × 5\n= 25 blocks\n200 to 1000 points\nfrom jeppdb", sx[0], 378, 17);
		ClientArt.lines(g2, "20 s to buzz\n15 s to answer\n10 s to steal", sx[1], 378, 17);
		ClientArt.lines(
		        g2, "right = +points\nwrong = -points\nbest group when\nall 25 are used", sx[2], 378, 17);
		ClientArt.lines(g2, "one each per\ngroup: x2, skip,\nhint", sx[3], 378, 17);
		ClientArt.sprite(g2, Sprites.PROF, Sprites.PROF_COLORS, sx[4], 322, 2.2);
		g2.setFont(ClientArt.title(8));
		g2.setColor(ClientArt.BRICK);
		g2.drawString("HOST", sx[4] + 92, 340);
		g2.setFont(ClientArt.title(9));
		g2.setColor(Color.BLACK);
		g2.drawString("DR. AWAD", sx[4] + 92, 360);
		Sprites.flag(g2, "LB", sx[4] + 166, 350, 1.6);
		g2.setFont(ClientArt.plex(12, false));
		g2.setColor(new Color(0x5a5a5a));
		ClientArt.lines(g2, "watches the\nserver and\ncheers for you", sx[4] + 92, 382, 16);

		//ONLINE: the 4 groups and their players
		ClientArt.box(g2, 968, 60, 296, 262,
		        "ONLINE · " + game.players.size() + " PLAYER" + (game.players.size() == 1 ? "" : "S"));
		for (int gr = 0; gr < 4; gr++)
			groupRow(stage, g2, gr, 984, 104 + gr * 34, false);
		g2.setFont(ClientArt.plex(15, false));
		g2.setColor(new Color(0x6a6a6a));
		g2.drawString(game.gameRunning ? "A game is running..." : "Host: DR. AWAD", 984, 256);
	}

	//One line of the ONLINE box: colour, name, small heroes, count or score
	static void groupRow(Stage stage, Graphics2D g2, int gr, int x, int y, boolean showScore) {
		QuizClient game = stage.game;
		if (game.turnGroup == gr && showScore) {
			g2.setColor(new Color(0xfcd8a8));
			g2.fillRect(x - 14, y - 22, 290, 32);
		}
		ClientArt.chip(g2, x, y - 14, QuizClient.GROUP_COLORS[gr]);
		g2.setFont(ClientArt.plex(15, false));
		g2.setColor(Color.BLACK);
		g2.drawString(QuizClient.GROUPS[gr], x + 24, y);
		Vector<Player> m = game.membersOf(gr);
		for (int k = 0; k < Math.min(5, m.size()); k++)
			Sprites.draw(g2, m.get(k), x + 98 + k * 21, y - 20, 1.25);
		if (m.size() > 5) {
			g2.setColor(new Color(0xaaaaaa));
			g2.drawString("+" + (m.size() - 5), x + 205, y);
		}
		g2.setColor(ClientArt.BRICK);
		String n = String.valueOf(showScore ? game.groupScore[gr] : m.size());
		g2.drawString(n, x + 262 - g2.getFontMetrics().stringWidth(n), y);
	}
}
