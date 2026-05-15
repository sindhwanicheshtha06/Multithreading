package JobScheduler;

import java.util.List;
import java.util.PriorityQueue;

class Task
{
	int delay;
	public void execute()
	{
		
	}
}

class BlockingQueue
{
	
}

class Worker
{
	public PriorityQueue<Task> allTasks;
	
	public void startWorker() throws InterruptedException
	{
		while(true)
		{
			while(allTasks.peek().delay> System.currentTimeMillis())
			{
				wait();
			}
			Task nextTask = allTasks.remove();
			nextTask.execute();
		}
	}
}

public class Scheduler {
    PriorityQueue<Task> allTasks;
    BlockingQueue executableTasks;
    List<Worker> workers;
    Worker scheduler;
	
	public void submit(Task task, int delay)
	{
		// notify the worker thread
	}
}
