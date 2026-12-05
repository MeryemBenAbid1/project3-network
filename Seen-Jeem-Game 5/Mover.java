/* =====================================================================
 *  Mover.java  -  something that moves on the screen (a hero or a lift). It follows a
 *  list of steps (walk here, ride up, jump), one after the other.
 * ===================================================================== */

import java.util.*;

class Mover {
	double x, y;
	Player who;
	boolean walking = false, vanish = false, gone = false;
	private long shrinkStart = 0;
	private LinkedList<double[]> steps = new LinkedList<double[]>(); //tx, ty, ms, walk, msPerPx
	private LinkedList<Runnable> after = new LinkedList<Runnable>(); //Run when a step ends
	private long stepStart = 0;
	private double fromX, fromY;

	Mover(double x, double y) {
		this.x = x;
		this.y = y;
	}

	void moveTo(double tx, double ty, int ms, boolean walk) {
		add(tx, ty, ms, walk, 0, null);
	}

	//Walk: the time depends on the distance
	void walkTo(double tx, double ty, double msPerPixel) {
		add(tx, ty, 0, true, msPerPixel, null);
	}

	//Jump up to hit a block, then land
	void jumpHit(double topY, double landY, Runnable onHit) {
		add(Double.NaN, topY, 170, false, 0, onHit);
		add(Double.NaN, landY, 220, false, 0, null);
	}

	void pause(int ms) {
		add(Double.NaN, Double.NaN, ms, false, 0, null);
	}

	//Run some code when the steps before it are done
	void then(Runnable code) {
		add(Double.NaN, Double.NaN, 0, false, 0, code);
	}

	private void add(double tx, double ty, int ms, boolean walk, double perPx, Runnable done) {
		steps.add(new double[] {tx, ty, ms, walk ? 1 : 0, perPx});
		after.add(done);
	}

	void clear() {
		steps.clear();
		after.clear();
		stepStart = 0;
	}

	boolean idle() {
		return steps.isEmpty();
	}

	void shrink() {
		shrinkStart = System.currentTimeMillis();
	}

	void grow() {
		shrinkStart = 0;
	}

	double scale(long now) {
		if (shrinkStart == 0)
			return 1;
		return 1 - .4 * Math.min(1, (now - shrinkStart) / 300.0);
	}

	//The little bounce of the legs while walking
	int bob(long now) {
		return walking && (now / 125) % 2 == 0 ? 3 : 0;
	}

	void update(long now) {
		walking = false;
		while (!steps.isEmpty()) {
			double[] s = steps.getFirst();
			if (stepStart == 0) {
				stepStart = now;
				fromX = x;
				fromY = y;
				if (Double.isNaN(s[0]))
					s[0] = x;
				if (Double.isNaN(s[1]))
					s[1] = y;
				if (s[4] > 0)
					s[2] = Math.abs(s[0] - x) * s[4];
			}
			double t = s[2] <= 0 ? 1 : (now - stepStart) / s[2];
			if (t >= 1) {
				x = s[0];
				y = s[1];
				steps.removeFirst();
				Runnable done = after.removeFirst();
				stepStart = 0;
				if (done != null)
					done.run();
				if (steps.isEmpty() && vanish)
					gone = true;
				continue;
			}
			x = fromX + (s[0] - fromX) * t;
			y = fromY + (s[1] - fromY) * t;
			walking = s[3] == 1;
			break;
		}
	}
}
