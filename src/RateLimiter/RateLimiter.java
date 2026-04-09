package RateLimiter;

import java.util.*;

class TokenBucket {
	private final int refillRatePerSec;
	private final int maxBucketCapacity;
	private double tokens;
	private Long lastRefillTimestamp;

	public TokenBucket(int refillRatePerSec, int maxBucketCapacity) {
		this.refillRatePerSec = refillRatePerSec;
		this.maxBucketCapacity = maxBucketCapacity;
		this.tokens = (maxBucketCapacity) * 1.0;
		this.lastRefillTimestamp = null;
	}

	private void refillIfRequired() {
		if (lastRefillTimestamp == null) {
			lastRefillTimestamp = System.nanoTime();
		} else {
			long currTime = System.nanoTime();
			long nanoSecsPassed = (currTime - this.lastRefillTimestamp);
			double refillCount = (this.refillRatePerSec * nanoSecsPassed) / 1000000000.0;
			tokens = Math.min(this.maxBucketCapacity, this.tokens + refillCount);
			lastRefillTimestamp = currTime;
		}
	}

	public synchronized boolean isRequestAllowed() {
		this.refillIfRequired();
		if (this.tokens >= 1) {
			this.tokens -= 1;
			return true;
		}
		return false;
	}
}

class RateLimiterImpl {

	private Map<Integer, TokenBucket> userTokenBuckets;
	private final int refillRatePerSec;
	private final int maxBucketCapacity;

	public RateLimiterImpl(int refillRatePerSec, int maxBucketCapacity) {
		this.userTokenBuckets = new HashMap<>();
		this.refillRatePerSec = refillRatePerSec;
		this.maxBucketCapacity = maxBucketCapacity;
	}

	public boolean isRequestAllowed(int userId) {
		TokenBucket tokenBucket;
		synchronized (this.userTokenBuckets) {
			if (!this.userTokenBuckets.containsKey(userId)) {
				this.userTokenBuckets.put(userId, new TokenBucket(this.refillRatePerSec, this.maxBucketCapacity));
			}
			tokenBucket = this.userTokenBuckets.get(userId);
		}
		return tokenBucket.isRequestAllowed();
	}

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}

public class RateLimiter {
	public static void main(String[] args) throws InterruptedException {
		RateLimiterImpl rateLimiter = new RateLimiterImpl(2, 5);
		System.out.println(rateLimiter.isRequestAllowed(1));
		System.out.println(rateLimiter.isRequestAllowed(1));
		System.out.println(rateLimiter.isRequestAllowed(1));
		System.out.println(rateLimiter.isRequestAllowed(1));
		System.out.println(rateLimiter.isRequestAllowed(1));
		System.out.println(rateLimiter.isRequestAllowed(1));
		Thread.sleep(1000);
		System.out.println(rateLimiter.isRequestAllowed(2));
		System.out.println(rateLimiter.isRequestAllowed(3));
		System.out.println(rateLimiter.isRequestAllowed(4));
		System.out.println(rateLimiter.isRequestAllowed(5));
		System.out.println(rateLimiter.isRequestAllowed(2));
		System.out.println(rateLimiter.isRequestAllowed(2));
		System.out.println(rateLimiter.isRequestAllowed(2));
		System.out.println(rateLimiter.isRequestAllowed(2));
		Thread.sleep(1000);
		System.out.println(rateLimiter.isRequestAllowed(2));
		System.out.println(rateLimiter.isRequestAllowed(2));
	}
}
