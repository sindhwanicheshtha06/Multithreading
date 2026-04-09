package DistributedScheduler;

import java.util.concurrent.atomic.*;
import java.util.*;

class Task {

	private int seqNo;

	public void setSeqNo(int seqNo) {
		this.seqNo = seqNo;
	}

	public int getSeqNo() {
		return this.seqNo;
	}

	public void doWork() {
	}
}

class BlockingQueue {

	private Deque<Task> deque;

	public BlockingQueue() {
		this.deque = new LinkedList<>();
	}

	public synchronized void enqueue(Task task) {
		this.deque.add(task);
		notifyAll();
	}

	public synchronized Task peekFirst() throws InterruptedException {
		while (this.deque.size() == 0) {
			wait();
		}
		return this.deque.peekFirst();
	}

	public synchronized Task removeTaskFromHead() throws InterruptedException {
		while (this.deque.size() == 0) {
			wait();
		}
		return this.deque.removeFirst();
	}

	public synchronized int getSize() {
		return this.deque.size();
	}

	public synchronized Task removeTaskFromTail() throws InterruptedException {
		while (this.deque.size() == 0) {
			wait();
		}
		return this.deque.removeLast();
	}

	public synchronized Task peekTaskFromTail() throws InterruptedException {
		while (this.deque.size() == 0) {
			wait();
		}
		return this.deque.peekLast();
	}
}

class NextTaskState {
	private volatile int nextTaskToStart;

	public NextTaskState(int nextTaskToStart) {
		this.nextTaskToStart = nextTaskToStart;
	}

	public void updateNextTaskState(int nextTaskToStart) {
		this.nextTaskToStart = nextTaskToStart;
	}

	public int getNextTaskToStart() {
		return this.nextTaskToStart;
	}
}

class WorkerRunnable implements Runnable {

	private StopSignal stopSignal;
	private BlockingQueue taskQueue;
	private NextTaskState nextTaskState;

	public WorkerRunnable(StopSignal stopSignal, BlockingQueue taskQueue, NextTaskState nextTaskState) {
		this.stopSignal = stopSignal;
		this.taskQueue = taskQueue;
		this.nextTaskState = nextTaskState;
	}

	@Override
	public void run() {
		while (!(this.stopSignal.isStopped() && this.taskQueue.getSize() == 0)) {
			try {
				Task nextTask = this.taskQueue.peekFirst();
				int seqNo = nextTask.getSeqNo();
				synchronized (this.nextTaskState) {
					while (this.nextTaskState.getNextTaskToStart() != seqNo) {
						this.nextTaskState.wait();
					}
				}
				synchronized (this.taskQueue) {
					nextTask = this.taskQueue.peekFirst();
					if (nextTask.getSeqNo() == seqNo) {
						nextTask = this.taskQueue.removeTaskFromHead();
					} else {
						continue;
					}
				}
				synchronized (this.nextTaskState) {
					this.nextTaskState.updateNextTaskState(seqNo + 1);
					this.nextTaskState.notifyAll();
				}
				try {
					nextTask.doWork();
				} catch (Exception e) {

				}
			} catch (InterruptedException e) {

			}
		}
	}

}

class RebalanceRunnable implements Runnable {

	public Map<Integer, BlockingQueue> nodeQueues;
	private StopSignal stopSignal;
	private NextTaskState nextTaskState;

	public RebalanceRunnable(Map<Integer, BlockingQueue> nodeQueues, StopSignal stopSignal,
			NextTaskState nextTaskState) {
		this.nodeQueues = nodeQueues;
		this.stopSignal = stopSignal;
		this.nextTaskState = nextTaskState;
	}

	private Integer findNodeWithMaxWork() {
		int maxTasks = 0;
		Integer nodeId = -1;
		for (Integer node : this.nodeQueues.keySet()) {
			if (this.nodeQueues.get(node).getSize() > maxTasks) {
				maxTasks = this.nodeQueues.get(node).getSize();
				nodeId = node;
			}
		}
		return nodeId;
	}

	private Integer findNodeWithMinWork() {
		int minTasks = Integer.MAX_VALUE;
		Integer nodeId = -1;
		for (Integer node : this.nodeQueues.keySet()) {
			if (this.nodeQueues.get(node).getSize() < minTasks) {
				minTasks = this.nodeQueues.get(node).getSize();
				nodeId = node;
			}
		}
		return nodeId;
	}

	@Override
	public void run() {
		while (!this.stopSignal.isStopped()) {
			try {
				Thread.sleep(10000);
			} catch (InterruptedException e) {

			}
			Integer maxWorkNode = this.findNodeWithMaxWork();
			Integer minWorkNode = this.findNodeWithMinWork();
			int maxTasks = nodeQueues.get(maxWorkNode).getSize();
			int minTasks = nodeQueues.get(minWorkNode).getSize();
			if (maxTasks - minTasks > 5) {
				BlockingQueue maxWorkQueue = this.nodeQueues.get(maxWorkNode);
				BlockingQueue minWorkQueue = this.nodeQueues.get(minWorkNode);
				try {
					synchronized (maxWorkQueue) {
						Task task = maxWorkQueue.peekTaskFromTail();
						if (task.getSeqNo() > this.nextTaskState.getNextTaskToStart()) {
							task = maxWorkQueue.removeTaskFromTail();
							minWorkQueue.enqueue(task);
						}
					}
				} catch (InterruptedException e) {
					if (this.stopSignal.isStopped()) {
						return;
					}
				}
			}

		}
	}

}

class StopSignal {
	private volatile boolean isStopped;

	public StopSignal() {
		this.isStopped = false;
	}

	public void setStop() {
		this.isStopped = true;
	}

	public boolean isStopped() {
		return this.isStopped;
	}
}

class ShutdownException extends Exception {

	private static final long serialVersionUID = 1L;

}

class DistributedScheduler {

	public AtomicInteger globalSeqNo;
	private int noOfNodes;
	public Map<Integer, BlockingQueue> nodeQueues;
	private List<WorkerRunnable> runnables;
	private List<Thread> workers;
	private StopSignal stopSignal;
	private RebalanceRunnable rebalanceRunnable;
	private Thread rebalanceWorker;
	private NextTaskState nextTaskState;

	public DistributedScheduler(int noOfNodes) {
		this.nodeQueues = new HashMap<>();
		this.runnables = new ArrayList<>();
		this.workers = new ArrayList<>();
		this.noOfNodes = noOfNodes;
		this.globalSeqNo = new AtomicInteger(0);
		this.stopSignal = new StopSignal();
		this.nextTaskState = new NextTaskState(1);
		this.initializeNodes();
		this.initializeWorkers();
	}

	private void initializeWorkers() {
		for (int i = 0; i < noOfNodes; i++) {
			WorkerRunnable runnable = new WorkerRunnable(stopSignal, this.nodeQueues.get(i), this.nextTaskState);
			Thread worker = new Thread(runnable);
			this.runnables.add(runnable);
			this.workers.add(worker);
		}
		this.rebalanceRunnable = new RebalanceRunnable(this.nodeQueues, this.stopSignal, this.nextTaskState);
		this.rebalanceWorker = new Thread(this.rebalanceRunnable);
	}

	private void initializeNodes() {
		for (int i = 0; i < noOfNodes; i++) {
			BlockingQueue nodeQueue = new BlockingQueue();
			this.nodeQueues.put(i, nodeQueue);
		}
	}

	public void sumbitTask(Task task, int nodeId) throws ShutdownException {
		boolean isStopped = this.stopSignal.isStopped();
		if (isStopped) {
			throw new ShutdownException();
		}
		int seqNo = this.globalSeqNo.addAndGet(1);
		task.setSeqNo(seqNo);
		BlockingQueue nodeQueue = this.nodeQueues.get(nodeId);
		nodeQueue.enqueue(task);
	}

	public void doStop() {
		this.stopSignal.setStop();
		for (Thread worker : workers) {
			worker.interrupt();
		}
		this.rebalanceWorker.interrupt();
	}

	public void start() {
		for (Thread worker : workers) {
			worker.start();
		}
		this.rebalanceWorker.start();
	}
}