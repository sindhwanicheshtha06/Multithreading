package BlockingQueue;
import java.util.LinkedList;
import java.util.Queue;

/*
 * This is a classic producer–consumer problem implemented as a bounded blocking queue.
The queue is shared by multiple producer and consumer threads, so access to it must be synchronized.
When a producer tries to enqueue and the queue is full, it waits. Similarly, when a consumer tries to dequeue and the queue is empty, 
it waits.I use while loops around wait() to handle spurious wake ups and re-check the condition after waking.
After enqueueing or dequeueing, I call notifyAll() to wake up any waiting threads, since both producers and consumers may be blocked.
This ensures thread safety, avoids busy waiting, and enforces capacity constraints correctly.”
 */

public class BlockingQueue {
	
	private Queue<Integer> blockingQueue;
	private int capacity;
	
	public BlockingQueue(int capacity)
	{
		this.blockingQueue = new LinkedList<Integer>();
		this.capacity = capacity;
	}
	
	public synchronized void enqueue(int item)
	{
		while(this.blockingQueue.size() == capacity)
		{
			try {
				wait();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		this.blockingQueue.add(item);
		this.notifyAll();
	}
	
	public synchronized int dequeue()
	{
		while(this.blockingQueue.size() == 0)
		{
			try {
				wait();
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		int item = this.blockingQueue.remove();
		this.notifyAll();
		return item;
	}
}
