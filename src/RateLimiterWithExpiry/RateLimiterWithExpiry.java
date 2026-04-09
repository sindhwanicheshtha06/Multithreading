package RateLimiterWithExpiry;

import java.util.*;

class Request {
	private long expiryTime;

	public Request(long expiryTime) {
		this.expiryTime = expiryTime;
	}

	public long getExpiryTime() {
		return this.expiryTime;
	}
}

class RateLimiterWithExpiryImpl {

	private int capacity;
	private PriorityQueue<Request> requestsByExpiryTime;

	public RateLimiterWithExpiryImpl(int capacity) {
		this.capacity = capacity;
		this.requestsByExpiryTime = new PriorityQueue<>(new Comparator<>() {

			@Override
			public int compare(Request o1, Request o2) {
				return Long.compare(o1.getExpiryTime(), o2.getExpiryTime());
			}

		});
	}

	private void cleanExpiredRequests() {
		while (!this.requestsByExpiryTime.isEmpty()) {
			Request r1 = this.requestsByExpiryTime.peek();
			long timeNow = System.currentTimeMillis();
			if (r1.getExpiryTime() < timeNow) {
				this.requestsByExpiryTime.remove();
				continue;
			}
			break;
		}
	}

	public synchronized boolean canAccept(Request r1) {
		this.cleanExpiredRequests();
		if (this.requestsByExpiryTime.size() < this.capacity) {
			this.requestsByExpiryTime.add(r1);
			return true;
		}
		return false;
	}
}

public class RateLimiterWithExpiry {
	public static void main(String[] args) {
		RateLimiterWithExpiryImpl rateLimiter = new RateLimiterWithExpiryImpl(10);
		long currTime = System.currentTimeMillis();
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
		System.out.println(rateLimiter.canAccept(new Request(currTime+1000)));
	}
}
