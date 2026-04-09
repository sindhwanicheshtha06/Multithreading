package WebCrawler;

import java.util.*;

interface IHTMLParser {
	List<String> getLinkedUrls(String url);
}

class HTMLParser implements IHTMLParser {

	@Override
	public List<String> getLinkedUrls(String url) {
		List<String> nextUrls = new ArrayList<>();
		if (url.equals("1.com")) {
			for (int i = 0; i < 10; i++) {
				nextUrls.add(url + i);
			}
		}
		return nextUrls;
	}

}

class BlockingQueue {
	private Queue<String> linkedQueue;
	private boolean hasStopped;

	public BlockingQueue() {
		this.linkedQueue = new LinkedList<>();
		this.hasStopped = false;
	}

	public synchronized void enqueue(String element) {
		this.linkedQueue.add(element);
		this.notifyAll();
	}

	public synchronized String dequeue() throws Exception {
		while (this.linkedQueue.size() == 0 && !hasStopped) {
			this.wait();
		}
		if (this.linkedQueue.size() == 0 && hasStopped) {
			throw new Exception("Stopped");
		}
		return this.linkedQueue.remove();
	}

	public synchronized boolean isEmpty() {
		return this.linkedQueue.size() == 0;
	}

	public synchronized void stop() {
		if (!this.hasStopped) {
			this.hasStopped = true;
			this.notifyAll();
		}
	}
}

class CrawlState {
	private int pendingTasks;

	public CrawlState() {
		this.pendingTasks = 0;
	}

	public synchronized void incPending() {
		this.pendingTasks++;
	}

	public synchronized void decPendingTasks() {
		this.pendingTasks--;
		this.notifyAll();
	}

	public synchronized int getPendingTasks() {
		return this.pendingTasks;
	}

	public synchronized void waitUntilDone() throws InterruptedException {
		while (pendingTasks > 0) {
			wait();
		}
	}
}

class CrawlRunnable implements Runnable {

	private BlockingQueue urlQueue;
	private Set<String> visitedUrls;
	private IHTMLParser parser;
	private CrawlState crawlState;

	public CrawlRunnable(BlockingQueue urlQueue, Set<String> visitedUrls, IHTMLParser parser, CrawlState state) {
		this.urlQueue = urlQueue;
		this.visitedUrls = visitedUrls;
		this.parser = parser;
		this.crawlState = state;
	}

	@Override
	public void run() {
		while (true) {
			boolean taskStarted = false;
			try {
				String nextUrl = this.urlQueue.dequeue();
				taskStarted = true;
				List<String> linkedUrls = this.parser.getLinkedUrls(nextUrl);
				for (String linkedUrl : linkedUrls) {
					synchronized (this.visitedUrls) {
						if (this.visitedUrls.contains(linkedUrl)) {
							continue;
						}
						this.visitedUrls.add(linkedUrl);
					}
					this.crawlState.incPending();
					this.urlQueue.enqueue(linkedUrl);
				}
			} catch (InterruptedException e) {
				return;
			} catch (Exception e) {
				return;
			} finally {
				if (taskStarted) {
					this.crawlState.decPendingTasks();
				}
			}
		}
	}
}

class WebCrawlerImpl {
	private BlockingQueue urlQueue;
	private int noOfWorkers;
	private List<Thread> workers;
	private Runnable crawlRunnable;
	private Set<String> visitedUrls;
	private CrawlState crawlState;

	public WebCrawlerImpl(IHTMLParser parser, int noOfWorker) {
		this.noOfWorkers = noOfWorker;
		this.urlQueue = new BlockingQueue();
		this.workers = new ArrayList<>();
		this.visitedUrls = new HashSet<String>();
		this.crawlState = new CrawlState();
		this.crawlRunnable = new CrawlRunnable(this.urlQueue, this.visitedUrls, parser, this.crawlState);
		this.initializeWorkers();
	}

	private void initializeWorkers() {
		for (int i = 0; i < this.noOfWorkers; i++) {
			Thread thread = new Thread(this.crawlRunnable);
			this.workers.add(thread);
		}
	}

	private void queueInitialUrls(List<String> initialUrls) {
		for (String initialUrl : initialUrls) {
			if (this.visitedUrls.contains(initialUrl)) {
				continue;
			}
			this.crawlState.incPending();
			this.urlQueue.enqueue(initialUrl);
			this.visitedUrls.add(initialUrl);
		}
	}

	private void startWorkers() {
		for (Thread thread : this.workers) {
			thread.start();
		}
	}

	private void waitUntilDone() throws InterruptedException {
		for (Thread t : this.workers) {
			t.join();
		}
	}

	public List<String> start(List<String> initialUrls) throws InterruptedException {
		this.queueInitialUrls(initialUrls);
		this.startWorkers();
		try {
			this.crawlState.waitUntilDone();
		} catch (InterruptedException e) {

		}
		this.urlQueue.stop();
		this.waitUntilDone();
		List<String> result = new ArrayList<>();
		result.addAll(visitedUrls);
		return result;
	}
}

public class WebCrawler {
	public static void main(String[] args) throws InterruptedException {
		List<String> initialUrls = List.of("1.com", "2.com", "3.com");
		IHTMLParser parser = new HTMLParser();
		WebCrawlerImpl webCrawler = new WebCrawlerImpl(parser, 5);
		List<String> crawledUrls = webCrawler.start(initialUrls);
		for (String crawledUrl : crawledUrls) {
			System.out.println(crawledUrl);
		}
	}
}
