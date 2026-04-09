package DependentTaskScheduler;

import java.util.*;

class ShutdownException extends Exception {
	private static final long serialVersionUID = 1L;
}

class Task {
	public Task() {

	}

	public void doWork() {

	}
}

class BlockingQueue<T> {
	private Queue<T> taskQueue;
	private boolean isStopped;

	public BlockingQueue() {
		this.taskQueue = new LinkedList<T>();
		this.isStopped = false;
	}

	public synchronized void enqueue(T task) throws ShutdownException {
		if (this.isStopped) {
			throw new ShutdownException();
		}
		this.taskQueue.add(task);
		notifyAll();
	}

	public synchronized T dequeue() throws ShutdownException {
		while (taskQueue.isEmpty() && !this.isStopped) {
			try {
				wait();
			} catch (InterruptedException e) {
				throw new ShutdownException();
			}
		}
		if (this.isStopped) {
			throw new ShutdownException();
		}
		return taskQueue.remove();
	}

	public synchronized int getSize() {
		return this.taskQueue.size();
	}

	public synchronized void doStop() {
		this.isStopped = true;
		notifyAll();
	}
}

class SchedulerState {
	private int runningCount;
	private boolean failed;

	public SchedulerState() {
		this.runningCount = 0;
		this.failed = false;
	}

	public void incRunningCount() {
		this.runningCount++;
	}

	public void decRunningCount() {
		this.runningCount--;
	}

	public void markAsFailed() {
		this.failed = true;
	}

	public int getRunningCount() {
		return this.runningCount;
	}

	public boolean hasFailed() {
		return this.failed == true;
	}
}

enum State {
	NOT_PICKED, IN_QUEUE, RUNNING, COMPLETED, FAILED
}

class WorkerRunnable implements Runnable {

	private BlockingQueue<Task> taskQueue;
	public Map<Task, State> taskStates;
	public List<Task> completedTasks;
	public Object schedulingMonitor;
	private SchedulerState schedulerState;

	public WorkerRunnable(BlockingQueue<Task> taskQueue, Map<Task, State> taskStates, List<Task> completedTasks,
			Object schedulingMonitor, SchedulerState schedulerState) {
		this.taskQueue = taskQueue;
		this.taskStates = taskStates;
		this.completedTasks = completedTasks;
		this.schedulingMonitor = schedulingMonitor;
		this.schedulerState = schedulerState;
	}

	private void markTaskAsCompleted(Task task) {
		this.schedulerState.decRunningCount();
		this.taskStates.put(task, State.COMPLETED);
		this.completedTasks.add(task);
	}

	private List<Task> getDependentTask(List<Task> completedTask) {
		return new ArrayList<Task>();
	}

	private void addNextTasksToQueue(List<Task> nextTasks) throws ShutdownException {
		for (Task task : nextTasks) {
			if (!this.taskStates.containsKey(task)) {
				this.taskStates.put(task, State.IN_QUEUE);
				this.taskQueue.enqueue(task);
			}
		}
	}

	@Override
	public void run() {
		while (true) {
			try {
				Task nextTask = this.taskQueue.dequeue();
				synchronized (this.schedulingMonitor) {
					this.schedulerState.incRunningCount();
					this.taskStates.put(nextTask, State.RUNNING);
				}
				nextTask.doWork();
				synchronized (this.schedulingMonitor) {
					this.markTaskAsCompleted(nextTask);
					List<Task> nextTasks = this.getDependentTask(completedTasks);
					addNextTasksToQueue(nextTasks);
					this.schedulingMonitor.notifyAll();
				}
			} catch (ShutdownException e) {
				return;
			} catch (Exception e) {
				synchronized (this.schedulingMonitor) {
					this.schedulerState.markAsFailed();
					this.taskQueue.doStop();
					this.schedulingMonitor.notifyAll();
				}
				return;
			}
		}
	}
}

public class DependentTaskScheduler {

	public BlockingQueue<Task> blockingQueue;
	public Map<Task, State> taskStates;
	public List<Task> completedTasks;
	public WorkerRunnable workerRunnable;
	public List<Thread> workers;
	private SchedulerState schedulerState;
	private Object schedulingMonitor;

	public DependentTaskScheduler(int noOfWorkers) {
		this.blockingQueue = new BlockingQueue<>();
		this.taskStates = new HashMap<>();
		this.completedTasks = new ArrayList<>();
		this.workers = new ArrayList<>();
		this.schedulerState = new SchedulerState();
		this.schedulingMonitor = new Object();
		this.workerRunnable = new WorkerRunnable(blockingQueue, taskStates, completedTasks, this.schedulingMonitor,
				this.schedulerState);
		this.createWorkers(noOfWorkers);
	}

	private void createWorkers(int noOfWorkers) {
		for (int i = 0; i < noOfWorkers; i++) {
			this.workers.add(new Thread(this.workerRunnable));
		}
	}

	public void start(List<Task> initialTasks) throws InterruptedException {
		synchronized (this.schedulingMonitor) {
			for (Task task : initialTasks) {
				try {
					this.blockingQueue.enqueue(task);
					this.taskStates.put(task, State.IN_QUEUE);
				} catch (ShutdownException e) {
					this.schedulerState.markAsFailed();
				}
			}

			for (Thread thread : this.workers) {
				thread.start();
			}
			this.waitUntilDone();
		}

	}

	private void waitUntilDone() throws InterruptedException {
		synchronized (this.schedulingMonitor) {
			while (!this.schedulerState.hasFailed()
					&& (this.schedulerState.getRunningCount() > 0 || this.blockingQueue.getSize() > 0)) {
				this.schedulingMonitor.wait();
			}
			this.blockingQueue.doStop();
			if (this.schedulerState.hasFailed()) {
				throw new RuntimeException("Task execution failed");
			}
		}
	}

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
