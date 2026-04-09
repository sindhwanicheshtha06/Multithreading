package ByteLevelReadWrite;

import java.util.Arrays;

/*
 * Since I only have block-level APIs, I maintain a byte offset locally. For read/write, I translate the byte offset into a block index 
 * and an in-block offset. I handle partial blocks by reading the full block, copying the relevant bytes, and moving across blocks 
 * until the requested length is satisfied. After each operation, I update the byte offset.
 */

interface IBlockStorage {
	int blockSize();

	void blockSeek(long blockIndex);

	byte[] blockRead();

	void blockWrite(byte[] block);
}

public class ByteLevelReadWrite {

	private IBlockStorage blockStorage;
	private long currByteOffset;

	public ByteLevelReadWrite(IBlockStorage blockStorage) {
		this.blockStorage = blockStorage;
		this.currByteOffset = 0;
	}

	public synchronized void seek(long byteOffset) {
		this.currByteOffset = byteOffset;
	}

	public synchronized byte[] read(int length) {
		if (length < 0) {
			throw new IllegalArgumentException();
		}
		byte[] readBytes = new byte[length];
		int blockSize = this.blockStorage.blockSize();
		long blockIndex = this.currByteOffset / blockSize;
		int localByteOffset = (int) (this.currByteOffset % blockSize);
		int readIdx = 0;
		while (readIdx < length) {
			this.blockStorage.blockSeek(blockIndex);
			byte[] blockBytes = this.blockStorage.blockRead();
			for (int i = localByteOffset; i < blockSize; i++) {
				readBytes[readIdx] = blockBytes[i];
				readIdx++;
				if (readIdx == length) {
					break;
				}
			}
			localByteOffset = 0;
			blockIndex++;
		}
		this.currByteOffset += length;
		return readBytes;
	}

	public synchronized void write(byte[] buff) {
		if (buff == null) {
			throw new NullPointerException();
		}
		int blockSize = this.blockStorage.blockSize();
		long blockIndex = this.currByteOffset / blockSize;
		int localByteOffset = (int) (this.currByteOffset % blockSize);
		int writeIndex = 0;
		while (writeIndex < buff.length) {
			this.blockStorage.blockSeek(blockIndex);
			byte[] blockBytes = this.blockStorage.blockRead();
			byte[] copiedBlock = Arrays.copyOf(blockBytes, blockBytes.length);
			for (int i = localByteOffset; i < blockSize; i++) {
				copiedBlock[i] = buff[writeIndex];
				writeIndex++;
				if (writeIndex == buff.length) {
					break;
				}
			}
			this.blockStorage.blockWrite(copiedBlock);
			localByteOffset = 0;
			blockIndex++;
		}
		this.currByteOffset += buff.length;
	}
}
