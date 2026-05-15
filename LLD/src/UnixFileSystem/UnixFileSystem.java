package UnixFileSystem;

import java.util.*;

class File {
	private int size;
	private String name;
	private String extension;

	public File(int size, String name, String extension) {
		this.size = size;
		this.name = name;
		this.extension = extension;
	}

	public int getSize() {
		return this.size;
	}

	public String getName() {
		return this.name;
	}

	public String getExtension() {
		return this.extension;
	}
}

class Directory {
	private String name;
	private Map<String, Directory> childDirectories;
	private Map<String, File> childFiles;

	public Directory(String name) {
		this.name = name;
		this.childDirectories = new HashMap<>();
		this.childFiles = new HashMap<>();
	}

	public void addFile(String path, int size) {
		int firstSlash = path.indexOf('/', 1);
		if (firstSlash == -1) {
			int extensionChar = path.indexOf('.');
			String name = path.substring(1, extensionChar);
			String extension = path.substring(extensionChar);
			this.childFiles.put(name, new File(size, name, extension));
		} else {
			String currDirName = path.substring(1, firstSlash);
			String remainingPath = path.substring(firstSlash);
			Directory childDir = this.childDirectories.computeIfAbsent(currDirName, k -> new Directory(currDirName));
			childDir.addFile(remainingPath, size);
		}
	}

	private void collectAllFiles(List<File> files) {
		for (File file : this.childFiles.values()) {
			files.add(file);
		}
		for (Directory directory : this.childDirectories.values()) {
			directory.collectAllFiles(files);
		}
	}

	public void search(List<File> files, String path) {
		if (path.equals("/") || path.equals("")) {
			this.collectAllFiles(files);
			return;
		}
		int firstSlash = path.indexOf('/', 1);
		if (firstSlash == -1) {
			String currDir = path.substring(1);
			this.childDirectories.get(currDir).search(files, "");
			return;
		}
		String currDirName = path.substring(1, firstSlash);
		String remainingPath = path.substring(firstSlash);
		this.childDirectories.get(currDirName).search(files, remainingPath);
	}
}

interface ISearchStrategy {
	List<String> search(Directory root, String dirPath, String args);
}

class SizeSearchStrategy implements ISearchStrategy {

	@Override
	public List<String> search(Directory root, String dirPath, String args) {
		int size = Integer.parseInt(args);
		List<File> allFiles = new ArrayList<File>();
		List<String> filteredFileNames = new ArrayList<>();
		root.search(allFiles, dirPath);
		for (File file : allFiles) {
			if (file.getSize() > size) {
				filteredFileNames.add(file.getName());
			}
		}
		return filteredFileNames;
	}

}

class ExtensionSearchStrategy implements ISearchStrategy {

	@Override
	public List<String> search(Directory root, String dirPath, String args) {
		List<File> allFiles = new ArrayList<File>();
		List<String> filteredFileNames = new ArrayList<>();
		root.search(allFiles, dirPath);
		String ext = args;
		for (File file : allFiles) {
			if (file.getExtension().equals(ext)) {
				filteredFileNames.add(file.getName());
			}
		}
		return filteredFileNames;
	}
}

class FileService {
	private Map<Integer, ISearchStrategy> searchStrategyMap;
	private Directory root;

	public FileService() {
		this.searchStrategyMap = new HashMap<>();
		this.initializeSearchStrategyMap();
		this.root = new Directory("");
	}

	private void initializeSearchStrategyMap() {
		this.searchStrategyMap.put(1, new SizeSearchStrategy());
		this.searchStrategyMap.put(2, new ExtensionSearchStrategy());
	}

	public void putFile(String path, int sizeMb) {
		this.root.addFile(path, sizeMb);
	}

	public List<String> search(int searchCriteriaId, String dirPath, String args) {
		ISearchStrategy searchStrategy = this.searchStrategyMap.get(searchCriteriaId);
		return searchStrategy.search(this.root, dirPath, args);
	}
}

class FileSystemController {
	private FileService fileService;

	public FileSystemController() {
		this.fileService = new FileService();
	}

	public void putFile(String path, int sizeMb) {
		this.fileService.putFile(path, sizeMb);
	}

	public List<String> search(int searchCriteriaId, String dirPath, String args) {
		return this.fileService.search(searchCriteriaId, dirPath, args);
	}
}

public class UnixFileSystem {

}
