package ClientWrapper;

/*
 * This class is a thread-safe client wrapper that coordinates initialization, request execution, and graceful shutdown. 
 * It ensures initialization happens exactly once, blocks requests until the client is ready, and prevents shutdown while requests 
 * are still in flight.
 * 
 * 1. Exactly-once initialization

Multiple threads may call init()

Only one thread performs initialization

Others:

Wait if init is in progress

Return immediately if init already succeeded

This is handled via:

InitializationState

initLock

wait() / notifyAll()

2. Requests wait until initialization is complete
while (this.initState != InitializationState.SUCCESS) {
    this.initLock.wait();
}


✔ Guarantees:

No request runs before the client is ready

Avoids race conditions like “request before init finished”

3. Graceful shutdown

close() waits for all active requests to finish

New requests are rejected after closure begins

Key mechanism:

runningRequests counter

runningLock monitor

while (this.runningRequests > 0) {
    this.runningLock.wait();
}


✔ Ensures:

No request is interrupted mid-flight

Shutdown is safe and deterministic

Concurrency strategy (important interview point)
Concern	Lock Used	Why
Initialization lifecycle	initLock	Protects init state + condition waiting
Active requests & shutdown	runningLock	Tracks in-flight work

🎯 Lock separation avoids unnecessary contention between init logic and request execution.
This makes you sound senior 👇

If init() fails:

Threads waiting on init will unblock

Requests will block forever unless failure handling is added

request() silently returns if closed (could also throw an exception)

Could be improved with:

ReentrantLock + Condition

AtomicInteger for runningRequests

Explicit FAILED handling in request()
 */

enum InitializationState {
	NOT_STARTED, IN_PROGRESS, SUCCESS, FAILED
}

abstract class ClientWrapperAbstract {

	private InitializationState initState = InitializationState.NOT_STARTED;
	private Object initLock = new Object();
	private Object runningLock = new Object();
	private boolean isClosed = false;
	private int runningRequests = 0;

	public void init() throws InterruptedException {
		synchronized (initLock) {
			while (this.initState == InitializationState.IN_PROGRESS) {
				this.initLock.wait();
			}
			if (this.initState == InitializationState.SUCCESS) {
				return;
			}
			try {
				this.initState = InitializationState.IN_PROGRESS;
				System.out.println("Initializing...");
				this.initState = InitializationState.SUCCESS;
				this.initLock.notifyAll();
			} catch (Exception e) {
				this.initState = InitializationState.FAILED;
				this.initLock.notifyAll();
			}
		}
	}

	public void request() throws InterruptedException {
		synchronized (this.initLock) {
			while (this.initState != InitializationState.SUCCESS) {
				this.initLock.wait();
			}
		}
		synchronized (this.runningLock) {
			if (this.isClosed) {
				return;
			}
			this.runningRequests++;
		}
		System.out.println("Requesting ...");
		synchronized (this.runningLock) {
			this.runningRequests--;
			this.runningLock.notifyAll();
		}
	}

	public void close() throws InterruptedException {
		if (this.isClosed) {
			return;
		}
		synchronized (this.initLock) {
			while (this.initState != InitializationState.SUCCESS) {
				this.initLock.wait();
			}
		}
		synchronized (this.runningLock) {
			while (this.runningRequests > 0) {
				this.runningLock.wait();
			}
			System.out.println("Closing..");
			this.isClosed = true;
		}
	}
}

class ClientWrapperImpl extends ClientWrapperAbstract {

}

public class ClientWrapper {
	ClientWrapperImpl clientWrapper = new ClientWrapperImpl();
}
