package CustomHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class Entry {
	private String key;
	private String value;
	private Entry next;

	public Entry(String key, String value) {
		this.key = key;
		this.value = value;
	}

	public String getKey() {
		return this.key;
	}

	public String getValue() {
		return this.value;
	}

	public Entry getNextEntry() {
		return this.next;
	}

	public void setNextEntry(Entry next) {
		this.next = next;
	}

	public void setValue(String value) {
		this.value = value;
	}
}

class Bucket {
	private Entry firstEntry;

	public Bucket() {
	}

	public Entry getFirstEntry() {
		return this.firstEntry;
	}

	public boolean addEntry(String key, String value) {
		Entry traversal = this.firstEntry;
		Entry prev = null;
		while (traversal != null) {
			if (traversal.getKey().equals(key)) {
				traversal.setValue(value);
				return false;
			}
			prev = traversal;
			traversal = traversal.getNextEntry();
		}
		Entry newEntry = new Entry(key, value);
		if (prev == null) {
			this.firstEntry = newEntry;
			return true;
		}
		prev.setNextEntry(newEntry);
		return true;
	}

	public String getValue(String key) {
		Entry traversal = this.firstEntry;
		while (traversal != null) {
			if (traversal.getKey().equals(key)) {
				return traversal.getValue();
			}
			traversal = traversal.getNextEntry();
		}
		return "";
	}

	public String removeEntry(String key) {
		Entry traversal = this.firstEntry;
		Entry previous = null;
		Entry toBeRemoved = null;
		while (traversal != null) {
			if (traversal.getKey().equals(key)) {
				toBeRemoved = traversal;
				break;
			}
			previous = traversal;
			traversal = traversal.getNextEntry();
		}
		if (toBeRemoved == null) {
			return "";
		}
		if (previous == null) {
			this.firstEntry = this.firstEntry.getNextEntry();
			return toBeRemoved.getValue();
		}
		previous.setNextEntry(toBeRemoved.getNextEntry());
		return toBeRemoved.getValue();
	}
}

class MyHashMap {
	private Bucket[] buckets;
	private double minLoadFactor;
	private double maxLoadFactor;
	private int size;

	public MyHashMap(double minLoadFactor, double maxLoadFactor) {
		this.buckets = new Bucket[2];
		this.minLoadFactor = minLoadFactor;
		this.maxLoadFactor = maxLoadFactor;
		this.size = 0;
		this.initializeBuckets(this.buckets);
	}

	public void initializeBuckets(Bucket[] buckets) {
		for (int i = 0; i < buckets.length; i++) {
			buckets[i] = new Bucket();
		}
	}

	public void put(String key, String value) {
		int hash = this.getHashValue(key);
		int bucketIndex = hash % this.buckets.length;
		boolean added = this.buckets[bucketIndex].addEntry(key, value);
		if (added) {
			this.size++;
		}
		this.rehash();
	}

	public String get(String key) {
		int hash = this.getHashValue(key);
		int bucketIdx = hash % this.buckets.length;
		return this.buckets[bucketIdx].getValue(key);
	}

	public String remove(String key) {
		int hash = this.getHashValue(key);
		int bucketIdx = hash % this.buckets.length;
		String value = this.buckets[bucketIdx].removeEntry(key);
		if (!value.equals("")) {
			this.size--;
		}
		this.rehash();
		return value;
	}

	public List<String> getBucketKeys(int bucketIndex) {
		List<String> bucketKeys = new ArrayList<>();
		if (bucketIndex < 0 || bucketIndex >= this.buckets.length) {
			return bucketKeys;
		}
		Bucket bucket = this.buckets[bucketIndex];
		Entry entry = bucket.getFirstEntry();
		while (entry != null) {
			bucketKeys.add(entry.getKey());
			entry = entry.getNextEntry();
		}
		Collections.sort(bucketKeys);
		return bucketKeys;
	}

	public int size() {
		return this.size;
	}

	public int bucketsCount() {
		return this.buckets.length;
	}

	private double round2(double x) {
		return Math.round(x * 100.0) / 100.0;
	}

	private void resize(int newSize) {
		Bucket[] newBucket = new Bucket[newSize];
		this.initializeBuckets(newBucket);
		for (Bucket bucket : buckets) {
			Entry firstEntry = bucket.getFirstEntry();
			while (firstEntry != null) {
				String key = firstEntry.getKey();
				int hashValue = this.getHashValue(key);
				int bucketIdx = hashValue % newBucket.length;
				newBucket[bucketIdx].addEntry(key, firstEntry.getValue());
				firstEntry = firstEntry.getNextEntry();
			}
		}
		this.buckets = newBucket;
	}

	private void rehash() {
		double currLoadFactor = round2((double) this.size / this.buckets.length);
		while (currLoadFactor > this.maxLoadFactor) {
			this.resize(this.buckets.length * 2);
			currLoadFactor = round2((double) this.size / this.buckets.length);
		}
		while (currLoadFactor < this.minLoadFactor && this.buckets.length > 2) {
			this.resize(this.buckets.length / 2);
			currLoadFactor = round2((double) this.size / this.buckets.length);
		}
	}

	private int getHashValue(String key) {
		int keyLength = key.length();
		int charValueSum = 0;
		for (char ch : key.toCharArray()) {
			charValueSum += ch - 'a' + 1;
		}
		int hashKey = (keyLength * keyLength) + charValueSum;
		return hashKey;
	}
}

public class CustomHashMap {
	public static void main(String[] args) {
		MyHashMap map = new MyHashMap(0.25, 0.75);
		map.put("a", "one");
		map.put("bb", "two");
		System.out.println(map.get("a"));
		System.out.println(map.get("x"));
		map.put("a", "ONE");
		System.out.println(map.get("a"));
		System.out.println(map.remove("bb"));
		System.out.println(map.remove("bb"));
		System.out.println(map.size());
	}
}
