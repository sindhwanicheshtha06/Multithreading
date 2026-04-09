package BuildingH2O;

/*
 * This problem is about enforcing a grouping constraint, not an ordering constraint.
I treat each water molecule as a barrier that allows exactly two hydrogens and one oxygen to pass.
I maintain counters for H and O. Threads decrement their quota and wait if none is available.
Only when both counters reach zero do I reset them together and release all waiting threads.
This guarantees that outputs are grouped into valid H₂O molecules, regardless of internal orde
 */

class BuildingH2O {

	private int hydrogenCount;
	private int oxygenCount;
	private Object lock;

	public BuildingH2O() {
		this.hydrogenCount = 2;
		this.oxygenCount = 1;
		lock = new Object();
	}

	public void hydrogen(Runnable releaseHydrogen) throws InterruptedException {
		synchronized (this.lock) {
			while (this.hydrogenCount == 0) {
				this.lock.wait();
			}
			this.hydrogenCount--;

			// releaseHydrogen.run() outputs "H". Do not change or remove this line.
			releaseHydrogen.run();
			if (this.hydrogenCount == 0 && this.oxygenCount == 0) {
				this.hydrogenCount = 2;
				this.oxygenCount = 1;
				this.lock.notifyAll();
			}
		}
	}

	public void oxygen(Runnable releaseOxygen) throws InterruptedException {
		synchronized (this.lock) {
			while (this.oxygenCount == 0) {
				this.lock.wait();
			}
			this.oxygenCount--;

			// releaseOxygen.run() outputs "O". Do not change or remove this line.
			releaseOxygen.run();
			if (this.hydrogenCount == 0 && this.oxygenCount == 0) {
				this.hydrogenCount = 2;
				this.oxygenCount = 1;
				this.lock.notifyAll();
			}
		}
	}
}