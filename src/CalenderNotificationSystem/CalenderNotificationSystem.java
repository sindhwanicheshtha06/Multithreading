package CalenderNotificationSystem;

import java.util.*;

/*
 * I designed a calendar notification system that cleanly separates scheduling from execution.

All incoming events are stored in a priority queue ordered by execution time. A single scheduler thread waits until the next event becomes due and then moves all ready tasks into a blocking queue.

Multiple worker threads consume from this blocking queue and execute tasks concurrently. Workers do not reason about time — the scheduler is the single source of truth for when a task should run.

After execution, a completion callback is invoked. If the task is recurring, the callback reschedules the next execution based on the original scheduled time, not the actual execution time, preventing drift.

The system supports graceful shutdown: already-queued and already-due tasks are guaranteed to run, while future scheduling and new submissions are rejected. This avoids task loss and prevents busy-waiting.

The design is thread-safe, scalable with workers, and closely mirrors how production schedulers work internally.

Why PriorityQueue?
“It gives me O(log n) inserts and lets the scheduler always see the next task to run.”

Why single scheduler?
“To avoid race conditions around time-based ordering and keep scheduling deterministic.”

Why blocking queue?
“It decouples time-based readiness from execution throughput.”

How is shutdown handled?
“Graceful — queued tasks complete, future tasks are discarded.”
 */

class EmailTask {
	private long executionTime;
	private List<String> recipients;
	private boolean isRecurring;

	public EmailTask(long executionTime, List<String> recipients, boolean isRecurring) {
		this.executionTime = executionTime;
		this.recipients = recipients;
		this.isRecurring = isRecurring;
	}

	public void execute() {
		for (String recipient : this.recipients) {
			System.out.println("Email send to : " + recipient);
		}
	}

	public List<String> getRecipients() {
		return this.recipients;
	}

	public boolean isRecurring() {
		return this.isRecurring;
	}

	public long getExecutionTime() {
		return this.executionTime;
	}
}

class BlockingQueue {
	private Queue<EmailTask> emailEvents;
	private volatile boolean isShutdown;

	public BlockingQueue() {
		this.emailEvents = new LinkedList<>();
		this.isShutdown = false;
	}

	public synchronized void enqueueEvent(EmailTask task) {
		if (this.isShutdown) {
			return;
		}
		this.emailEvents.add(task);
		this.notifyAll();
	}

	public synchronized EmailTask dequeueEvent() throws InterruptedException {
		while (this.emailEvents.isEmpty()) {
			if (!this.isShutdown)
				this.wait();
			else {
				return null;
			}
		}
		return this.emailEvents.remove();
	}

	public synchronized void shutdown() {
		if (!this.isShutdown) {
			this.isShutdown = true;
		}
		this.notifyAll();
	}
}

class SchedulerRunnable implements Runnable {
	private BlockingQueue readyToSendEmails;
	private PriorityQueue<EmailTask> scheduledEmails;
	private SchedulerState state;

	public SchedulerRunnable(BlockingQueue readyToSendEmails, PriorityQueue<EmailTask> scheduledEmails,
			SchedulerState state) {
		this.readyToSendEmails = readyToSendEmails;
		this.scheduledEmails = scheduledEmails;
		this.state = state;
	}

	@Override
	public void run() {
		while (true) {
			try {
				List<EmailTask> readyTasks = new ArrayList<>();
				long currentTime = System.currentTimeMillis();
				synchronized (this.scheduledEmails) {
					if (this.state.isStopped() && this.scheduledEmails.isEmpty()) {
						this.readyToSendEmails.shutdown();
						return;
					}
					while (!this.state.isStopped() && (this.scheduledEmails.isEmpty()
							|| this.scheduledEmails.peek().getExecutionTime() > currentTime)) {
						if (this.scheduledEmails.isEmpty()) {
							this.scheduledEmails.wait();
						} else {
							this.scheduledEmails.wait(this.scheduledEmails.peek().getExecutionTime() - currentTime);
						}
					}
					currentTime = System.currentTimeMillis();
					while (!this.scheduledEmails.isEmpty()
							&& this.scheduledEmails.peek().getExecutionTime() <= currentTime) {
						readyTasks.add(this.scheduledEmails.remove());
					}
				}
				for (EmailTask nextTask : readyTasks) {
					this.readyToSendEmails.enqueueEvent(nextTask);
				}
			} catch (InterruptedException e) {
				if (this.state.isStopped() && this.scheduledEmails.isEmpty()) {
					return;
				}
			}
		}
	}
}

class EventRunnable implements Runnable {

	private ICompletionCallback completionCallback;
	private BlockingQueue events;
	private SchedulerState state;

	public EventRunnable(ICompletionCallback completionCallback, BlockingQueue events, SchedulerState state) {
		this.completionCallback = completionCallback;
		this.events = events;
		this.state = state;
	}

	@Override
	public void run() {
		while (true) {
			try {
				EmailTask nextTask = this.events.dequeueEvent();
				if (nextTask == null) {
					return;
				}
				nextTask.execute();
				this.completionCallback.onComplete(nextTask);
			} catch (InterruptedException e) {
				if (this.state.isStopped()) {
					return;
				}
			} catch (Exception e) {
				if (this.state.isStopped()) {
					return;
				}
			}
		}
	}
}

interface ICompletionCallback {
	void onComplete(EmailTask taskCompleted);
}

class SchedulerState {
	private volatile boolean isStopped;

	public SchedulerState() {
		this.isStopped = false;
	}

	public void doStop() {
		this.isStopped = true;
	}

	public boolean isStopped() {
		return this.isStopped;
	}
}

class CalenderNotificationSystemImpl implements ICompletionCallback {

	private int noOfWorkers;
	private PriorityQueue<EmailTask> scheduledEvents;
	private BlockingQueue eventQueue;
	private EventRunnable eventRunnable;
	private SchedulerRunnable schedulerRunnable;
	private List<Thread> workers;
	private Thread scheduler;
	private SchedulerState state;

	public CalenderNotificationSystemImpl(int noOfWorkers) {
		this.noOfWorkers = noOfWorkers;
		this.scheduledEvents = new PriorityQueue<>(new Comparator<>() {
			@Override
			public int compare(EmailTask o1, EmailTask o2) {
				return Long.compare(o1.getExecutionTime(), o2.getExecutionTime());
			}
		});
		this.eventQueue = new BlockingQueue();
		this.state = new SchedulerState();
		this.eventRunnable = new EventRunnable(this, this.eventQueue, this.state);
		this.schedulerRunnable = new SchedulerRunnable(this.eventQueue, this.scheduledEvents, this.state);
		this.workers = new ArrayList<>();
		this.scheduler = new Thread(this.schedulerRunnable);
		this.initializeWorkers();
	}

	private void initializeWorkers() {
		for (int i = 0; i < this.noOfWorkers; i++) {
			Thread worker = new Thread(this.eventRunnable);
			this.workers.add(worker);
			worker.start();
		}
		this.scheduler.start();
	}

	public void addEvent(long scheduledTime, List<String> recipients, boolean isRecurring) throws Exception {
		if (this.state.isStopped()) {
			throw new Exception("Can't accept more tasks");
		}
		EmailTask task = new EmailTask(scheduledTime, recipients, isRecurring);
		synchronized (this.scheduledEvents) {
			this.scheduledEvents.add(task);
			this.scheduledEvents.notify();
		}
	}

	@Override
	public void onComplete(EmailTask taskCompleted) {
		if (this.state.isStopped()) {
			return;
		}
		if (taskCompleted.isRecurring()) {
			long offsetTime = 100;
			EmailTask newTask = new EmailTask(taskCompleted.getExecutionTime() + offsetTime,
					taskCompleted.getRecipients(), taskCompleted.isRecurring());
			synchronized (this.scheduledEvents) {
				this.scheduledEvents.add(newTask);
				this.scheduledEvents.notify();
			}
		}
	}

	public void doStop() {
		this.state.doStop();
		synchronized (this.scheduledEvents) {
			this.scheduledEvents.notifyAll();
		}
		this.scheduler.interrupt();
	}
}

public class CalenderNotificationSystem {
	public static void main(String[] args) {
		CalenderNotificationSystemImpl notificationSystem = new CalenderNotificationSystemImpl(5);
		long now = System.currentTimeMillis();
		try {
			notificationSystem.addEvent(now + 300, List.of("abc@gmail.com"), false);
			notificationSystem.addEvent(now, List.of("def@gmail.com"), true);
			notificationSystem.addEvent(now + 100, List.of("ghi@gmail.com"), false);
			Thread.sleep(20000);
			notificationSystem.doStop();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
