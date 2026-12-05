/* =====================================================================
 *  QuestionScreen.java  -  draws screen 5 QUESTION: the clue, the time bar, the buzzer order, the BUZZ block and A B C D.
 *  Stage.paintComponent calls QuestionScreen.paintQuestion(...) when this screen is on.
 *  (Only drawing: the buttons and the messages are in QuizClient.)
 * ===================================================================== */

import java.awt.*;
import java.util.*;

class QuestionScreen {
	//---- 5 QUESTION: buzz first, then hit the ? block with your answer ----
	static void paintQuestion(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		ClientArt.background(g2, "question");
		int left = game.timerEnds == 0 ? -1 : (int) Math.max(0, Math.ceil((game.timerEnds - now) / 1000.0));
		stage.hud(g2, left);

		//The question box
		String cat = game.categories[game.qCat];
		ClientArt.box(g2, 40, 74, 868, 338,
		        "QUESTION · " + cat + " · " + game.qValue + (game.qDouble ? " · ×2" : ""));
		ClientArt.block(g2, 68, 130, 84, String.valueOf(game.qValue), false, false, 0, now, 16);
		Sprites.icon(g2, Sprites.iconFor(cat), 172, 142, 2);
		g2.setFont(ClientArt.title(13));
		g2.setColor(Color.BLACK);
		g2.drawString(cat, 206, 164);
		Player pk = game.find(game.qPicker);
		g2.setFont(ClientArt.plex(13, true));
		g2.setColor(new Color(0x6a6a6a));
		g2.drawString("PICKED BY " + game.qPicker.toUpperCase()
		                + (pk != null && pk.group >= 0 ? " · " + QuizClient.GROUPS[pk.group] + " TEAM" : "")
		                + " · WORTH " + game.qValue + " POINTS",
		        172, 194);
		if (game.qDouble)
			ClientArt.chipx(g2, "DOUBLE", 760, 140);
		if (game.hint.length() > 0)
			ClientArt.hintTag(g2, game.hint, 520, 150);

		//The question types out, then the time bar and the answer strip
		g2.setFont(ClientArt.plex(22, true));
		g2.setColor(Color.BLACK);
		String shown = game.qText.substring(0, Math.min(game.typed, game.qText.length()));
		Vector<String> lines = ClientArt.wrap(g2, game.qText, 810);
		if (lines.size() > 3) {
			g2.setFont(ClientArt.plex(18, true));
			lines = ClientArt.wrap(g2, game.qText, 810);
		}
		int count = 0;
		for (int i = 0; i < lines.size() && i < 4; i++) {
			String line = lines.get(i);
			int take = Math.max(0, Math.min(line.length(), shown.length() - count));
			g2.drawString(line.substring(0, take), 68, 242 + i * (lines.size() > 3 ? 22 : 28));
			count += line.length() + 1;
		}
		g2.setFont(ClientArt.title(9));
		g2.drawString("TIME", 68, 344 - 8);
		int segs = left < 0 ? (game.answerShown.length() > 0 ? 0 : 20)
		                    : (int) Math.ceil(left * 20.0 / game.timerTotal);
		for (int i = 0; i < 20; i++)
			ClientArt.timeSegment(g2, 116 + i * 26, 318, 20, 22, i < segs);
		g2.setFont(ClientArt.title(13));
		g2.setColor(Color.BLACK);
		g2.drawString(left < 0 ? "--" : String.format("%02d", left), 646, 340);
		ClientArt.dashedBox(g2, 68, 350, 812, 44);
		g2.setFont(ClientArt.title(10));
		g2.setColor(Color.BLACK);
		if (game.answerShown.length() == 0 || game.rightChoice < 0)
			g2.drawString("ANSWER:  ?  ?  ?", 84, 378);
		else {
			String a = "ANSWER: "
			        + "ABCD".charAt(game.rightChoice) + " · " + game.answerShown.toUpperCase();
			while (g2.getFontMetrics().stringWidth(a) > 560)
				a = a.substring(0, a.length() - 2) + "…";
			g2.setColor(ClientArt.GREEN);
			g2.drawString(a, 84, 378);
		}
		g2.setFont(ClientArt.title(8));
		g2.setColor(game.ruleColor);
		String r = game.rule;
		while (g2.getFontMetrics().stringWidth(r) > 214 && r.length() > 3)
			r = r.substring(0, r.length() - 1);
		g2.drawString(r, 872 - g2.getFontMetrics().stringWidth(r), 377);

		//Buzzer order
		ClientArt.box(g2, 930, 74, 316, 338, "BUZZER ORDER");
		for (int i = 0; i < 4; i++) {
			int y = 118 + i * 52;
			String[] b = i < game.buzzList.size() ? game.buzzList.get(i) : null;
			boolean first = b != null && i == 0 && !b[2].equals("!") && b[0].equals(game.answering);
			if (first) {
				g2.setColor(Color.BLACK);
				g2.fillRect(933, y, 310, 52);
				g2.setColor(ClientArt.BLOCK);
				g2.fillRect(933, y + 3, 310, 46);
			} else
				ClientArt.dashedLine(g2, 933, y + 51, 310, false);
			g2.setFont(ClientArt.title(11));
			g2.setColor(Color.BLACK);
			g2.drawString(String.valueOf(i + 1), 948, y + 33);
			Player p = b == null ? null : game.find(b[0]);
			ClientArt.avatarBox(g2, p, 972, y + 7, 38);
			g2.setFont(ClientArt.title(10));
			if (b == null) {
				g2.setColor(new Color(0xaaaaaa));
				g2.drawString("...", 1024, y + 32);
				g2.setFont(ClientArt.plex(14, true));
				g2.setColor(Color.BLACK);
				g2.drawString("–", 1222, y + 32);
				continue;
			}
			boolean miss = b[2].equals("!");
			Color c = miss ? ClientArt.PINK : Color.BLACK;
			g2.setColor(c);
			String nm = b[0].toUpperCase();
			if (nm.length() > 8)
				nm = nm.substring(0, 8);
			g2.drawString(nm, 1024, y + 32);
			int nw = g2.getFontMetrics().stringWidth(nm);
			if (p != null && p.group >= 0)
				ClientArt.chip(g2, 1024 + nw + 6, y + 21, QuizClient.GROUP_COLORS[p.group], 10);
			g2.setFont(ClientArt.plex(14, true));
			g2.setColor(c);
			g2.drawString(b[1], 1234 - g2.getFontMetrics().stringWidth(b[1]), y + 32);
			if (miss) {
				g2.drawLine(1024, y + 27, 1024 + nw, y + 27);
				g2.drawLine(1234 - g2.getFontMetrics().stringWidth(b[1]), y + 27, 1234, y + 27);
			}
		}
		g2.setFont(ClientArt.title(8));
		g2.setColor(new Color(0x6a6a6a));
		g2.drawString("FASTEST BUZZ WINS. THE SERVER", 946, 346);
		g2.drawString("REMOVES HALF OF YOUR PING.", 946, 362);

		//The world: the professor, the ? block, the BUZZ block and me
		String turn = game.turnGroup >= 0 ? QuizClient.GROUPS[game.turnGroup] : "ALL";
		stage.prof(g2, 70, false, "“YALLA " + turn + ", 20 SECONDS!”", false);
		for (int i = 0; i < 4; i++)
			answerLabel(stage, g2, i);
		g2.setFont(ClientArt.title(13));
		ClientArt.shadowCentered(g2, "BUZZ!", Stage.BX + 32, Stage.AT - 60, Color.WHITE, 2);
		g2.setFont(ClientArt.body(20));
		ClientArt.shadowCentered(g2, "or press SPACE", Stage.BX + 32, Stage.AT - 22, Color.WHITE, 2);
		if (game.hero != null)
			Sprites.drawScaled(g2, game.hero.who != null ? game.hero.who : game.me, (int) game.hero.x,
			        (int) game.hero.y - game.hero.bob(now), 3, game.hero.scale(now));
		stage.bottomBar(g2, game.status,
		        game.turnGroup >= 0 && game.status.startsWith("YOU")
		                ? QuizClient.GROUP_COLORS[game.me.group < 0 ? 0 : game.me.group]
		                : Color.BLACK);
	}

	//The white box under an answer block with its text (1 or 2 lines)
	static void answerLabel(Stage stage, Graphics2D g2, int i) {
		QuizClient game = stage.game;
		String text = game.choices.length > i ? game.choices[i] : "";
		if (text.length() == 0)
			return;
		int cx = Stage.choiceX(i) + 32, y = Stage.AT + 74;
		g2.setFont(ClientArt.plex(18, true));
		Vector<String> lines = new Vector<String>();
		lines.add(text);
		if (g2.getFontMetrics().stringWidth(text) > 136) {
			g2.setFont(ClientArt.plex(14, true));
			lines = ClientArt.wrap(g2, text, 136);
		}
		int w = 0;
		for (String l : lines)
			w = Math.max(w, g2.getFontMetrics().stringWidth(l));
		w = Math.max(96, Math.min(150, w + 20));
		int h = lines.size() > 1 ? 50 : 38;
		boolean right = i == game.rightChoice, gone = game.crossed[i];
		g2.setColor(Color.BLACK);
		g2.fillRect(cx - w / 2, y, w, h);
		g2.setColor(right ? new Color(0xb8f818) : gone ? new Color(0xd0d0d0) : new Color(0xfcfcfc));
		g2.fillRect(cx - w / 2 + 3, y + 3, w - 6, h - 6);
		g2.setColor(gone && !right ? new Color(0x8a8a8a) : Color.BLACK);
		int ly = lines.size() > 1 ? y + 22 : y + 26;
		for (int k = 0; k < Math.min(2, lines.size()); k++) {
			String l = lines.get(k);
			ClientArt.centered(g2, l, cx, ly + k * 18);
			if (gone && !right) {
				int lw = g2.getFontMetrics().stringWidth(l);
				g2.drawLine(cx - lw / 2, ly + k * 18 - 5, cx + lw / 2, ly + k * 18 - 5);
			}
		}
	}
}
