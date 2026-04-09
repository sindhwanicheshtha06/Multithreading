package ScheduledExecutorService;

import java.util.*;

class BlockingQueue<T> {

	private Queue<T> taskQueue;

	public BlockingQueue() {
		this.taskQueue = new LinkedList<>();
	}

	public synchronized void enqueue(T t) {
		this.taskQueue.add(t);
		notifyAll();
	}

	public synchronized T deque() throws InterruptedException {
		while (this.taskQueue.size() == 0) {
			wait();
		}
		return this.taskQueue.remove();
	}

	public synchronized int getSize() {
		return this.taskQueue.size();
	}
}

enum ScheduleType {
	ONE_SHOT, FIXED_RATE, FIXED_DELAY
}

class Task {
	private ScheduleType scheduleType;
	private long nextExecutionTime;
	private long interval;
	private Runnable command;

	public Task(ScheduleType scheduleType, long nextExecutionTime, long interval, Runnable command) {
		this.scheduleType = scheduleType;
		this.nextExecutionTime = nextExecutionTime;
		this.interval = interval;
		this.command = command;
	}

	public long getNextExecutionTime() {
		return this.nextExecutionTime;
	}

	public Runnable getCommand() {
		return this.command;
	}

	public ScheduleType getScheduleType() {
		return this.scheduleType;
	}

	public long getInterval() {
		return this.interval;
	}
}

interface TaskCompletionCallback {
	void onComplete(Task task);

}

class WorkerRunnable implements Runnable {

	private BlockingQueue<Task> readyToRunTasks;
	private StopSignal stopSignal;
	private TaskCompletionCallback taskCompletionCallback;

	public WorkerRunnable(BlockingQueue<Task> readyToRunTasks, StopSignal stopSignal,
			TaskCompletionCallback taskCompletionCallback) {
		this.readyToRunTasks = readyToRunTasks;
		this.stopSignal = stopSignal;
		this.taskCompletionCallback = taskCompletionCallback;
	}

	@Override
	public void run() {
		while (!(this.stopSignal.isStopped() && this.readyToRunTasks.getSize() == 0)) {
			Task nextTask = null;
			try {
				nextTask = this.readyToRunTasks.deque();
				nextTask.getCommand().run();

			} catch (InterruptedException e) {
				if (this.stopSignal.isStopped()) {
					return;
				}
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				if (nextTask != null) {
					this.taskCompletionCallback.onComplete(nextTask);
				}
			}
		}
	}

}

class SchedulingRunnable implements Runnable {

	private PriorityQueue<Task> scheduledTasks;
	private BlockingQueue<Task> readyToRunTasks;
	private Object schedulingMonitor;
	private StopSignal stopSignal;

	public SchedulingRunnable(PriorityQueue<Task> scheduledTasks, BlockingQueue<Task> readyToRunTasks,
			Object schedulingMonitor, StopSignal stopSignal) {
		this.scheduledTasks = scheduledTasks;
		this.readyToRunTasks = readyToRunTasks;
		this.schedulingMonitor = schedulingMonitor;
		this.stopSignal = stopSignal;
	}

	private void onTaskEnqueued(Task task) {
		if (task.getScheduleType() != ScheduleType.FIXED_RATE) {
			return;
		}
		long nextScheduledTime = task.getNextExecutionTime() + task.getInterval();
		Task nextTask = new Task(task.getScheduleType(), nextScheduledTime, task.getInterval(), task.getCommand());
		synchronized (this.schedulingMonitor) {
			this.scheduledTasks.offer(nextTask);
			this.schedulingMonitor.notifyAll();
		}
	}

	@Override
	public void run() {
		while (!(this.stopSignal.isStopped() && this.scheduledTasks.size() == 0)) {
			synchronized (this.schedulingMonitor) {
				Task nextTask = this.scheduledTasks.peek();
				if (nextTask == null) {
					try {
						this.schedulingMonitor.wait();
					} catch (InterruptedException e) {
						if (this.stopSignal.isStopped()) {
							return;
						}
					}
					continue;
				}
				long currentTime = System.currentTimeMillis();
				long taskExecutionTime = nextTask.getNextExecutionTime();
				if (taskExecutionTime <= currentTime) {
					nextTask = this.scheduledTasks.remove();
					this.readyToRunTasks.enqueue(nextTask);
					this.onTaskEnqueued(nextTask);
				} else {
					try {
						this.schedulingMonitor.wait(taskExecutionTime - currentTime);
					} catch (InterruptedException e) {
						if (this.stopSignal.isStopped()) {
							return;
						}
					}
				}
			}
		}

	}

}

class ShutdownException extends Exception {

	private static final long serialVersionUID = 1L;

}

class StopSignal {
	private volatile boolean isStopped;

	public boolean isStopped() {
		return this.isStopped;
	}

	public void setStop() {
		this.isStopped = true;
	}
}

class ScheduledExecutorServiceImpl implements TaskCompletionCallback {

	private PriorityQueue<Task> scheduledTasks;
	private BlockingQueue<Task> readyToRunTasks;
	private List<Thread> workers;
	private WorkerRunnable workerRunnable;
	private Object schedulingMonitor;
	private Thread schedulingThread;
	private Runnable schedulingRunnable;
	private StopSignal stopSignal;

	public ScheduledExecutorServiceImpl(int noOfWorkers) {
		this.scheduledTasks = new PriorityQueue<>(new Comparator<>() {
			public int compare(Task task1, Task task2) {
				return Long.compare(task1.getNextExecutionTime(), task2.getNextExecutionTime());
			}
		});
		this.readyToRunTasks = new BlockingQueue<>();
		this.stopSignal = new StopSignal();
		this.schedulingMonitor = new Object();
		this.workers = new ArrayList<Thread>();
		this.schedulingRunnable = new SchedulingRunnable(this.scheduledTasks, this.readyToRunTasks,
				this.schedulingMonitor, this.stopSignal);
		this.schedulingThread = new Thread(this.schedulingRunnable);
		this.initializeWorkers(noOfWorkers);
	}

	private void initializeWorkers(int noOfWorkers) {
		this.workerRunnable = new WorkerRunnable(this.readyToRunTasks, this.stopSignal, this);
		for (int i = 0; i < noOfWorkers; i++) {
			this.workers.add(new Thread(this.workerRunnable));
		}
	}

	public void schedule(Runnable command, long delay) throws ShutdownException {
		if (this.stopSignal.isStopped()) {
			throw new ShutdownException();
		}
		long nextExecutionTime = System.currentTimeMillis() + delay;
		Task task = new Task(ScheduleType.ONE_SHOT, nextExecutionTime, -1, command);
		synchronized (this.schedulingMonitor) {
			this.scheduledTasks.offer(task);
			this.schedulingMonitor.notifyAll();
		}
	}

	public void scheduleAtFixedRate(Runnable command, long initialDelay, long period) throws ShutdownException {
		if (this.stopSignal.isStopped()) {
			throw new ShutdownException();
		}
		long nextExecutionTime = System.currentTimeMillis() + initialDelay;
		Task task = new Task(ScheduleType.FIXED_RATE, nextExecutionTime, period, command);

		synchronized (this.schedulingMonitor) {
			this.scheduledTasks.offer(task);
			this.schedulingMonitor.notifyAll();
		}
	}

	public void scheduleWithFixedDelay(Runnable command, long initialDelay, long delay) throws ShutdownException {
		if (this.stopSignal.isStopped()) {
			throw new ShutdownException();
		}
		long nextExecutionTime = System.currentTimeMillis() + initialDelay;
		Task task = new Task(ScheduleType.FIXED_DELAY, nextExecutionTime, delay, command);
		synchronized (this.schedulingMonitor) {
			this.scheduledTasks.offer(task);
			this.schedulingMonitor.notifyAll();
		}
	}

	public void start() {
		this.schedulingThread.start();
		for (Thread worker : this.workers) {
			worker.start();
		}
	}

	public void doStop() {
		this.stopSignal.setStop();
		this.schedulingThread.interrupt();
		for (Thread worker : this.workers) {
			worker.interrupt();
		}
	}

	@Override
	public void onComplete(Task task) {
		if (task.getScheduleType() != ScheduleType.FIXED_DELAY) {
			return;
		}
		if (this.stopSignal.isStopped()) {
			return;
		}
		long nextScheduledTime = System.currentTimeMillis() + task.getInterval();
		Task nextTask = new Task(task.getScheduleType(), nextScheduledTime, task.getInterval(), task.getCommand());
		synchronized (this.schedulingMonitor) {
			this.scheduledTasks.offer(nextTask);
			this.schedulingMonitor.notifyAll();
		}
	}
}

public class ScheduledExecutorService {
	public static void main(String[] args) throws ShutdownException, InterruptedException {
		ScheduledExecutorServiceImpl schedulerExecutor = new ScheduledExecutorServiceImpl(10);
		schedulerExecutor.schedule(new Runnable() {
			@Override
			public void run() {
				System.out.println("Execution");
			}

		}, 0);
		schedulerExecutor.scheduleAtFixedRate(new Runnable() {
			@Override
			public void run() {
				System.out.println("Execution at fixed rate");
			}

		}, 0, 100);
		schedulerExecutor.scheduleWithFixedDelay(new Runnable() {
			@Override
			public void run() {
				System.out.println("Execution at fixed delay");
			}

		}, 0, 200);
		schedulerExecutor.start();
		Thread.sleep(30000);
		schedulerExecutor.doStop();
	}
}
