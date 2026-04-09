package StackUsingLinkedList;

class Node<T> {
	private T value;
	private Node<T> next;

	public Node(T value) {
		this.value = value;
	}

	public void setNext(Node<T> next) {
		this.next = next;
	}

	public T getValue() {
		return this.value;
	}

	public Node<T> getNext() {
		return this.next;
	}
}

class LinkedList<T> {
	private Node<T> head;
	private int size;

	public LinkedList() {
		this.size = 0;
		this.head = null;
	}

	public void addToFront(Node<T> node) {
		this.size++;
		node.setNext(this.head);
		this.head = node;
	}

	public Node<T> removeFromFront() {
		Node<T> removedNode = this.head;
		if (this.head != null) {
			this.head = this.head.getNext();
			removedNode.setNext(null);
			this.size--;
		}
		return removedNode;
	}

	public int getSize() {
		return this.size;
	}

	public Node<T> getHead() {
		return this.head;
	}
}

class StackUsingLinkedListImpl<T> {

	private LinkedList<T> stackedData;

	public StackUsingLinkedListImpl() {
		this.stackedData = new LinkedList<>();
	}

	public synchronized void push(T t) {
		Node<T> newNode = new Node<T>(t);
		this.stackedData.addToFront(newNode);
	}

	public synchronized T pop() {
		if (this.stackedData.getSize() == 0) {
			throw new RuntimeException("Stack is empty");
		}
		Node<T> poppedNode = this.stackedData.removeFromFront();
		return poppedNode.getValue();
	}

	public synchronized T peek() {
		if (this.stackedData.getSize() == 0) {
			throw new RuntimeException("Stack is empty");
		}
		Node<T> head = this.stackedData.getHead();
		return head.getValue();
	}

	public synchronized int size() {
		return this.stackedData.getSize();
	}
}

public class StackUsingLinkedList {
	public static void main(String[] args) {
		StackUsingLinkedListImpl<Integer> stack = new StackUsingLinkedListImpl();
		stack.push(1);
		stack.push(2);
		stack.push(3);
		stack.push(4);
		System.out.println(stack.peek());
		System.out.println(stack.pop());
		System.out.println(stack.pop());
		stack.push(5);
		stack.push(6);
		System.out.println(stack.pop());
	}
}
