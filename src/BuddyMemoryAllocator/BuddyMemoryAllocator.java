package BuddyMemoryAllocator;

import java.util.*;

/*
 * Buddy allocation trades memory efficiency for predictability.
It eliminates external fragmentation by enforcing power-of-two blocks, but introduces internal fragmentation.
Dynamic allocation does the opposite — better utilization but suffers from external fragmentation over time.

Buddy Memory Allocation – Explanation

Memory is managed in blocks of size 2^k

We maintain an array of free lists, where:

index k represents blocks of size 2^k

each free list stores the starting offsets of free blocks of that size

Initialization

If total memory is 2^34 bytes:

only freeList[34] contains offset 0

all other lists are empty

Allocation

Given a request of size S, compute:

k = ceil(log2(S))


If freeList[k] is empty:

find the next larger order j > k

Take a block from freeList[j]

Repeatedly split:

split size 2^j → two blocks of size 2^(j-1)

put one half back into freeList[j-1]

Continue until order k is reached

Allocate the block and record (offset, order)

Free

Look up the block’s order from allocated metadata

Compute buddy offset:

buddy = offset ^ (1 << order)


If buddy exists in freeList[order]:

remove buddy

merge into parent block

increment order

Repeat until merge is no longer possible

Insert final block into the free list
 */

class BuddyMemoryAllocatorImpl {

	private List<Set<Long>> freeBlocks;
	private Map<Long, Integer> allocatedBlocks;
	private final long MAX_SIZE = 1024;
	private int MAX_ORDER;

	public BuddyMemoryAllocatorImpl() {
		this.MAX_ORDER = 64 - Long.numberOfLeadingZeros(MAX_SIZE) - 1;
		this.freeBlocks = new ArrayList<Set<Long>>();
		this.allocatedBlocks = new HashMap<>();
		this.initializeFreeBlocks();
	}

	private void initializeFreeBlocks() {
		for (int i = 0; i <= this.MAX_ORDER; i++) {
			this.freeBlocks.add(new HashSet<Long>());
		}
		this.freeBlocks.get(this.MAX_ORDER).add(0L);
	}

	private int getRequiredOrder(long size) {
		int order = 0;
		long blockSize = 1;
		while (blockSize < size) {
			blockSize = blockSize << 1;
			order++;
			if (order > this.MAX_ORDER) {
				return -1;
			}
		}
		return order;
	}

	public synchronized long allocate(long size) throws Exception {
		int requiredOrder = this.getRequiredOrder(size);
		int availableOrder = requiredOrder;
		while (availableOrder <= this.MAX_ORDER && this.freeBlocks.get(availableOrder).isEmpty()) {
			availableOrder++;
		}
		if (availableOrder > this.MAX_ORDER) {
			throw new Exception("Failed to allocate");
		}
		Set<Long> availableOffsets = this.freeBlocks.get(availableOrder);
		long nextOffset = availableOffsets.iterator().next();
		availableOffsets.remove(nextOffset);
		while (availableOrder > requiredOrder) {
			availableOrder--;
			long buddyOffset = nextOffset + (1L << availableOrder);
			this.freeBlocks.get(availableOrder).add(buddyOffset);
		}
		this.allocatedBlocks.put(nextOffset, requiredOrder);
		return nextOffset;
	}

	public synchronized void free(long offset) {
		if (!allocatedBlocks.containsKey(offset)) {
			throw new IllegalArgumentException("Invalid offset");
		}
		int order = this.allocatedBlocks.get(offset);
		this.allocatedBlocks.remove(offset);
		long currOffset = offset;
		while (order < this.MAX_ORDER) {
			long buddyOffset = currOffset ^ (1L << order);
			if (!this.freeBlocks.get(order).contains(buddyOffset)) {
				break;
			}
			this.freeBlocks.get(order).remove(buddyOffset);
			currOffset = Math.min(currOffset, buddyOffset);
			order++;
		}
		this.freeBlocks.get(order).add(currOffset);
	}

	public void printFreeLists() {
		for (int i = 0; i < this.freeBlocks.size(); i++) {
			Iterator<Long> iterator = this.freeBlocks.get(i).iterator();
			while (iterator.hasNext()) {
				System.out.print(iterator.next()+" ");
			}
		}
		System.out.println();
	}
}

public class BuddyMemoryAllocator {
	public BuddyMemoryAllocator() {

	}

	public static void main(String[] args) {
		BuddyMemoryAllocatorImpl allocator = new BuddyMemoryAllocatorImpl();

		try {
			allocator.printFreeLists();

			long a = allocator.allocate(100L);
			allocator.printFreeLists();

			long b = allocator.allocate(200L);
			allocator.printFreeLists();

			allocator.free(a);
			allocator.printFreeLists();

			allocator.free(b);
			allocator.printFreeLists();
		} catch (Exception e) {

		}

	}
}
