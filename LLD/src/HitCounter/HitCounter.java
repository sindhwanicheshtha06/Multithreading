package HitCounter;

import java.util.*;

class HitCount {
	private long timestamp;
	private int count;

	public HitCount(long timestamp) {
		this.timestamp = timestamp;
		this.count = 1;
	}

	public void incCount() {
		this.count++;
	}

	public long getTimestamp() {
		return this.timestamp;
	}

	public int getCount() {
		return this.count;
	}
}

class HitCounterService {
	private Deque<HitCount> hitCounts;
	private int totalCount;

	public HitCounterService() {
		this.hitCounts = new ArrayDeque<>();
		this.totalCount = 0;
	}

	public void recordClick(long timestamp) {
		this.cleanUpOldClicks(timestamp);
		this.totalCount++;
		if (!this.hitCounts.isEmpty() && this.hitCounts.peekLast().getTimestamp() == timestamp) {
			this.hitCounts.peekLast().incCount();
			return;
		}
		this.hitCounts.add(new HitCount(timestamp));
	}

	public int getRecentClicks(long timestamp) {
		this.cleanUpOldClicks(timestamp);
		return this.totalCount;
	}

	private void cleanUpOldClicks(long timestamp) {
		while (!this.hitCounts.isEmpty() && this.hitCounts.peekFirst().getTimestamp() <= timestamp - 300) {
			this.totalCount -= this.hitCounts.peekFirst().getCount();
			this.hitCounts.remove();
		}
	}
}

class HitCounterController {
	private HitCounterService counterService;

	public HitCounterController(HitCounterService counterService) {
		this.counterService = counterService;
	}

	public void recordClick(int timestamp) {
		this.counterService.recordClick(timestamp);
	}

	public int getRecentClicks(int timestamp) {
		return this.counterService.getRecentClicks(timestamp);
	}
}

public class HitCounter {

}
