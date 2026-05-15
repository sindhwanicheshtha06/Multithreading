package GoogleSearchAutoComplete;

import java.util.*;

class Phrase {
	private String payload;
	private int count;

	public Phrase(String payload, int count) {
		this.payload = payload;
		this.count = count;
	}

	public void updateCount() {
		this.count++;
	}

	public int getCount() {
		return this.count;
	}

	public String getPayload() {
		return this.payload;
	}
}

class TrieNode {
	private Map<Character, TrieNode> children;
	private List<Phrase> topK;

	public TrieNode() {
		this.children = new HashMap<>();
		this.topK = new ArrayList<Phrase>();
	}

	private void updateTopK(Phrase phrase) {
		if (!this.topK.contains(phrase)) {
			this.topK.add(phrase);
		}
		Collections.sort(this.topK,
				Comparator.comparingInt(Phrase::getCount).reversed().thenComparing(Phrase::getPayload));
		if (this.topK.size() > 3) {
			this.topK.remove(this.topK.size() - 1);
		}
	}

	public void insert(Phrase phrase) {
		TrieNode currNode = this;
		String payload = phrase.getPayload();
		for (char currChar : payload.toCharArray()) {
			currNode = currNode.children.computeIfAbsent(currChar, k -> new TrieNode());
			currNode.updateTopK(phrase);
		}
	}

	public List<String> getTopKPrefix(String prefix) {
		List<String> topK = new ArrayList<>();
		TrieNode currNode = this;
		for (char currChar : prefix.toCharArray()) {
			TrieNode nextNode = currNode.children.get(currChar);
			if (nextNode == null) {
				return topK;
			}
			currNode = nextNode;
		}
		for (Phrase phrase : currNode.topK) {
			topK.add(phrase.getPayload());
		}
		return topK;
	}
}

class GoogleSearchAutoCompleteController {
	private TrieNode root;
	private StringBuilder currWord;
	private Map<String, Phrase> phraseMap;

	public GoogleSearchAutoCompleteController(String[] phrases, int[] counts) {
		this.root = new TrieNode();
		this.currWord = new StringBuilder();
		this.phraseMap = new HashMap<>();
		this.computePhraseMap(phrases, counts);
		this.initializeTrieNode();
	}

	private void computePhraseMap(String[] phrases, int[] counts) {
		for (int i = 0; i < phrases.length; i++) {
			Phrase phrase = new Phrase(phrases[i], counts[i]);
			this.phraseMap.put(phrases[i], phrase);
		}
	}

	private void initializeTrieNode() {
		for (Phrase phrase : this.phraseMap.values()) {
			this.root.insert(phrase);
		}
	}

	public List<String> getSuggestions(char ch) {
		if (ch == '#') {
			Phrase phrase = this.phraseMap.get(currWord.toString());
			if (phrase == null) {
				phrase = new Phrase(currWord.toString(), 1);
				this.phraseMap.put(currWord.toString(), phrase);
			} else {
				phrase.updateCount();
			}
			this.root.insert(phrase);
			currWord.setLength(0);
			return new ArrayList<>();
		}
		currWord.append(ch);
		return this.root.getTopKPrefix(currWord.toString());
	}

}

public class GoogleSearchAutoComplete {
	public static void main(String[] args) {
		GoogleSearchAutoCompleteController autocomplete = new GoogleSearchAutoCompleteController(
				new String[] { "hello world", "hi there", "hello", "hi world" }, new int[] { 4, 3, 2, 2 });
		System.out.println(autocomplete.getSuggestions('h'));
		System.out.println(autocomplete.getSuggestions('i'));
		System.out.println(autocomplete.getSuggestions(' '));
		System.out.println(autocomplete.getSuggestions('#'));
	}
}
