/* =====================================================================
 *  BoardScreen.java  -  draws screen 4 BOARD: the level of 25 blocks, the lifts, one runner per group racing to the flag.
 *  Stage.paintComponent calls BoardScreen.paintBoard(...) when this screen is on.
 *  (Only drawing: the buttons and the messages are in QuizClient.)
 * ===================================================================== */

import java.awt.*;
import java.util.*;
import javax.swing.*;

class BoardScreen {
	//---- 4 BOARD: the level with all the blocks ----
	static void paintBoard(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		ClientArt.background(g2, "board");
		ClientArt.clouds(g2, new double[][] {{876, 196, .45}});
		stage.hud(g2, -1);

		//Category names over the columns
		for (int c = 0; c < 5; c++) {
			int cx = Stage.colX(c) + 24;
			String name = game.categories[c] == null ? "" : game.categories[c];
			Sprites.icon(g2, Sprites.iconFor(name), cx - 12, 58, 2);
			g2.setFont(ClientArt.title(8));
			Vector<String> lines = ClientArt.wrap(g2, name, 172);
			for (int i = 0; i < Math.min(2, lines.size()); i++)
				ClientArt.shadowCentered(g2, lines.get(i), cx, 96 + i * 13, Color.WHITE, 2);
		}

		//Rails and lifts
		for (int c = 0; c < 5; c++) {
			ClientArt.rail(g2, Stage.liftX(c) + 23, Stage.ROWTOP[3] - 24, Stage.GY);
			ClientArt.lift(g2, (int) game.lifts[c].x, (int) game.lifts[c].y);
		}

		//The race: one runner per group walks toward the flag as the group scores
		int n = 0;
		for (int gr = 0; gr < 4; gr++) {
			Mover m = game.runners[gr];
			if (m == null || m.who == null)
				continue;
			if (!game.busy || m.walking || m.y < Stage.GY - 48) {
			}
			Sprites.draw(g2, m.who, (int) m.x, (int) m.y - m.bob(now), 3);
			n++;
		}

		ClientArt.flagpole(g2, 1126, 300);
		ClientArt.note(g2, "RACE TO\nTHE FLAG", 1086, 244);
		ClientArt.smallCastle(g2, 1150);
		ClientArt.note(g2, "RESULTS", 1166, Stage.GY - 206);
		ClientArt.note(g2, "WARP v\nHOW TO\nPLAY", 24, 500);

		//Dotted path from the runner to the block under the mouse
		if (game.pathCol[0] >= 0 && !game.busy && game.me.group == game.turnGroup
		        && game.runners[game.turnGroup] != null)
			paintPath(stage, g2, game.runners[game.turnGroup], game.pathCol[0], game.pathCol[1]);

		String tag;
		Color tc = game.turnGroup >= 0 ? QuizClient.GROUP_COLORS[game.turnGroup] : Color.BLACK;
		if (game.busy && game.status.contains(" HIT "))
			tag = game.status;
		else if (game.turnGroup < 0)
			tag = "WAITING FOR THE NEXT TURN...";
		else if (game.myName.equals(game.pickerName))
			tag = "YOUR TURN · " + game.myName.toUpperCase() + " PICKS A BLOCK";
		else if (game.turnGroup == game.me.group)
			tag = "YOUR TURN · " + game.pickerName.toUpperCase() + " PICKS A BLOCK";
		else
			tag = QuizClient.GROUPS[game.turnGroup] + "'S TURN · " + game.pickerName.toUpperCase()
			        + " IS PICKING";
		stage.bottomBar(g2, tag, tc);
	}

	//The route of the walk, as white dots, ending with a small square
	static void paintPath(Stage stage, Graphics2D g2, Mover me, int c, int r) {
		QuizClient game = stage.game;
		int xt = Stage.colX(c) + 24;
		Vector<int[]> pts = new Vector<int[]>();
		pts.add(new int[] {(int) me.x + 24, Stage.GY - 24});
		if (r == 0) {
			pts.add(new int[] {xt, Stage.GY - 24});
			pts.add(new int[] {xt, Stage.ROWTOP[0] + 72});
		} else {
			int lx = Stage.liftX(c) + 24;
			pts.add(new int[] {lx, Stage.GY - 24});
			pts.add(new int[] {lx, Stage.surface(r) - 24});
			pts.add(new int[] {xt, Stage.surface(r) - 24});
			pts.add(new int[] {xt, Stage.ROWTOP[r] + 72});
		}
		g2.setColor(Color.WHITE);
		g2.setStroke(
		        new BasicStroke(4, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {4, 8}, 0));
		for (int i = 1; i < pts.size(); i++)
			g2.drawLine(pts.get(i - 1)[0], pts.get(i - 1)[1], pts.get(i)[0], pts.get(i)[1]);
		g2.setStroke(new BasicStroke(1));
		int[] e = pts.lastElement();
		g2.setColor(Color.BLACK);
		g2.fillRect(e[0] - 7, e[1] - 7, 14, 14);
		g2.setColor(ClientArt.BLOCK);
		g2.fillRect(e[0] - 5, e[1] - 5, 10, 10);
	}

	//Score tags over the runners (on top of the blocks, so they are always readable).
	//Neighbours alternate between two heights so they never overlap.
	static void paintRunnerTags(Stage stage, Graphics2D g2) {
		QuizClient game = stage.game;
		if (game.busy)
			return;
		for (int gr = 0; gr < 4; gr++) {
			Mover m = game.runners[gr];
			if (m == null || m.who == null)
				continue;
			int rank = 0;
			for (Mover o : game.runners)
				if (o != null && o != m && o.x < m.x)
					rank++;
			ClientArt.tag(g2, QuizClient.GROUPS[gr] + " " + game.groupScore[gr], (int) m.x - 10,
			        Stage.GY - 48 - (rank % 2 == 1 ? 60 : 32), QuizClient.GROUP_COLORS[gr], 12);
		}
	}

	//The newest chat message, in one bubble over the speaker's group runner
	static void paintChatBubble(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		String name = null;
		long newest = 0;
		for (String n : game.bubbleTime.keySet()) {
			long t = game.bubbleTime.get(n);
			if (now - t < 3500 && t > newest) {
				newest = t;
				name = n;
			}
		}
		if (name == null)
			return;
		Player p = game.find(name);
		Mover m = p != null && p.group >= 0 ? game.runners[p.group] : null;
		int x = m != null ? (int) m.x - 6 : 300;
		String text = name.toUpperCase() + ": " + game.bubbleText.get(name);
		if (text.length() > 44)
			text = text.substring(0, 43) + "…";
		g2.setFont(ClientArt.body(20));
		int w = g2.getFontMetrics().stringWidth(text) + 24;
		ClientArt.bubbleAt(g2, text, Math.max(8, Math.min(1270 - w, x)), Stage.GY - 142);
	}
}
