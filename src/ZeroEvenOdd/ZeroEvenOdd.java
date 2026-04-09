package ZeroEvenOdd;

/*
 * “This is a thread-coordination problem where three threads must print in a strict sequence.
One thread prints zero, one prints odd numbers, and one prints even numbers, and the output must alternate deterministically 
based on a shared value n.
I model the sequencing using a shared state that indicates whose turn it is — ZERO, EVEN, or ODD.
Since this state is read and mutated by all threads, I protect it using a single lock.
Each thread waits in a loop until the state matches its responsibility, then prints, updates the state to the next expected turn, 
and notifies the other threads.
I use a while loop around wait() to handle spurious wake ups, which guarantees correctness.
This ensures thread safety, avoids busy waiting, and enforces strict ordering.”
 */

enum PrintTurn {
	ZERO, EVEN, ODD
}

class ZeroEvenOdd {
	private int n;
	private PrintTurn turn;
	private Object printLock;

	public ZeroEvenOdd(int n) {
		this.n = n;
		this.turn = PrintTurn.ZERO;
		this.printLock = new Object();
	}

	public void zero() throws InterruptedException {
		for (int i = 1; i <= this.n; i++) {
			synchronized (this.printLock) {
				while (this.turn != PrintTurn.ZERO) {
					this.printLock.wait();
				}
				System.out.println(0);
				if (i % 2 == 0) {
					this.turn = PrintTurn.EVEN;
				} else {
					this.turn = PrintTurn.ODD;
				}
				this.printLock.notifyAll();
			}
		}
	}

	public void even() throws InterruptedException {
		for (int i = 2; i <= n; i += 2) {
			synchronized (this.printLock) {
				while (this.turn != PrintTurn.EVEN) {
					this.printLock.wait();
				}
				System.out.println(i);
				this.turn = PrintTurn.ZERO;
				this.printLock.notifyAll();
			}
		}
	}

	public void odd() throws InterruptedException {
		for (int i = 1; i <= n; i += 2) {
			synchronized (this.printLock) {
				while (this.turn != PrintTurn.ODD) {
					this.printLock.wait();
				}
				System.out.println(i);
				this.turn = PrintTurn.ZERO;
				this.printLock.notifyAll();
			}
		}
	}
}