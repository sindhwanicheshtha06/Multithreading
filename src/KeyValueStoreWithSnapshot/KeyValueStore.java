package KeyValueStoreWithSnapshot;

import java.util.*;

class VersionedValue {
	private int value;
	private int snapId;

	public VersionedValue(int value, int snapId) {
		this.value = value;
		this.snapId = snapId;
	}

	public int getValue() {
		return this.value;
	}

	public int getSnapId() {
		return this.snapId;
	}

	public void updateValue(int value) {
		this.value = value;
	}
}

class KeyValueStoreImpl {

	private Map<Integer, List<VersionedValue>> keyValueStoreWithSn;
	private int globalSnapCounter;
	private Set<Integer> deletedSnaps;

	public KeyValueStoreImpl() {
		this.keyValueStoreWithSn = new HashMap<>();
		this.globalSnapCounter = 0;
		this.deletedSnaps = new HashSet<>();
	}

	public int get(int key) {
		if (!this.keyValueStoreWithSn.containsKey(key)) {
			return -1;
		}
		List<VersionedValue> values = this.keyValueStoreWithSn.get(key);
		return values.get(values.size() - 1).getValue();
	}

	public int get(int key, int snapId) {
		if (this.deletedSnaps.contains(snapId)) {
			// throw error
			return -1;
		}
		if (!this.keyValueStoreWithSn.containsKey(key)) {
			return -1;
		}
		List<VersionedValue> valueList = this.keyValueStoreWithSn.get(key);
		int left = 0, right = valueList.size() - 1;
		int value = -1;
		while (left <= right) {
			int mid = left + (right - left) / 2;
			if (valueList.get(mid).getSnapId() <= snapId) {
				value = valueList.get(mid).getValue();
				left = mid + 1;
			} else {
				right = mid - 1;
			}
		}
		return value;
	}

	public void put(int key, int value) {
		if (!this.keyValueStoreWithSn.containsKey(key)) {
			this.keyValueStoreWithSn.put(key, new ArrayList<>());
		}
		List<VersionedValue> valueList = this.keyValueStoreWithSn.get(key);
		if (valueList.size() == 0 || valueList.get(valueList.size() - 1).getSnapId() < this.globalSnapCounter) {
			valueList.add(new VersionedValue(value, this.globalSnapCounter));
		} else {
			valueList.get(valueList.size() - 1).updateValue(value);
		}
	}

	public void delete(int key) {
		if (this.keyValueStoreWithSn.containsKey(key)) {
			List<VersionedValue> valueList = this.keyValueStoreWithSn.get(key);
			valueList.remove(valueList.size() - 1);
		}
		// throw error if key doesn't exist
	}

	public int takeSnapshot() {
		return this.globalSnapCounter++;
	}

	public void deleteSnapshot(int snapId) {
		this.deletedSnaps.add(snapId);
	}

	// will be run by a scheduled job
	public void deleteStaleSnapshots() {
		for (Integer key : this.keyValueStoreWithSn.keySet()) {
			List<VersionedValue> valueList = this.keyValueStoreWithSn.get(key);
			for (VersionedValue value : valueList) {
				if (this.deletedSnaps.contains(value.getSnapId())) {
					// check if safely deleted
				}
			}
		}
	}
}

public class KeyValueStore {
	public static void main(String[] args) {
		KeyValueStoreImpl keyValueStore = new KeyValueStoreImpl();
		keyValueStore.put(1, 10);
		keyValueStore.put(2, 20);
		keyValueStore.put(3, 30);
		keyValueStore.put(4, 40);
		keyValueStore.put(4, 400);
		int snap1 = keyValueStore.takeSnapshot();
		keyValueStore.put(1, 100);
		keyValueStore.put(2, 200);
		keyValueStore.put(3, 300);
		keyValueStore.put(4, 4000);
		System.out.println(keyValueStore.get(1));
		System.out.println(keyValueStore.get(2));
		System.out.println(keyValueStore.get(3));
		System.out.println(keyValueStore.get(4));
		System.out.println(keyValueStore.get(1, snap1));
		System.out.println(keyValueStore.get(2, snap1));
		System.out.println(keyValueStore.get(3, snap1));
		System.out.println(keyValueStore.get(4, snap1));
		keyValueStore.deleteSnapshot(snap1);
	}
}
