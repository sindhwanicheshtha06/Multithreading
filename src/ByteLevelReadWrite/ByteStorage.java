package ByteLevelReadWrite;

import java.util.*;

interface BlockStorage {
	int getSize();

	void seek(int offset);

	byte[] readBytes();

	void write(byte[] bytes);
}

class MemoryBlockStorage implements BlockStorage {
	private int size;
	private List<byte[]> blocks;
	private int offset;

	public MemoryBlockStorage(int size, int noOfBlocks) {
		this.size = size;
		this.blocks = new ArrayList<>();
		for (int i = 0; i < noOfBlocks; i++) {
			this.blocks.add(new byte[size]);
		}
	}

	public int getSize() {
		return this.size;
	}

	public void seek(int offset) {
		this.offset = offset;
	}

	public byte[] readBytes() {
		return this.blocks.get(this.offset);
	}

	public void write(byte[] bytes) {
		this.blocks.set(offset, bytes);
	}
}

class ByteStorageImpl {

	private BlockStorage blockStorage;
	private int offset;

	public ByteStorageImpl(BlockStorage blockStorage) {
		this.blockStorage = blockStorage;
	}

	public void seek(int offset) {
		this.offset = offset;
	}

	public byte[] readBytes(int length) {
		byte[] readBytes = new byte[length];
		int blockSize = this.blockStorage.getSize();
		int blockIndex = this.offset / blockSize;
		int localOffset = this.offset % blockSize;
		int readIdx = 0;
		while (readIdx < length) {
			this.blockStorage.seek(blockIndex);
			byte[] bytes = this.blockStorage.readBytes();
			for (int i = localOffset; i < bytes.length; i++) {
				readBytes[readIdx] = bytes[i];
				readIdx++;
				if (readIdx >= length) {
					break;
				}
			}
			localOffset = 0;
			blockIndex++;
		}
		this.offset += length;
		return readBytes;
	}

	public void write(byte[] buffer) {
		int blockSize = this.blockStorage.getSize();
		int blockIndex = this.offset / blockSize;
		int localOffset = this.offset % blockSize;
		int writeIdx = 0;
		while (writeIdx < buffer.length) {
			this.blockStorage.seek(blockIndex);
			byte[] blockBytes = Arrays.copyOf(this.blockStorage.readBytes(), blockSize);
			for (int i = localOffset; i < blockBytes.length; i++) {
				blockBytes[i] = buffer[writeIdx];
				writeIdx++;
				if (writeIdx >= buffer.length) {
					break;
				}
			}
			this.blockStorage.write(blockBytes);
			localOffset = 0;
			blockIndex++;
		}
		this.offset += buffer.length;
	}

}

public class ByteStorage {

	public static void main(String[] args) {
		BlockStorage blockStorage = new MemoryBlockStorage(4, 4);
		blockStorage.seek(2);
		blockStorage.write("ABCD".getBytes());
		blockStorage.seek(3);
		blockStorage.write("CHES".getBytes());
		ByteStorageImpl byteStorage = new ByteStorageImpl(blockStorage);
		byteStorage.seek(11);
		byte[] res = byteStorage.readBytes(5);
		System.out.println(new String(res));
		byteStorage.seek(0);
		byteStorage.write("worldeee".getBytes());
		byteStorage.seek(0);
		byte[] res2 = byteStorage.readBytes(16);
		System.out.println(new String(res2));
	}
}