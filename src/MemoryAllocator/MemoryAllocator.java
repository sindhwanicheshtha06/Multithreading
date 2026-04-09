package MemoryAllocator;

import java.util.*;
import java.util.Map.Entry;

/*
 * This allocator supports two operations: allocating memory by size and freeing memory by offset.
The two main challenges are: Efficiently finding a free block that can satisfy a requested size
Efficiently coalescing adjacent free blocks during deallocation.To handle this, I maintain two separate ordered data structures.
For allocation, I use a TreeMap ordered by block size. This allows me to find the smallest free block that can satisfy a request 
using ceilingKey in O(log n). If the block is larger than required, I split it and return the remaining portion to the free pool.
For deallocation, I use another TreeMap ordered by address. Since blocks can only merge with their immediate left or right neighbors, 
this lets me find adjacent blocks using lowerKey and ceilingKey, again in O(log n).
I also maintain a map of allocated blocks from offset to size, so that when free is called, I know exactly how much memory to return.
With this design, both allocation and deallocation run in O(log n), while maintaining correct merging behavior.
Both allocate and free mutate multiple shared data structures, and those mutations must be atomic to keep the allocator consistent
 */

class MemoryAllocatorImpl {

	private Map<Long, Long> allocated;
	private TreeMap<Long, Long> freeByAddress;
	private TreeMap<Long, TreeSet<Long>> freeBySize;
	private final long TOTAL_SIZE = 1024;
	// private final long TOTAL_SIZE = 16L * 1024 * 1024 * 1024;

	public MemoryAllocatorImpl() {
		this.allocated = new HashMap<>();
		this.freeByAddress = new TreeMap<>();
		this.freeByAddress.put(0L, this.TOTAL_SIZE);
		this.freeBySize = new TreeMap<>();
		TreeSet<Long> startIndices = new TreeSet<>();
		startIndices.add(0L);
		this.freeBySize.put(this.TOTAL_SIZE, startIndices);
	}

	private void addFreeBlock(long start, long size) {
		this.freeByAddress.put(start, size);
		if (!this.freeBySize.containsKey(size)) {
			this.freeBySize.put(size, new TreeSet<>());
		}
		this.freeBySize.get(size).add(start);
	}

	private void removeFreeBlock(long start, long size) throws Exception {
		this.freeByAddress.remove(start);
		TreeSet<Long> indices = this.freeBySize.get(size);
		if (indices == null) {
			throw new Exception("Size does not exist");
		}
		indices.remove(start);
		if (indices.isEmpty()) {
			this.freeBySize.remove(size);
		}
	}

	private long getfreeBySize(long size) throws Exception {
		long offset = -1;
		Long nextAvailableSize = this.freeBySize.ceilingKey(size);
		if (nextAvailableSize != null) {
			TreeSet<Long> indices = this.freeBySize.get(nextAvailableSize);
			if (!indices.isEmpty()) {
				offset = indices.first();
				this.removeFreeBlock(offset, nextAvailableSize);
				if (nextAvailableSize > size) {
					long newOffset = offset + size;
					long remainingSize = nextAvailableSize - size;
					this.addFreeBlock(newOffset, remainingSize);
				}
				this.allocated.put(offset, size);
			}
		}
		return offset;
	}

	public synchronized long allocate(long size) throws Exception {
		long offset = getfreeBySize(size);
		if (offset == -1) {
			throw new Exception("Memory not available");
		}
		return offset;
	}

	public synchronized void freeMemory(long offset) throws Exception {
		if (!this.allocated.containsKey(offset)) {
			throw new Exception("Memory does not exist");
		}
		long size = this.allocated.get(offset);
		this.allocated.remove(offset);
		Long prevOffset = this.freeByAddress.lowerKey(offset);
		Long nextOffset = this.freeByAddress.ceilingKey(offset);
		if (prevOffset != null && nextOffset != null && prevOffset + this.freeByAddress.get(prevOffset) == offset
				&& offset + size == nextOffset) {
			long prevSize = this.freeByAddress.get(prevOffset);
			long nextSize = this.freeByAddress.get(nextOffset);
			this.removeFreeBlock(prevOffset, prevSize);
			this.removeFreeBlock(nextOffset, nextSize);
			this.addFreeBlock(prevOffset, prevSize + size + nextSize);
			return;
		}
		if (prevOffset != null && prevOffset + this.freeByAddress.get(prevOffset) == offset) {
			long prevSize = this.freeByAddress.get(prevOffset);
			this.removeFreeBlock(prevOffset, prevSize);
			this.addFreeBlock(prevOffset, prevSize + size);
			return;
		}
		if (nextOffset != null && offset + size == nextOffset) {
			long nextSize = this.freeByAddress.get(nextOffset);
			this.removeFreeBlock(nextOffset, nextSize);
			this.addFreeBlock(offset, size + nextSize);
			return;
		}
		this.addFreeBlock(offset, size);
		return;
	}

	public void printFreeList() {
		for (Entry<Long, TreeSet<Long>> entry : this.freeBySize.entrySet()) {
			long size = entry.getKey();
			TreeSet<Long> offsets = entry.getValue();
			Iterator<Long> iterator = offsets.iterator();
			while (iterator.hasNext()) {
				System.out.print(size + ":" + iterator.next() + " ");
			}
		}
		System.out.println();
	}
}

public class MemoryAllocator {
	public static void main(String[] args) throws Exception {
		MemoryAllocatorImpl memoryAllocator = new MemoryAllocatorImpl();
		memoryAllocator.printFreeList();
		long offset1 = memoryAllocator.allocate(100);
		memoryAllocator.printFreeList();
		long offset2 = memoryAllocator.allocate(200);
		memoryAllocator.printFreeList();
		long offset3 = memoryAllocator.allocate(24);
		memoryAllocator.printFreeList();
		memoryAllocator.freeMemory(offset2);
		memoryAllocator.printFreeList();
		memoryAllocator.freeMemory(offset3);
		memoryAllocator.printFreeList();
		memoryAllocator.freeMemory(offset1);
		memoryAllocator.printFreeList();
	}
}
