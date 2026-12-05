/* =====================================================================
 *  Effect.java  -  a short animation: a coin popping out, a coin flying to the score, a hop.
 * ===================================================================== */

class Effect {
	static final int COIN = 0, FLY = 1, HOP = 2;
	int kind, x, y, tx, ty, group, delay;
	String text;
	long start = System.currentTimeMillis();
	boolean arrived = false;

	Effect(int kind, int x, int y, String text) {
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.text = text;
	}

	int life() {
		return kind == COIN ? 1300 : kind == FLY ? 700 : 450;
	}
}
