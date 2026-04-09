package MultithreadedFDStatic;

import java.util.*;

class CopyRangeRunnable implements Runnable {

	private long start;
	private long end;
	private MultithreadedFDStatic fileReader;
	private int srcFd;
	private int destFd;

	public CopyRangeRunnable(long start, long end, MultithreadedFDStatic fileReader, int srcFd, int destFd) {
		this.start = start;
		this.end = end;
		this.fileReader = fileReader;
		this.srcFd = srcFd;
		this.destFd = destFd;
	}

	@Override
	public void run() {
		long offset = start;
		byte[] buffer = new byte[4096];
		while (offset < end) {
			if (this.fileReader.getError() != null) {
				return;
			}
			int bytesRead = fileReader.pRead(this.srcFd, buffer, offset);
			if (bytesRead < 0) {
				this.fileReader.recordError(new Exception("Failed to read source file"));
				return;
			}
			if (bytesRead == 0) {
				break;
			}
			int bytesToWrite = (int) Math.min(end - offset, bytesRead);
			byte[] chunk = Arrays.copyOfRange(buffer, 0, bytesToWrite);
			int res = fileReader.pWrite(destFd, chunk, offset);
			if (res < 0) {
				this.fileReader.recordError(new Exception("Failed to write to destination file"));
				return;
			}
			offset += bytesToWrite;
		}
	}
}

public class MultithreadedFDStatic {

	private int noOfWorkers;
	private List<Thread> workers;
	private volatile Exception error;

	public MultithreadedFDStatic(int noOfWorkers) {
		this.noOfWorkers = noOfWorkers;
		this.workers = new ArrayList<>();
		this.error = null;
	}

	public Exception getError() {
		return this.error;
	}

	public synchronized void recordError(Exception error) {
		if (this.error == null) {
			this.error = error;
		}
	}

	public int pRead(int fd, byte[] buffer, long offset) {
		return 0;
	}

	public int pWrite(int fd, byte[] buffer, long offset) {
		return 0;
	}

	public int getFileSize(String path) {
		return 0;
	}

	public int open(String name) {
		return 0;
	}

	public int close(int fd) {
		return 0;
	}

	public void copyFile(String src, String dest) throws Exception {
		int srcFd = -1;
		int destFd = -1;
		try {
			srcFd = this.open(src);
			if (srcFd < 0) {
				throw new Exception("Failed to open source file");
			}
			destFd = this.open(dest);
			if (destFd < 0) {
				throw new Exception("Failed to open destination file");
			}
			int fileSize = this.getFileSize(src);
			int chunkSize = (fileSize + this.noOfWorkers - 1) / this.noOfWorkers;
			for (int i = 0; i < this.noOfWorkers; i++) {
				long start = i * chunkSize;
				long end = Math.min(start + chunkSize, fileSize);
				CopyRangeRunnable copyRangeRunnable = new CopyRangeRunnable(start, end, this, srcFd, destFd);
				Thread worker = new Thread(copyRangeRunnable);
				worker.start();
				this.workers.add(worker);
			}
			for (Thread thread : this.workers) {
				thread.join();
			}
			if (this.error != null) {
				throw new Exception("Failed to copy file");
			}

		} catch (Exception e) {
			throw e;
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
