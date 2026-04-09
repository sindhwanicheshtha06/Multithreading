package ThreadPool;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.LinkedList;

class Task
{
	private int id;
	public Task(int id)
	{
		this.id = id;
	}
	
	public void execute()
	{
		System.out.println("Task: "+this.id+" is executing");
	}
}

class BlockingQueue
{
	private Queue<Task> taskQueue;
	private int capacity;
	
	public BlockingQueue(int capacity)
	{
		this.taskQueue = new LinkedList<Task>();
		this.capacity = capacity;
	}
	
	public synchronized void enqueue(Task task) throws InterruptedException
	{
		while(taskQueue.size() == capacity)
		{
			wait();
		}
		this.taskQueue.add(task);
		notifyAll();
	}
	
	public synchronized Task dequeue() throws InterruptedException
	{
		while(taskQueue.size()==0)
		{
			wait();
		}
		Task nextElement = this.taskQueue.remove();
		notifyAll();
		return nextElement;
	}
}

class RunnableDemo implements Runnable
{
	private BlockingQueue taskQueue;
	private volatile boolean isStopped;
	
	public RunnableDemo(BlockingQueue taskQueue)
	{
		this.taskQueue = taskQueue;
		this.isStopped = false;
	}

	@Override
	public void run() {
		while(!isStopped)
		{
			Task nextTask;
			try {
				nextTask = this.taskQueue.dequeue();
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
		this.isStopped = true;
	}
}

class ThreadPoolDemo
{
	private List<Thread> workers;
	private RunnableDemo runnable;
	private BlockingQueue taskQueue;
	private boolean isStopped;
	
	public ThreadPoolDemo(int noOfWorkers, int noOfTasks)
	{
		this.isStopped = false;
		this.taskQueue = new BlockingQueue(noOfTasks);
		this.workers = new ArrayList<Thread>();
		this.runnable = new RunnableDemo(taskQueue);
		for(int i=0;i<noOfWorkers;i++)
		{
			Thread worker = new Thread(runnable);
			this.workers.add(worker);
			worker.start();
		}
	}
	
	public synchronized void addTask(Task task)
	{
		if(this.isStopped)
		{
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
		runnable.doStop();
		for(Thread worker: workers)
		{
			worker.interrupt();
		}
	}
}

public class ThreadPool {

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
