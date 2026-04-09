package MultithreadedFDDynamic;

import java.util.*;

class CopyRunnable implements Runnable {

	private OffSet offset;
	private MultithreadedFDDynamic fd;
	private int srcFd;
	private int destFd;

	public CopyRunnable(OffSet offset, MultithreadedFDDynamic fd, int srcFd, int destFd) {
		this.offset = offset;
		this.fd = fd;
		this.srcFd = srcFd;
		this.destFd = destFd;
	}

	@Override
	public void run() {
		while (true) {
			if (this.fd.getError() != null) {
				return;
			}
			long chunkSize = this.fd.getChunkSize();
			long end = this.offset.incAndGet(chunkSize);
			long start = end - chunkSize;
			if (start > this.fd.getFileSize()) {
				return;
			}
			byte[] buffer = new byte[4096];
			while (start < end) {
				if (this.fd.getError() != null) {
					return;
				}
				long readBytes = this.fd.pRead(srcFd, buffer, start);
				if (readBytes < 0) {
					this.fd.recordError(new Exception("Failed to read source file"));
					return;
				}
				if (readBytes == 0) {
					return;
				}
				long bytesToWrite = Math.min(readBytes, end - start);
				byte[] chunk = Arrays.copyOfRange(buffer, 0, (int) bytesToWrite);
				int writeRes = this.fd.pWrite(destFd, chunk, start);
				if (writeRes < 0) {
					this.fd.recordError(new Exception("Failed to write file to destination file"));
					return;
				}
				start += bytesToWrite;
			}
		}
	}
}

class OffSet {
	private long offSet;

	public OffSet() {
		this.offSet = 0;
	}

	public synchronized long incAndGet(long inc) {
		this.offSet += inc;
		return this.offSet;
	}
}

public class MultithreadedFDDynamic {

	private int noOfWorkers;
	private List<Thread> workers;
	private volatile Exception error;
	private final long chunkSize;

	public MultithreadedFDDynamic(int noOfWorkers) {
		this.noOfWorkers = noOfWorkers;
		this.workers = new ArrayList<>();
		this.error = null;
		this.chunkSize = 2097152;
	}

	public long getFileSize() {
		return 0;
	}

	public int pRead(int fd, byte[] buffer, long offset) {
		return 0;
	}

	public int pWrite(int fd, byte[] buffer, long offset) {
		return 0;
	}

	public long getChunkSize() {
		return this.chunkSize;
	}

	public void close(int fd) {

	}

	public synchronized void recordError(Exception error) {
		if (this.error == null) {
			this.error = error;
		}
	}

	public Exception getError() {
		return this.error;
	}

	public int open(String name) {
		return 0;
	}

	public void copyFile(String src, String dest) throws Exception {
		int srcFd = -1;
		int destFd = -1;
		try {
			srcFd = this.open(src);
			if (srcFd < 0) {
				throw new Exception("Failed to read source file");
			}
			destFd = this.open(dest);
			if (destFd < 0) {
				throw new Exception("Failed to read destinataion file");
			}
			OffSet offset = new OffSet();
			CopyRunnable runnable = new CopyRunnable(offset, this, srcFd, destFd);
			for (int i = 0; i < this.noOfWorkers; i++) {
				Thread worker = new Thread(runnable);
				this.workers.add(worker);
				worker.start();
			}
			for (Thread t : this.workers) {
				t.join();
			}
			if (this.error != null) {
				throw this.error;
			}
		} finally {
			if (srcFd >= 0) {
				this.close(srcFd);
			}
			if (destFd >= 0) {
				this.close(destFd);
			}
		}
	}

}
