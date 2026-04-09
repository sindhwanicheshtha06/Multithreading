package CircuitBreakerAndLoadShedding;

import java.util.*;

/*
 * “I designed a thread pool–based execution system that combines load shedding and a circuit breaker to protect the system from overload.”

At a high level, the system has four responsibilities:

Task admission control (load shedding)

Concurrency limiting (circuit breaker)

Asynchronous execution (worker threads)

Task lifecycle tracking (observability)

🧩 Core components & responsibilities
1️⃣ BlockingQueue — Backpressure

Bounded queue with wait/notify

Prevents unbounded memory growth

Producers block when queue is full → natural backpressure

2️⃣ CircuitBreaker — Load shedding

Tracks currently running tasks

Rejects new submissions when maxActiveTasks is reached

Prevents system from accepting work it can’t execute

canAccept() => currentRunningTasks < maxActiveTasks

This ensures early rejection instead of slow failure.

WorkerRunnable — Execution engine

Each worker:

Dequeues a task

Increments active count

Executes task

Updates task state

Calls completion callback

Decrements active count (in finally)

This guarantees:

No leaked permits

Correct state transitions

Failure isolation

End-to-end flow

Client submits task

Circuit breaker checks capacity

Task enqueued (or rejected)

Worker picks task

State transitions tracked

Callback fired on completion

💡 Why this design is strong

✔ Prevents overload
✔ Supports backpressure
✔ Clear separation of concerns
✔ Deterministic task states
✔ Safe concurrency with minimal locking

Why circuit breaker check happens before enqueue?

To avoid queueing work that we already know we cannot execute — fail fast instead of slow.

❓ What happens if task execution throws?

The worker catches it, marks task as Failed, and still decrements active count in finally, so capacity is restored.

❓ Is this a “true” circuit breaker?

It’s a concurrency-based circuit breaker, not failure-rate based.
This is intentional for load shedding under high traffic.

❓ Any race conditions?

There’s a small race between canAccept() and incActiveTasks().
In production, I’d merge them into a single synchronized method or use a semaphore.
 */

enum TaskState {
	Accepted, Running, Completed, Failed
}

interface ITask {
	void execute();
}

interface ICompletionCallback {
	void onComplete(ITask task);
}

class BlockingQueue<T> {
	private int capacity;
	private Queue<T> queue;

	public BlockingQueue(int capacity) {
		this.capacity = capacity;
		this.queue = new LinkedList<>();
	}

	public synchronized void enqueue(T t) throws InterruptedException {
		while (this.queue.size() == capacity) {
			this.wait();
		}
		this.queue.add(t);
		this.notifyAll();
	}

	public synchronized T dequeue() throws InterruptedException {
		while (this.queue.isEmpty()) {
			this.wait();
		}
		this.notifyAll();
		return this.queue.remove();
	}
}

class CircuitBreaker {
	private int maxActiveTasks;
	private int currentRunningTasks;

	public CircuitBreaker(int maxActiveTasks) {
		this.maxActiveTasks = maxActiveTasks;
		this.currentRunningTasks = 0;
	}

	public synchronized boolean canAccept() {
		return this.currentRunningTasks < this.maxActiveTasks;
	}

	public synchronized void incActiveTasks() {
		this.currentRunningTasks++;
	}

	public synchronized void decActiveTasks() {
		this.currentRunningTasks--;
	}
}

class TaskRegistry {
	private Map<ITask, TaskState> taskStates;

	public TaskRegistry() {
		this.taskStates = new HashMap<>();
	}

	public synchronized void markAcceptedIfAbsent(ITask task) {
		this.taskStates.putIfAbsent(task, TaskState.Accepted);
	}

	public synchronized void markRunningIfAcceptedOrAbsent(ITask task) {
		if (this.taskStates.get(task) == null || this.taskStates.get(task) == TaskState.Accepted) {
			this.taskStates.put(task, TaskState.Running);
		}
	}

	public synchronized TaskState getState(ITask task) {
		return this.taskStates.get(task);
	}

	public synchronized void markCompletedIfRunning(ITask task) {
		if (this.taskStates.get(task) == TaskState.Running) {
			this.taskStates.put(task, TaskState.Completed);
		}
	}

	public synchronized void markFailedIfRunning(ITask task) {
		if (this.taskStates.get(task) == TaskState.Running) {
			this.taskStates.put(task, TaskState.Failed);
		}
	}
}

class WorkerRunnable implements Runnable {
	private BlockingQueue<ITask> taskQueue;
	private CircuitBreaker circuitBreaker;
	private ICompletionCallback completionCallback;
	private TaskRegistry taskRegistry;

	public WorkerRunnable(BlockingQueue<ITask> taskQueue, CircuitBreaker circuitBreaker,
			ICompletionCallback completionCallback, TaskRegistry taskRegistry) {
		this.taskQueue = taskQueue;
		this.circuitBreaker = circuitBreaker;
		this.completionCallback = completionCallback;
		this.taskRegistry = taskRegistry;
	}

	@Override
	public void run() {
		while (true) {
			ITask nextTask = null;
			try {
				nextTask = taskQueue.dequeue();
				this.circuitBreaker.incActiveTasks();
				this.taskRegistry.markRunningIfAcceptedOrAbsent(nextTask);
				nextTask.execute();
				this.taskRegistry.markCompletedIfRunning(nextTask);
				this.completionCallback.onComplete(nextTask);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} catch (Exception e) {
				if (nextTask != null) {
					this.taskRegistry.markFailedIfRunning(nextTask);
				}
			} finally {
				if (nextTask != null) {
					this.circuitBreaker.decActiveTasks();
				}
			}
		}
	}
}

class ThreadPool {
	private int noOfWorkers;
	private BlockingQueue<ITask> taskQueue;
	private CircuitBreaker circuitBreaker;
	private WorkerRunnable workerRunnable;
	private List<Thread> workers;
	private TaskRegistry taskRegistry;

	public ThreadPool(int noOfWorkers, int maxActiveTasks, int maxCapacity, ICompletionCallback callback) {
		this.noOfWorkers = noOfWorkers;
		this.taskQueue = new BlockingQueue<ITask>(maxCapacity);
		this.circuitBreaker = new CircuitBreaker(maxActiveTasks);
		this.taskRegistry = new TaskRegistry();
		this.workerRunnable = new WorkerRunnable(this.taskQueue, this.circuitBreaker, callback, this.taskRegistry);
		this.workers = new ArrayList<>();
		this.initializeWorkers();
	}

	private void initializeWorkers() {
		for (int i = 0; i < this.noOfWorkers; i++) {
			Thread worker = new Thread(this.workerRunnable);
			this.workers.add(worker);
		}
	}

	public void start() {
		for (Thread worker : this.workers) {
			worker.start();
		}
	}

	public void offerTask(ITask task) throws Exception {
		try {
			boolean canAccept = this.circuitBreaker.canAccept();
			if (!canAccept) {
				throw new Exception("Can't take more tasks. Please try after sometime");
			}
			this.taskQueue.enqueue(task);
			this.taskRegistry.markAcceptedIfAbsent(task);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new Exception("Task submission interrupted");
		}
	}

	public TaskState getState(ITask task) {
		return this.taskRegistry.getState(task);
	}
}

public class CircuitBreakerAndLoadShedding {
	private ThreadPool threadPool;

	public CircuitBreakerAndLoadShedding(int noOfWorkers, int maxActiveTasks, int maxCapacity,
			ICompletionCallback completionCallback) {
		this.threadPool = new ThreadPool(noOfWorkers, maxActiveTasks, maxCapacity, completionCallback);
	}

	public void start() {
		this.threadPool.start();
	}

	public void addTask(ITask task) throws Exception {
		this.threadPool.offerTask(task);
	}

	public TaskState getState(ITask task) {
		return this.threadPool.getState(task);
	}
}
