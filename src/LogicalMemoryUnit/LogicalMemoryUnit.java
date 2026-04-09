package LogicalMemoryUnit;

import java.util.*;

interface IPhysicalMemory {
	PageEntry findPageEntry(int pageId);
}

class PhysicalMemory implements IPhysicalMemory {

	private Map<Integer, PageEntry> pageEntries;

	public PhysicalMemory() {
		this.pageEntries = new HashMap<>();
		this.pageEntries.put(1, new PageEntry());
		this.pageEntries.put(2, new PageEntry());
		this.pageEntries.put(3, new PageEntry());
		this.pageEntries.put(4, new PageEntry());
		this.pageEntries.put(5, new PageEntry());
		this.pageEntries.put(6, new PageEntry());
		this.pageEntries.put(7, new PageEntry());
		this.pageEntries.put(8, new PageEntry());
	}

	@Override
	public PageEntry findPageEntry(int pageId) {
		// TODO Auto-generated method stub
		return null;
	}

}

class PageContainer {
	private static final int MAX_VERSIONS = 10;
	private List<PageEntry> entries;

	public PageContainer() {
		this.entries = new ArrayList<>();
	}

	public synchronized void addEntry(PageEntry pageEntry) {
		this.entries.add(0, pageEntry);
		if (this.entries.size() > MAX_VERSIONS) {
			this.entries.remove(this.entries.size() - 1);
		}
	}

	public synchronized PageEntry getRecentEntry() {
		if (this.entries.size() == 0) {
			return null;
		}
		return this.entries.get(0);
	}

	public synchronized List<PageEntry> getKRecentEntries(int k) {
		List<PageEntry> resultEntries = new ArrayList<>();
		for (int i = 0; i < Math.min(k, this.entries.size()); i++) {
			resultEntries.add(this.entries.get(i));
		}
		return resultEntries;
	}
}

class PageEntry {
	public PageEntry() {

	}
}

class LogicalMemoryUnitImpl {

	private IPhysicalMemory physicalMemory;
	private Map<Integer, PageContainer> pageContainers;

	public LogicalMemoryUnitImpl(IPhysicalMemory physicalMemory) {
		this.physicalMemory = physicalMemory;
		this.pageContainers = new HashMap<>();
	}

	public PageEntry getMostRecent(int pageId) {
		boolean fetchFromPhysicalMemory = false;
		PageContainer container;
		synchronized (this.pageContainers) {
			if (!this.pageContainers.containsKey(pageId)) {
				container = new PageContainer();
				this.pageContainers.put(pageId, container);
				fetchFromPhysicalMemory = true;
			}
			container = this.pageContainers.get(pageId);
		}

		if (fetchFromPhysicalMemory) {
			PageEntry pageEntry = this.physicalMemory.findPageEntry(pageId);
			container.addEntry(pageEntry);
		}
		return container.getRecentEntry();
	}

	public List<PageEntry> getRecentKEntries(int pageId, int k) {
		List<PageEntry> pageEntries = new ArrayList<>();
		PageContainer container = null;
		synchronized (this.pageContainers) {
			container = this.pageContainers.get(pageId);
		}
		if (container == null) {
			return pageEntries;
		}
		return container.getKRecentEntries(k);
	}

}

public class LogicalMemoryUnit {
	public static void main(String[] args) {
		IPhysicalMemory physicalMemory = new PhysicalMemory();
		LogicalMemoryUnitImpl logicalMemoryUnit = new LogicalMemoryUnitImpl(physicalMemory);
	}
}
