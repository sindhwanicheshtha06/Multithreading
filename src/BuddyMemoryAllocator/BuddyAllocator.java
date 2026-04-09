package BuddyMemoryAllocator;

import java.util.*;

class BuddyAllocatorImpl {
	// final long MAX_SIZE = 16L*1024*1024*1024;
	final long MAX_SIZE = 1024;
	List<Set<Long>> freeLists;
	Map<Long, Integer> offsetToOrderAllocated;
	final int MAX_ORDER;

	public BuddyAllocatorImpl() {
		this.freeLists = new ArrayList<>();
		this.offsetToOrderAllocated = new HashMap<>();
		this.MAX_ORDER = 64 - 1 - Long.numberOfLeadingZeros(MAX_SIZE);
		for (int i = 0; i <= this.MAX_ORDER; i++) {
			this.freeLists.add(new HashSet<>());
		}
		this.freeLists.get(this.MAX_ORDER).add(0L);
	}

	private int getRequiredOrder(long size) throws Exception {
		int order = 0, blockSize = 1;
		while (blockSize < size) {
			order++;
			blockSize = blockSize << 1;
			if (order > this.MAX_ORDER) {
				throw new Exception("Can't allocate block of this size");
			}
		}
		return order;
	}

	public long allocate(long size) throws Exception {
		int requiredOrder = this.getRequiredOrder(size);
		int availableOrder = requiredOrder;
		while (availableOrder <= this.MAX_ORDER && this.freeLists.get(availableOrder).isEmpty()) {
			availableOrder++;
		}
		if (availableOrder > this.MAX_ORDER) {
			throw new Exception("Can't allocate memory of this size");
		}
		long currOffset = this.freeLists.get(availableOrder).iterator().next();
		this.freeLists.get(availableOrder).remove(currOffset);
		while (availableOrder > requiredOrder) {
			availableOrder--;
			long buddyOffset = currOffset + (1L << availableOrder);
			this.freeLists.get(availableOrder).add(buddyOffset);
		}
		this.offsetToOrderAllocated.put(currOffset, requiredOrder);
		return currOffset;
	}

	public void free(long offset) {
		int order = this.offsetToOrderAllocated.get(offset);
		this.offsetToOrderAllocated.remove(offset);
		long offsetToFree = offset;
		while (order < this.MAX_ORDER) {
			long buddyOffset = offsetToFree ^ (1L << order);
			if (!this.freeLists.get(order).contains(buddyOffset)) {
				break;
			}

			this.freeLists.get(order).remove(buddyOffset);
			order++;
			offsetToFree = Math.min(offsetToFree, buddyOffset);
		}
		this.freeLists.get(order).add(offsetToFree);
	}

	public void printFreeLists() {
		for (int i = 0; i <= this.MAX_ORDER; i++) {
			if (!this.freeLists.get(i).isEmpty()) {
				Set<Long> offsets = this.freeLists.get(i);
				Iterator<Long> offsetIterator = offsets.iterator();
				while (offsetIterator.hasNext()) {
					System.out.print(offsetIterator.next() + " ");
				}
			}
		}
		System.out.println();
	}
}

public class BuddyAllocator {
	public static void main(String[] args) throws Exception {
		BuddyAllocatorImpl allocator = new BuddyAllocatorImpl();
		allocator.printFreeLists();
		long offset1 = allocator.allocate(100L);
		allocator.printFreeLists();
		long offset2 = allocator.allocate(200L);
		allocator.printFreeLists();
		allocator.free(offset1);
		allocator.printFreeLists();
		allocator.free(offset2);
		allocator.printFreeLists();
	}
}
