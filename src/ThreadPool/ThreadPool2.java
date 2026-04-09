package ThreadPool;
import java.util.List;
import java.util.ArrayList;
import java.util.Queue;
import java.util.LinkedList;

class Task2
{
	private int id;
	
	public Task2(int id)
	{
		this.id = id;
	}
	
	public void execute()
	{
		System.out.println("Executing task "+this.id);
	}
}

class BlockingQueue2
{
	private Queue<Task2> taskQueue;
	private int capacity;
	
	public BlockingQueue2(int capacity)
	{
		this.taskQueue = new LinkedList<Task2>();
		this.capacity = capacity;
	}
	
	public synchronized void enqueue(Task2 task) throws InterruptedException
	{
		while(this.taskQueue.size()== this.capacity)
		{
			wait();
		}
		this.taskQueue.add(task);
		notifyAll();
	}
	
	public synchronized Task2 dequeue() throws InterruptedException
	{
		while(this.taskQueue.size() == 0)
		{
			wait();
		}
		Task2 nextTask = this.taskQueue.remove();
		notifyAll();
		return nextTask;
	}
}

class ThreadPoolRunnable implements Runnable
{
	
	private BlockingQueue2 taskQueue;
	private volatile boolean isStopped;
	
	public ThreadPoolRunnable(BlockingQueue2 taskQueue)
	{
		this.taskQueue = taskQueue;
		this.isStopped = false;
	}

	@Override
	public void run() {
		while(!isStopped)
		{
			try {
				Task2 nextTask = this.taskQueue.dequeue();
				try {
					nextTask.execute();
				} catch (Exception e) {
					e.printStackTrace();
				}
			} catch (InterruptedException e) {
				break;
			}
		}
	}
	
	public void doStop()
	{
		this.isStopped  = true;
	}
	
}

class ThreadPoolDemo2
{
	private List<Thread> workers;
	private BlockingQueue2 taskQueue;
	private ThreadPoolRunnable runnable;
	private boolean isStopped;
	
	public ThreadPoolDemo2(int workers, int queueCapacity)
	{
		this.taskQueue = new BlockingQueue2(queueCapacity);
		this.runnable = new ThreadPoolRunnable(this.taskQueue);
		this.workers = new ArrayList<Thread>();
		for(int i=0;i<workers;i++)
		{
			Thread worker = new Thread(this.runnable);
			this.workers.add(worker);
			worker.start();
		}
	}
	
	public synchronized void addTask(Task2 task)
	{
		if(isStopped)
		{
			// throw exception
			return;
		}
		try {
			this.taskQueue.enqueue(task);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}
	
	public synchronized void doStop()
	{
		this.isStopped = true;
		this.runnable.doStop();
		for(Thread worker:this.workers)
		{
			worker.interrupt();
		}
	}
}

public class ThreadPool2 {

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
