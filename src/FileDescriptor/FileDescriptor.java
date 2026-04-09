package FileDescriptor;

import java.util.Arrays;

public class FileDescriptor {

	public FileDescriptor(int noOfWorkers) {
	}

	private int open(String name) {
		return 1;
	}

	private int pRead(int fd, byte[] buff, long offSet) {
		return 1;
	}

	private int pWrite(int fd, byte[] buff, long offSet) {
		return 1;
	}

	private int close(int fd) {
		return 1;
	}

	public void copy(String dest, String src) throws Exception {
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
			long offset = 0;
			byte[] buffer = new byte[4096];
			while (true) {
				int bytesRead = this.pRead(srcFd, buffer, offset);
				if (bytesRead < 0) {
					throw new Exception("Failed to read chunk");
				} else if (bytesRead == 0) {
					break;
				} else {
					byte[] chunk = Arrays.copyOfRange(buffer, 0, bytesRead);
					int writeRes = this.pWrite(destFd, chunk, offset);
					if (writeRes < 0) {
						throw new Exception("Write failed");
					}
					offset += bytesRead;
				}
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
