/* =====================================================================
 *  CharacterScreen.java  -  draws screen 2 CHARACTER: pick your hero (the team, LONG/SHORT, the Mario crew) and colours.
 *  Stage.paintComponent calls CharacterScreen.paintCharacter(...) when this screen is on.
 *  (Only drawing: the buttons and the messages are in QuizClient.)
 * ===================================================================== */

import java.awt.*;
import javax.swing.*;

class CharacterScreen {
	//---- 2 CHARACTER: tiles, preview, colours ----
	static void paintCharacter(Stage stage, Graphics2D g2, long now) {
		QuizClient game = stage.game;
		ClientArt.background(g2, "signin");
		ClientArt.clouds(g2, new double[][] {{60, 40, .9}, {1010, 90, .8}, {600, 30, .6}});
		ClientArt.box(g2, 30, 44, 850, 386, "CHOOSE YOUR CHARACTER");
		g2.setFont(ClientArt.title(8));
		g2.setColor(new Color(0x6a6a6a));
		g2.drawString("MAKE YOUR OWN", 56, 100);
		g2.drawString("THE TEAM", 277, 100);
		g2.drawString("THE MARIO CREW", 56, 268);
		Player p = game.me;

		//Preview
		ClientArt.box(g2, 910, 44, 340, 480, "PREVIEW");
		g2.setColor(Color.BLACK);
		g2.fillRect(928, 88, 304, 176);
		g2.setColor(Color.decode("#" + p.back));
		g2.fillRect(931, 91, 298, 170);
		g2.setColor(new Color(255, 255, 255, 46));
		g2.setStroke(new BasicStroke(4));
		g2.drawRect(933, 93, 294, 166);
		g2.setStroke(new BasicStroke(1));
		int hop = 0;
		for (Effect e : game.effects)
			if (e.kind == Effect.HOP)
				hop = (int) (Math.sin(Math.min(1, (now - e.start) / 450.0) * Math.PI) * 40);
		int keep = p.group;
		if (p.group < 0)
			p.group = -2; //White shirt until you join a group
		Sprites.draw(g2, p, 1080 - 56, 140 - hop, 7);
		p.group = keep;
		g2.setFont(ClientArt.title(13));
		g2.setColor(Color.BLACK);
		String name = p.name.toUpperCase();
		int w = g2.getFontMetrics().stringWidth(name);
		Sprites.flag(g2, p.country, 1080 - w / 2 - 34, 274, 2);
		g2.drawString(name, 1080 - w / 2 + 8, 290);
		g2.setFont(ClientArt.plex(15, false));
		g2.setColor(new Color(0x6a6a6a));
		ClientArt.centered(g2, "connected to " + game.serverName, 1080, 314);
		boolean team = !Sprites.canColour(p.kind);
		String[] labels = {"SKIN", "HAIR", "SHIRT", "BACK"};
		g2.setFont(ClientArt.title(8));
		for (int r = 0; r < 4; r++) {
			g2.setColor(team && r < 3 ? new Color(0xb0b0b0) : Color.BLACK);
			g2.drawString(labels[r], 928, 348 + r * 32);
		}
		stage.prof(g2, 130, true, "“PICK YOUR CHARACTER, THEN JOIN!”", false);
	}
}
