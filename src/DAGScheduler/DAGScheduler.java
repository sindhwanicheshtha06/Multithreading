package DAGScheduler;

import java.util.*;

/*
 * “I designed a multi-threaded DAG scheduler where task execution is gated by both dependency resolution and an external schedulability API.”

1️⃣ Problem Framing

Tasks form a Directed Acyclic Graph

A task can run only if:

All its dependencies have completed

An external system confirms it is runnable (getRunnableTasks())
2️⃣ Architecture Overview
🔹 Scheduler Thread (Control Plane)

Periodically calls getRunnableTasks() (simulates an external service)

For each returned task:

If state is SCHEDULED

and dependency count is 0

Transitions task to READY_TO_EXECUTE

Enqueues it into a blocking queue

This thread is the single authority for executability.

Worker Thread Pool (Data Plane)

Multiple workers block on the queue

Each worker:

Executes the task

Marks it COMPLETED

Decrements dependency counts of all dependents

Workers do not enqueue dependents directly

They only unblock them logically

This ensures workers remain stateless executors.

3️⃣ Concurrency & Safety

Custom blocking queue using wait() / notifyAll()

Minimal synchronization:

Task state transitions

Dependency count updates

Single scheduler thread avoids scheduling races

Workers safely run in parallel on independent DAG branches

Why This Design

✅ Supports external schedulability constraints
✅ Preserves parallel execution
✅ Avoids premature execution of tasks
✅ Clean separation of responsibilities

5️⃣ Trade-offs & Extensions (Optional)

If readiness were dependency-only, scheduler could be removed

Could optimize polling by tracking recently-unblocked tasks

Easy to extend with retries, priorities, or graceful shutdown

🏁 Strong Closing Line

“This design cleanly separates dependency resolution from executability, which is critical when readiness depends on external systems.”
 */

enum TaskState {
	SCHEDULED, READY_TO_EXECUTE, COMPLETED
}

class Task {
	private TaskState taskState;
	private int dependencies;
	private List<Task> dependents;

	public Task() {
		this.dependencies = 0;
		this.dependents = new ArrayList<>();
		this.taskState = null;
	}

	public void doWork() {

	}

	public void incDependency() {
		this.dependencies++;
	}

	public synchronized void decDependency() {
		this.dependencies--;
	}

	public void addDependent(Task dependent) {
		this.dependents.add(dependent);
	}

	public TaskState getState() {
		return this.taskState;
	}

	public void updateState(TaskState state) {
		this.taskState = state;
	}

	public synchronized int getDependencyCount() {
		return this.dependencies;
	}

	public List<Task> getDependents() {
		return Collections.unmodifiableList(this.dependents);
	}
}

class BlockingQueue<T> {

	private Queue<T> linkedQueue;

	public BlockingQueue() {
		this.linkedQueue = new LinkedList<>();
	}

	public synchronized void enqueue(T t) {
		this.linkedQueue.add(t);
		this.notifyAll();
	}

	public synchronized T dequeue() throws InterruptedException {
		while (this.linkedQueue.isEmpty()) {
			this.wait();
		}
		return this.linkedQueue.remove();
	}

}

class SchedulingRunnable implements Runnable {

	private BlockingQueue<Task> readyToRunTasks;

	public SchedulingRunnable(BlockingQueue<Task> readyToRunTasks) {
		this.readyToRunTasks = readyToRunTasks;
	}

	public List<Task> getRunnableTasks() {
		return new ArrayList<>();
	}

	@Override
	public void run() {
		while (true) {
			try {
				Thread.sleep(1000);
				// Mimic API call
				List<Task> runnableTasks = this.getRunnableTasks();
				for (Task task : runnableTasks) {
					// fine with one scheduler thread without synchronization
					// will need synchronization if there are multiple scheduler threads
					synchronized (task) {
						TaskState taskState = task.getState();
						if (taskState == TaskState.SCHEDULED) {
							int dependencyCount = task.getDependencyCount();
							if (dependencyCount == 0) {
								task.updateState(TaskState.READY_TO_EXECUTE);
								this.readyToRunTasks.enqueue(task);
							}
						}
					}
				}
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

	}

}

class WorkerRunnable implements Runnable {

	private BlockingQueue<Task> readyToRunTasks;

	public WorkerRunnable(BlockingQueue<Task> readyToRunTasks) {
		this.readyToRunTasks = readyToRunTasks;
	}

	private void updateDependents(Task task) {
		for (Task dependent : task.getDependents()) {
			dependent.decDependency();
		}
	}

	@Override
	public void run() {
		while (true) {
			try {
				Task nextTask = this.readyToRunTasks.dequeue();
				try {
					nextTask.doWork();
					nextTask.updateState(TaskState.COMPLETED);
					this.updateDependents(nextTask);

				} catch (Exception e) {
					// Assuming fail fast model, dependents stay blocked
					// will discuss in interview
					e.printStackTrace();
				}
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}

}

public class DAGScheduler {
	private BlockingQueue<Task> readyToRunTasks;
	private SchedulingRunnable schedulingRunnable;
	private WorkerRunnable workerRunnable;
	private Thread schedulingWorker;
	private List<Thread> workers;

	public DAGScheduler(List<Task> tasks, List<List<Integer>> dependencies, int noOfWorkers) {
		this.readyToRunTasks = new BlockingQueue<>();
		this.schedulingRunnable = new SchedulingRunnable(this.readyToRunTasks);
		this.workerRunnable = new WorkerRunnable(this.readyToRunTasks);
		this.workers = new ArrayList<>();
		this.initializeTasks(tasks, dependencies);
		this.initializeWorkers(noOfWorkers);
	}

	private void initializeWorkers(int noOfWorkers) {
		for (int i = 0; i < noOfWorkers; i++) {
			this.workers.add(new Thread(this.workerRunnable));
		}
		this.schedulingWorker = new Thread(this.schedulingRunnable);
	}

	public void start() {
		this.schedulingWorker.start();
		for (Thread worker : this.workers) {
			worker.start();
		}
	}

	private void initializeTasks(List<Task> tasks, List<List<Integer>> dependencies) {
		for (int i = 0; i < dependencies.size(); i++) {
			Task dependent = tasks.get(i);
			for (int j = 0; j < dependencies.get(i).size(); j++) {
				int dependencyIdx = dependencies.get(i).get(j);
				Task dependency = tasks.get(dependencyIdx);
				dependency.addDependent(dependent);
				dependent.incDependency();
			}
		}
		for (Task task : tasks) {
			task.updateState(TaskState.SCHEDULED);
		}
	}

	// will implement shudown if required

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
