/* =====================================================================
 *  Pinger.java  -  measures every player's ping (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  Every 3 seconds the server sends PING:<time now> to every player.
 *  The player sends the same number back (PONG:<time>), and the
 *  ClientHandler works out:  ping = time now - the time in the message.
 *  This is the round trip time (RTT) of our TCP connection, in ms.
 *  The server window shows it next to each player.
 * ===================================================================== */

class Pinger extends Thread {
	public void run() {
		while (true) {
			try {
				Thread.sleep(3000);
			} catch (InterruptedException intEx) {
				return;
			}
			QuizServer.broadcast("PING:" + System.currentTimeMillis());
			QuizServer.window.refresh();
		}
	}
}
