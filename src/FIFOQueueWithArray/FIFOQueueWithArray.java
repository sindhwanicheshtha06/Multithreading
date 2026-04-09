package FIFOQueueWithArray;

class Node {
	private int val;
	private int nextIdx;
	private int currIdx;

	public Node(int currIdx, int nextIdx) {
		this.val = -1;
		this.currIdx = currIdx;
		this.nextIdx = nextIdx;
	}

	public int getNextIdx() {
		return nextIdx;
	}

	public void setVal(int val) {
		this.val = val;
	}

	public void setNext(int idx) {
		this.nextIdx = idx;
	}

	public int getCurrIdx() {
		return this.currIdx;
	}

	public int getVal() {
		return this.val;
	}
}

class QueueFullException extends Exception {

	private static final long serialVersionUID = 1L;

}

class QueueEmptyException extends Exception {

	private static final long serialVersionUID = 1L;

}

class FIFOQueueWithArrayImpl {

	private Node[] FIFODoubleQueue;
	private Node[] heads;
	private Node[] tails;
	private Node freeHead;
	private Object[] monitors;

	public FIFOQueueWithArrayImpl(int size) {
		if (size < 0) {
			throw new IllegalArgumentException();
		}
		this.FIFODoubleQueue = new Node[size];
		for (int i = 0; i < size; i++) {
			if (i == size - 1) {
				this.FIFODoubleQueue[i] = new Node(i, -1);
			} else {
				this.FIFODoubleQueue[i] = new Node(i, i + 1);
			}

		}
		this.heads = new Node[2];
		this.tails = new Node[2];
		this.freeHead = this.FIFODoubleQueue[0];
		this.monitors = new Object[3];
		for (int i = 0; i < 3; i++) {
			monitors[i] = new Object();
		}
	}

	private void validateQueueId(int queueId) {
		if (queueId < 1 || queueId > 2) {
			throw new IllegalArgumentException();
		}
		return;
	}

	public void enqueue(int queueId, int element) throws QueueFullException {
		validateQueueId(queueId);
		Node nextFreeSlot = getNextFreeSlot();
		int currIdx = nextFreeSlot.getCurrIdx();
		nextFreeSlot.setVal(element);
		nextFreeSlot.setNext(-1);
		synchronized (this.monitors[queueId - 1]) {
			if (this.tails[queueId - 1] == null) {
				this.heads[queueId - 1] = nextFreeSlot;
			} else {
				this.tails[queueId - 1].setNext(currIdx);
			}
			this.tails[queueId - 1] = nextFreeSlot;
		}
	}

	public int dequeue(int queueId) throws QueueEmptyException {
		validateQueueId(queueId);
		Node nodeToBeRemoved;
		synchronized (this.monitors[queueId - 1]) {
			if (this.heads[queueId - 1] == null) {
				throw new QueueEmptyException();
			}
			nodeToBeRemoved = this.heads[queueId - 1];
			int nextIdx = nodeToBeRemoved.getNextIdx();
			if (nextIdx == -1) {
				this.heads[queueId - 1] = null;
				this.tails[queueId - 1] = null;
			} else {
				this.heads[queueId - 1] = this.FIFODoubleQueue[nextIdx];
			}
		}
		int removedVal = nodeToBeRemoved.getVal();
		addToFreeList(nodeToBeRemoved);
		return removedVal;
	}

	private void addToFreeList(Node node) {
		synchronized (this.monitors[2]) {
			if (freeHead == null) {
				node.setNext(-1);
			} else {
				node.setNext(freeHead.getCurrIdx());
			}
			freeHead = node;
		}
	}

	private Node getNextFreeSlot() throws QueueFullException {
		Node nextFreeNode;
		synchronized (this.monitors[2]) {
			if (freeHead == null) {
				throw new QueueFullException();
			}
			nextFreeNode = freeHead;
			int nextIdx = freeHead.getNextIdx();
			if (nextIdx == -1) {
				freeHead = null;
			} else {
				freeHead = this.FIFODoubleQueue[freeHead.getNextIdx()];
			}
		}
		return nextFreeNode;
	}

}

public class FIFOQueueWithArray {

	public static void main(String[] args) {
		FIFOQueueWithArrayImpl fifoQueue = new FIFOQueueWithArrayImpl(10);
		try {
			fifoQueue.enqueue(2, 0);
			fifoQueue.enqueue(1, 1);
			fifoQueue.enqueue(2, 2);
			fifoQueue.enqueue(1, 3);
			fifoQueue.enqueue(2, 4);
			fifoQueue.enqueue(1, 5);
			fifoQueue.enqueue(2, 6);
			fifoQueue.enqueue(1, 7);
			fifoQueue.enqueue(2, 8);
			fifoQueue.enqueue(1, 9);
			System.out.println(fifoQueue.dequeue(2));
			System.out.println(fifoQueue.dequeue(1));
			System.out.println(fifoQueue.dequeue(2));
			System.out.println(fifoQueue.dequeue(1));
			fifoQueue.enqueue(2, 10);
			fifoQueue.enqueue(1, 11);
			fifoQueue.enqueue(2, 12);
			fifoQueue.enqueue(1, 13);
			fifoQueue.enqueue(1, 14);
		} catch (QueueFullException e) {
			System.out.println("Queue full");
		} catch (QueueEmptyException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
}