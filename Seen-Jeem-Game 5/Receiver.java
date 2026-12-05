/* =====================================================================
 *  Receiver.java  -  the thread that reads the server's messages (one line at a time)
 *  and hands each one to QuizClient.handleMessage on the Swing thread.
 * ===================================================================== */

import java.util.*;
import javax.swing.*;

class Receiver extends Thread {
	private Scanner input;
	private QuizClient client;

	public Receiver(Scanner input, QuizClient client) {
		this.input = input;
		this.client = client;
	}

	public void run() {
		try {
			while (true) {
				final String message = input.nextLine();
				//Swing parts are changed only on the GUI thread
				SwingUtilities.invokeLater(new Runnable() {
					public void run() {
						client.handleMessage(message);
					}
				});
			}
		} catch (NoSuchElementException noSuchEx) {
			//The socket was closed: the server stopped
		}
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				client.connectionLost();
			}
		});
	}
}
