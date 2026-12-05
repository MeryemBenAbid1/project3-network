/* =====================================================================
 *  ChatBox.java  -  the chat: MY GROUP and EVERYONE tabs, the messages (coloured like our
 *  XP chat: "Name says:" then the text), a field and SEND.
 * ===================================================================== */

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;

class ChatBox extends ClientArt.Panel implements ActionListener {
	int tab = 1; //0 = my group, 1 = everyone
	JTextField field;
	private JButton groupTab, allTab, sendButton, closeButton, photoButton;
	private QuizClient game;

	ChatBox(QuizClient game, boolean popUp) {
		super("CHAT");
		this.game = game;
		groupTab = new ClientArt.TabButton("MY GROUP");
		allTab = new ClientArt.TabButton("EVERYONE");
		field = new JTextField();
		field.setFont(ClientArt.plex(15, false));
		field.setBorder(BorderFactory.createCompoundBorder(
		        BorderFactory.createLineBorder(Color.BLACK, 3), BorderFactory.createEmptyBorder(0, 6, 0, 6)));
		sendButton = new ClientArt.SmallButton("SEND");
		photoButton = new ClientArt.SmallButton("PIC"); //EXTRA: send a photo
		photoButton.setToolTipText("Send a photo to everyone.  Tip: @name text = private message");
		field.setToolTipText("@name text = a private message");
		for (JComponent c : new JComponent[] {groupTab, allTab, field, sendButton, photoButton})
			add(c);
		photoButton.addActionListener(this);
		groupTab.addActionListener(this);
		allTab.addActionListener(this);
		sendButton.addActionListener(this);
		field.addActionListener(this);
		if (popUp) {
			closeButton = new ClientArt.Button("X", ClientArt.PINK, false);
			closeButton.addActionListener(this);
			add(closeButton);
		}
	}

	public void setBounds(int x, int y, int w, int h) {
		super.setBounds(x, y, w, h);
		groupTab.setBounds(14, 54, (w - 28) / 2, 30);
		allTab.setBounds(14 + (w - 28) / 2 - 3, 54, (w - 28) / 2 + 3, 30);
		field.setBounds(14, h - 50, w - 150, 34);
		photoButton.setBounds(w - 130, h - 50, 52, 34);
		sendButton.setBounds(w - 72, h - 50, 58, 34);
		if (closeButton != null)
			closeButton.setBounds(w - 46, 24, 34, 28);
	}

	public void actionPerformed(ActionEvent e) {
		Sounds.play(Sounds.CLICK);
		if (e.getSource() == photoButton) {
			game.sendPhoto();
			return;
		}
		if (e.getSource() == groupTab)
			tab = 0;
		else if (e.getSource() == allTab)
			tab = 1;
		else if (e.getSource() == closeButton)
			setVisible(false);
		else {
			game.sendChat(field.getText(), tab == 0);
			field.setText("");
		}
		repaint();
	}

	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		((ClientArt.TabButton) groupTab).on = tab == 0;
		((ClientArt.TabButton) allTab).on = tab == 1;
		g2.setColor(Color.BLACK);
		g2.fillRect(14, 84, getWidth() - 28, 3);

		//Newest at the bottom, older ones above, until the space is full
		Vector<String[]> list = tab == 0 ? game.chatGroup : game.chatAll;
		g2.setFont(ClientArt.plex(15, false));
		FontMetrics fm = g2.getFontMetrics();
		int y = getHeight() - 64;
		int top = 100;
		if (tab == 0 && game.me.group < 0) {
			g2.setColor(new Color(0x6a6a6a));
			g2.drawString("Join a group to talk to it.", 14, top + 10);
		}
		for (int i = list.size() - 1; i >= 0 && y > top; i--) {
			String[] m = list.get(i);
			int gr = Integer.parseInt(m[2]);
			boolean server = m[0].equals("Server");

			//Like our XP chat: "Name says:" in colour, the text on the next line.
			//Server lines are one coloured line (green = joined, pink = left, orange = game news).
			Vector<String> lines = ClientArt.wrap(g2, m[1], getWidth() - (server ? 44 : 46));
			int h = lines.size() * 18 + (server ? 6 : 24);
			Image photo = null; //EXTRA: a photo line shows the picture under the name
			int pw = 0, ph = 0;
			if (m.length > 3) {
				photo = game.photos.get(Integer.parseInt(m[3]));
				ph = 96;
				pw = photo.getWidth(null) * ph / photo.getHeight(null);
				if (pw > getWidth() - 50) {
					pw = getWidth() - 50;
					ph = photo.getHeight(null) * pw / photo.getWidth(null);
				}
				h += ph + 6;
			}
			if (y - h < top)
				break;
			int ly = y - h + 16;
			if (server) {
				Color c = serverColor(m[1]);
				boolean big = c == ClientArt.BRICK;
				g2.setFont(ClientArt.plex(15, big));
				ClientArt.coin(g2, 21, ly - 13, 0, 8, 14);
				for (String line : lines) {
					g2.setColor(c);
					g2.drawString(line, 34, ly);
					ly += 18;
				}
				g2.setFont(ClientArt.plex(15, false));
			} else if (gr == -2) {
				//EXTRA: a private message (purple): "Omar to you:" / "You to Nour:"
				String[] fromTo = m[0].split(">");
				String from = fromTo[0].equals(game.myName) ? "You" : fromTo[0];
				String to = fromTo.length > 1 && !fromTo[1].equals(game.myName) ? fromTo[1] : "you";
				Color c = new Color(0x8a2be2);
				ClientArt.chip(g2, 14, ly - 12, c, 12);
				g2.setFont(ClientArt.plex(15, true));
				g2.setColor(c);
				g2.drawString(from + " to " + to + " (private):", 32, ly);
				g2.setFont(ClientArt.plex(15, false));
				ly += 18;
				for (String line : lines) {
					g2.drawString(line, 32, ly);
					ly += 18;
				}
			} else {
				Color c = gr >= 0 ? ClientArt.darkGroup(gr) : new Color(0x6a4fc6);
				ClientArt.chip(g2, 14, ly - 12, gr >= 0 ? QuizClient.GROUP_COLORS[gr] : c, 12);
				g2.setFont(ClientArt.plex(15, true));
				g2.setColor(c);
				g2.drawString((m[0].equals(game.myName) ? "You" : m[0]) + " says:", 32, ly);
				g2.setFont(ClientArt.plex(15, false));
				g2.setColor(Color.BLACK);
				ly += 18;
				for (String line : lines) {
					g2.drawString(line, 32, ly);
					ly += 18;
				}
				if (photo != null) {
					g2.drawImage(photo, 32, ly - 10, pw, ph, null);
					g2.setColor(Color.BLACK);
					g2.drawRect(32, ly - 10, pw, ph);
				}
			}
			y -= h;
		}
	}

	//The colour of a server line, from what it says
	static Color serverColor(String text) {
		if (text.contains("has joined") || text.contains(" joined "))
			return ClientArt.GREEN;
		if (text.contains("has left") || text.contains("removed") || text.contains("lost")
		        || text.startsWith("No "))
			return ClientArt.PINK;
		if (text.contains("started") || text.contains("best") || text.contains("used")
		        || text.contains("ended") || text.contains("turn"))
			return ClientArt.BRICK;
		return new Color(0x7a7a7a);
	}
}
