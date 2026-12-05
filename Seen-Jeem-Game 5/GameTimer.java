/* =====================================================================
 *  GameTimer.java  -  waits, then tells QuizGame (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  A small thread: it sleeps, then calls QuizGame.afterDelay(step, ticket).
 *  The steps: QUESTION (after the walk), OPEN (open the buzzers),
 *  CHECK (after the walk to A/B/C/D), TIMEUP, TURN, END.
 *  The ticket says which timer this is: if a newer timer started in the
 *  meantime, QuizGame ignores this one.
 * ===================================================================== */

class GameTimer extends Thread {
	private String step;
	private int milliseconds;
	private int ticket;

	public GameTimer(String step, int milliseconds, int ticket) {
		this.step = step;
		this.milliseconds = milliseconds;
		this.ticket = ticket;
	}

	public void run() {
		try {
			Thread.sleep(milliseconds);
		} catch (InterruptedException intEx) {
			// woken early: go on
		}
		QuizGame.afterDelay(step, ticket);
	}
}
