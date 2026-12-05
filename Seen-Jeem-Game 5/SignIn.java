/* =====================================================================
 *  SignIn.java  -  the sign-in pop-up: name, server IP (or FIND), country.
 *  A modal JDialog: connect() waits until CONNECT is pressed.
 * ===================================================================== */

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

class SignIn extends JDialog implements ActionListener {
	JTextField nameField, serverField;
	JComboBox<String> countryBox;
	private JLabel errorLabel;
	private JButton connectButton, findButton;
	static final int X = 387, Y = 214; //Where the pop-up sits on the title screen
	static final String[] COUNTRIES = {
	        "KW  Kuwait", "SA  Saudi Arabia", "EG  Egypt", "LB  Lebanon", "TN  Tunisia", "--  Other"};

	public SignIn(QuizClient frame) {
		super(frame, "Sign in", true); //true = modal: waits for CONNECT
		setUndecorated(true);
		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		//No extra box around the panel: the corners show the world behind it
		getRootPane().putClientProperty("Window.shadow", Boolean.FALSE); //Mac: no window shadow
		JPanel panel = new ClientArt.Panel("PLAYER SIGN IN") {
			protected void paintComponent(Graphics g) {
				//Paint the title screen that is behind the pop-up, so the corners
				//around the white panel look see-through (no blue box)
				Graphics2D g2 = (Graphics2D) g.create();
				g2.translate(-X, -Y);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			((QuizClient) getOwner()).stage.paintSignIn(g2, System.currentTimeMillis());
				g2.dispose();
				super.paintComponent(g);
			}
		};
		panel.setPreferredSize(new Dimension(506, 312));
		setContentPane(panel);

		String[] names = {"NAME", "SERVER IP", "COUNTRY"};
		int[] labelY = {62, 120, 178};
		for (int i = 0; i < 3; i++) {
			JLabel l = new JLabel(names[i]);
			l.setFont(ClientArt.title(i == 1 ? 9 : 11));
			l.setBounds(26, labelY[i], 124, 40);
			panel.add(l);
		}
		nameField = new JTextField();
		// the grey hint is written inside the field while it is empty
		serverField = new JTextField() {
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (getText().length() == 0) {
					Graphics2D g2 = (Graphics2D) g;
					g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
							RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setFont(ClientArt.plex(13, false));
					g2.setColor(new Color(0x9a9a9a));
					g2.drawString("leave empty if this laptop", 12, 27);
				}
			}
		};
		nameField.setBounds(150, 60, 330, 44);
		serverField.setBounds(150, 118, 236, 44);
		findButton = new ClientArt.Button("FIND", ClientArt.BLUE, false);
		findButton.setToolTipText("Look for the server on this Wi-Fi (UDP broadcast)");
		findButton.setBounds(394, 118, 86, 44);
		findButton.addActionListener(this);
		panel.add(findButton);
		for (JTextField f : new JTextField[] {nameField, serverField}) {
			f.setFont(ClientArt.plex(20, false));
			f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.BLACK, 3),
			        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
			f.addActionListener(this);
			panel.add(f);
		}
		countryBox = new JComboBox<String>(COUNTRIES);
		countryBox.setFont(ClientArt.plex(18, false));
		countryBox.setBackground(Color.WHITE);
		countryBox.setBorder(BorderFactory.createLineBorder(Color.BLACK, 3));
		countryBox.setBounds(150, 176, 330, 44);
		countryBox.setRenderer(new DefaultListCellRenderer() {
			public Component getListCellRendererComponent(
			        JList<?> list, Object value, int index, boolean selected, boolean focus) {
				JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
				final String text = String.valueOf(value);
				l.setText(text.substring(4));
				l.setIcon(new Icon() {
					public void paintIcon(Component c, Graphics g, int x, int y) {
						Sprites.flag((Graphics2D) g, text.substring(0, 2), x, y, 2.2);
					}
					public int getIconWidth() {
						return 24;
					}
					public int getIconHeight() {
						return 14;
					}
				});
				l.setIconTextGap(10);
				l.setBackground(selected ? new Color(0xfcd8a8) : Color.WHITE);
				l.setForeground(Color.BLACK);
				return l;
			}
		});
		panel.add(countryBox);

		connectButton = new ClientArt.Button("CONNECT", ClientArt.BRICK, true);
		connectButton.setBounds(26, 240, 170, 44);
		connectButton.addActionListener(this);
		panel.add(connectButton);

		errorLabel = new JLabel(" ");
		errorLabel.setFont(ClientArt.plex(13, true));
		errorLabel.setForeground(ClientArt.PINK);
		errorLabel.setBounds(210, 240, 280, 44);
		panel.add(errorLabel);

		pack();
	}

	//Sits in the middle of the title screen, under the SEEN JEEM sign
	public void setVisible(boolean show) {
		if (show) {
			Point p = getOwner().isShowing() ? ((JFrame) getOwner()).getContentPane().getLocationOnScreen()
			                                 : new Point(0, 0);
			setLocation(p.x + X, p.y + Y);
		}
		super.setVisible(show);
	}

	String country() {
		return String.valueOf(countryBox.getSelectedItem()).substring(0, 2);
	}

	public void error(String text) {
		errorLabel.setText("<html>" + text + "</html>");
	}

	public void actionPerformed(ActionEvent event) {
		if (event.getSource() == findButton) {
			//Ask the Wi-Fi "where is the server?" on its own thread (it waits up to 2 s)
			findButton.setEnabled(false);
			error("Looking for the server...");
			new Thread() {
				public void run() {
					final String found = FindServer.find();
					SwingUtilities.invokeLater(new Runnable() {
						public void run() {
							findButton.setEnabled(true);
							if (found == null)
								error("No server found. Type its IP.");
							else {
								serverField.setText(found);
								error("<font color='#00a800'>"
								        + (found.length() == 0 ? "The server is on this laptop!"
								                               : "Found the server!")
								        + "</font>");
							}
						}
					});
				}
			}.start();
		} else if (event.getSource() == nameField)
			serverField.requestFocusInWindow();
		else
			setVisible(false); //Back to connect() in QuizClient
	}
}
