package PrintInOrder;

public class PrintInOrder {
	private final Object printLock;
	private PrintState state;

	public PrintInOrder() {
		this.printLock = new Object();
		this.state = PrintState.NOT_STARTED;
	}

	public void first(Runnable printFirst) throws InterruptedException {

		// printFirst.run() outputs "first". Do not change or remove this line.
		printFirst.run();
		synchronized (this.printLock) {
			this.state = PrintState.FIRST_COMPLETED;
			this.printLock.notifyAll();
		}
	}

	public void second(Runnable printSecond) throws InterruptedException {
		synchronized (this.printLock) {
			while (this.state != PrintState.FIRST_COMPLETED) {
				this.printLock.wait();
			}
		}
		// printSecond.run() outputs "second". Do not change or remove this line.
		printSecond.run();
		synchronized (this.printLock) {
			this.state = PrintState.SECOND_COMPLETED;
			this.printLock.notifyAll();
		}
	}

	public void third(Runnable printThird) throws InterruptedException {
		synchronized (this.printLock) {
			while (this.state != PrintState.SECOND_COMPLETED) {
				this.printLock.wait();
			}
		}
		// printThird.run() outputs "third". Do not change or remove this line.
		printThird.run();
	}
}

enum PrintState {
	NOT_STARTED, FIRST_COMPLETED, SECOND_COMPLETED,
}
