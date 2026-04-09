package RateLimiterLeakyBucket;

import java.util.*;

interface IRequest {
	void process();
}

class Request implements IRequest {

	private int id;

	public Request(int id) {
		this.id = id;
	}

	@Override
	public void process() {
		System.out.println("Processing request " + this.id);
	}

}

class BlockingQueue<T> {

	private Queue<T> requests;
	private int capacity;

	public BlockingQueue(int capacity) {
		this.requests = new LinkedList<>();
		this.capacity = capacity;
	}

	public synchronized void enqueue(T task) throws InterruptedException {
		while (this.requests.size() == this.capacity) {
			wait();
		}
		this.requests.add(task);
		this.notifyAll();
	}

	public synchronized T dequeue() throws InterruptedException {
		while (this.requests.isEmpty()) {
			wait();
		}
		this.notifyAll();
		return this.requests.remove();
	}
}

class RequestRunnable implements Runnable {

	private BlockingQueue<IRequest> requests;
	private int leakRatePerSec;

	public RequestRunnable(BlockingQueue<IRequest> requestQueue, int leakRatePerSec) {
		this.requests = requestQueue;
		this.leakRatePerSec = leakRatePerSec;
	}

	@Override
	public void run() {
		while (true) {
			try {
				long startTime = System.currentTimeMillis();
				IRequest request = this.requests.dequeue();
				request.process();
				long timeElapsed = System.currentTimeMillis() - startTime;
				long waitingTime = Math.max(this.leakRatePerSec * 1000 - timeElapsed, 0);
				Thread.sleep(waitingTime);
			} catch (InterruptedException e) {
			}
		}
	}

}

class RateLimiterLeakyBucketImpl {

	private int capacity;
	private int leakRatePerSec;
	private BlockingQueue<IRequest> requestQueue;
	private RequestRunnable requestRunnable;
	private Thread processor;

	public RateLimiterLeakyBucketImpl(int capacity, int leakRatePerSec) {
		this.capacity = capacity;
		this.leakRatePerSec = leakRatePerSec;
		this.requestQueue = new BlockingQueue<IRequest>(this.capacity);
		this.requestRunnable = new RequestRunnable(this.requestQueue, this.leakRatePerSec);
		this.processor = new Thread(this.requestRunnable);
		this.processor.start();
	}

	public void processRequest(IRequest r) {
		try {
			this.requestQueue.enqueue(r);
		} catch (InterruptedException e) {
		}
	}
}

public class RateLimiterLeakyBucket {
	public static void main(String[] args) {
		RateLimiterLeakyBucketImpl rateLimiter = new RateLimiterLeakyBucketImpl(10, 1);
		rateLimiter.processRequest(new Request(1));
		rateLimiter.processRequest(new Request(2));
		rateLimiter.processRequest(new Request(3));
		rateLimiter.processRequest(new Request(4));
		rateLimiter.processRequest(new Request(5));
		rateLimiter.processRequest(new Request(6));
		rateLimiter.processRequest(new Request(7));
		rateLimiter.processRequest(new Request(8));
		rateLimiter.processRequest(new Request(9));
		rateLimiter.processRequest(new Request(10));
	}
}