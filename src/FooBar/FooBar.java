package FooBar;

enum State {
	FOO, BAR
}

class FooBar {
	private int n;
	private State state;
	private Object stateLock;

	public FooBar(int n) {
		this.n = n;
		this.state = State.FOO;
		this.stateLock = new Object();
	}

	public void foo(Runnable printFoo) throws InterruptedException {

		for (int i = 0; i < n; i++) {
			synchronized (this.stateLock) {
				while (this.state != State.FOO) {
					this.stateLock.wait();
				}
			}
			// printFoo.run() outputs "foo". Do not change or remove this line.
			printFoo.run();
			synchronized (this.stateLock) {
				this.state = State.BAR;
				this.stateLock.notifyAll();
			}
		}
	}

	public void bar(Runnable printBar) throws InterruptedException {

		for (int i = 0; i < n; i++) {
			synchronized (this.stateLock) {
				while (this.state != State.BAR) {
					this.stateLock.wait();
				}
			}
			// printBar.run() outputs "bar". Do not change or remove this line.
			printBar.run();
			synchronized (this.stateLock) {
				this.state = State.FOO;
				this.stateLock.notifyAll();
			}
		}
	}
}