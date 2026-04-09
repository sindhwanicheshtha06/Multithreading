package LRUCache;

import java.util.*;
import java.util.Map.Entry;

class Node<K, V> {
	private K key;
	private V value;
	private Node<K, V> prev;
	private Node<K, V> next;

	public Node(K key, V value) {
		this.key = key;
		this.value = value;
		this.prev = null;
		this.next = null;
	}

	public V getValue() {
		return this.value;
	}

	public void setValue(V value) {
		this.value = value;
	}

	public K getKey() {
		return this.key;
	}

	public Node<K, V> getPrev() {
		return this.prev;
	}

	public Node<K, V> getNext() {
		return this.next;
	}

	public void setPrev(Node<K, V> node) {
		this.prev = node;
	}

	public void setNext(Node<K, V> node) {
		this.next = node;
	}
}

class DoublyLinkedList<K, V> {
	private Node<K, V> head;
	private Node<K, V> tail;

	public DoublyLinkedList() {
		this.head = null;
		this.tail = null;
	}

	public void addNode(Node<K, V> node) {
		if (this.head == null && this.tail == null) {
			node.setNext(null);
			node.setPrev(null);
			this.head = node;
			this.tail = node;
			return;
		}
		node.setPrev(this.tail);
		node.setNext(null);
		this.tail.setNext(node);
		this.tail = node;
	}

	public void remove(Node<K, V> node) {
		Node<K, V> prevNode = node.getPrev();
		Node<K, V> nextNode = node.getNext();
		node.setNext(null);
		node.setPrev(null);
		if (prevNode == null && nextNode == null) {
			this.head = null;
			this.tail = null;
			return;
		}
		if (prevNode == null) {
			nextNode.setPrev(null);
			this.head = nextNode;
			return;
		}
		if (nextNode == null) {
			prevNode.setNext(null);
			this.tail = prevNode;
			return;
		}
		prevNode.setNext(nextNode);
		nextNode.setPrev(prevNode);
	}

	public Node<K, V> getHead() {
		return this.head;
	}
}

class LRUCacheImpl<K, V> {

	private int capacity;
	private Map<K, Node<K, V>> keyValuePairs;
	private DoublyLinkedList<K, V> linkedList;

	public LRUCacheImpl(int capacity) throws Exception {
		if (capacity <= 0) {
			throw new IllegalArgumentException("Capacity must be > 0");
		}
		this.capacity = capacity;
		this.keyValuePairs = new HashMap<>();
		this.linkedList = new DoublyLinkedList<>();
	}

	private void override(K key, V value) {
		if (!this.keyValuePairs.containsKey(key)) {
			return;
		}
		Node<K, V> node = this.keyValuePairs.get(key);
		node.setValue(value);
		this.linkedList.remove(node);
		this.linkedList.addNode(node);
	}

	private void evict() {
		Node<K, V> node = this.linkedList.getHead();
		K key = node.getKey();
		this.linkedList.remove(node);
		this.keyValuePairs.remove(key);
	}

	private void addNew(K key, V value) {
		Node<K, V> node = new Node<K, V>(key, value);
		this.keyValuePairs.put(key, node);
		this.linkedList.addNode(node);
	}

	public synchronized V get(K key) throws Exception {
		if (!this.keyValuePairs.containsKey(key)) {
			return null;
		}
		Node<K, V> node = this.keyValuePairs.get(key);
		V result = node.getValue();
		this.linkedList.remove(node);
		this.linkedList.addNode(node);
		return result;
	}

	public synchronized void put(K key, V value) {
		if (this.keyValuePairs.containsKey(key)) {
			this.override(key, value);
			return;
		}
		if (this.keyValuePairs.size() == this.capacity) {
			this.evict();
		}
		this.addNew(key, value);
	}

	public void printMap() {
		for (Entry<K, Node<K, V>> entry : this.keyValuePairs.entrySet()) {
			K key = entry.getKey();
			Node<K, V> node = entry.getValue();
			System.out.println(key + " " + node.getValue());
		}
	}
}

public class LRUCache {
	public static void main(String[] args) throws Exception {
		LRUCacheImpl<Integer, Integer> cache = new LRUCacheImpl<Integer, Integer>(10);
		List<Thread> threads = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			final int key = i;
			Thread t = new Thread(new Runnable() {
				public void run() {
					cache.put(key, key * 10);
					try {
						System.out.println(cache.get(key));
					} catch (Exception e) {
					}
				}
			});
			threads.add(t);
		}
		for (Thread t : threads) {
			t.start();
		}
		for (Thread t : threads) {
			t.join();
		}
		System.out.println(cache.get(0));
		System.out.println(cache.get(1));
		System.out.println(cache.get(2));
		System.out.println(cache.get(3));
		cache.put(100, 200);
		cache.put(200,300);
		cache.printMap();
	}
}
