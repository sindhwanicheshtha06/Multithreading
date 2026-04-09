package SlidingWindowRequestCounter;

import java.util.*;
import java.util.concurrent.*;

class IpCounter {
	private int[] count;
	private int[] timestamp;

	public IpCounter(int windowSize) {
		this.count = new int[windowSize];
		this.timestamp = new int[windowSize];
	}

	public int getTimestamp(int index) {
		return timestamp[index];
	}

	public void incCount(int index) {
		this.count[index]++;
	}

	public void resetCount(int index) {
		this.count[index] = 0;
	}

	public int getCount(int index) {
		return this.count[index];
	}

	public void updateTimestamp(int index, int timestamp) {
		this.timestamp[index] = timestamp;
	}
}

class SlidingWindowRequestCounterImpl {

	static final int windowSize = 60; // 60 seconds

	private Map<String, IpCounter> requestsCounterByIp;
	private IpCounter totalRequests;

	public SlidingWindowRequestCounterImpl() {
		this.requestsCounterByIp = new ConcurrentHashMap<>();
		this.totalRequests = new IpCounter(windowSize);
	}

	public void addRequest(String ipAddress, int timestamp) {
		int index = this.getIndexByTimestamp(timestamp);
		this.addRequestToIpCounter(this.totalRequests, index, timestamp);
		IpCounter currIpCounter = this.requestsCounterByIp.computeIfAbsent(ipAddress, k -> new IpCounter(windowSize));
		this.addRequestToIpCounter(currIpCounter, index, timestamp);

	}

	private int getIndexByTimestamp(int timestamp) {
		return timestamp % windowSize;
	}

	private void addRequestToIpCounter(IpCounter counter, int index, int timestamp) {
		synchronized (counter) {
			int currentTimestamp = counter.getTimestamp(index);
			if (currentTimestamp != timestamp) {
				counter.resetCount(index);
			}
			counter.incCount(index);
			counter.updateTimestamp(index, timestamp);
		}
	}

	public int queryNoOfRequests(String ipAddress, int currentTimestamp, int lastXSeconds) {
		IpCounter counter = this.requestsCounterByIp.get(ipAddress);
		if (counter == null) {
			return 0;
		}
		return this.computeTotalRequest(counter, currentTimestamp, lastXSeconds);
	}

	public int queryNoOfRequests(int currentTimestamp, int lastXSeconds) {
		return computeTotalRequest(this.totalRequests, currentTimestamp, lastXSeconds);
	}

	private int computeTotalRequest(IpCounter ipCounter, int currTime, int lastXSecs) {
		int startTime = currTime - lastXSecs + 1;
		int endTime = currTime;
		int requestCount = 0;
		synchronized (ipCounter) {
			for (int i = startTime; i <= endTime; i++) {
				int idx = i % windowSize;
				if (ipCounter.getTimestamp(idx) == i) {
					requestCount += ipCounter.getCount(idx);
				}
			}
		}
		return requestCount;
	}
}

public class SlidingWindowRequestCounter {
	public static void main(String[] args) {
		SlidingWindowRequestCounterImpl slidingWindow = new SlidingWindowRequestCounterImpl();
		slidingWindow.addRequest("1", 1);
		slidingWindow.addRequest("2", 2);
		slidingWindow.addRequest("3", 3);
		slidingWindow.addRequest("4", 4);
		slidingWindow.addRequest("5", 5);
		slidingWindow.addRequest("6", 6);
		System.out.println(slidingWindow.queryNoOfRequests(10, 6));
		System.out.println(slidingWindow.queryNoOfRequests(11, 11));
		System.out.println(slidingWindow.queryNoOfRequests("1",11,11));
	}
}
