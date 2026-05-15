package SnakeGame;

import java.util.*;

class Node {
	private int[] position;
	private Node next;
	private Node prev;

	public Node(int[] position) {
		this.position = position;
	}

	public int[] getPosition() {
		return this.position;
	}

	public void setNext(Node node) {
		this.next = node;
	}

	public void setPrev(Node node) {
		this.prev = node;
	}

	public Node getPrev() {
		return this.prev;
	}
}

class Snake {
	private Node head;
	private Node tail;
	private int size;
	private Set<String> bodyPositions;

	public Snake() {
		this.head = new Node(new int[] { 0, 0 });
		this.tail = this.head;
		this.size = 1;
		this.bodyPositions = new HashSet<>();
		this.bodyPositions.add("0,0");
	}

	public int getScore() {
		return this.size - 1;
	}

	public int[] getHeadPosition() {
		return this.head.getPosition();
	}

	public int[] getTailPosition() {
		return this.tail.getPosition();
	}

	public boolean hasPosition(int[] position) {
		return this.bodyPositions.contains(position[0] + "," + position[1]);
	}

	public void addToFront(int[] position) {
		String posKey = position[0] + "," + position[1];
		this.bodyPositions.add(posKey);
		this.size++;
		Node newNode = new Node(position);
		newNode.setNext(this.head);
		this.head.setPrev(newNode);
		this.head = newNode;
	}

	public void removeFromTail() {
		int[] position = this.tail.getPosition();
		String posKey = position[0] + "," + position[1];
		this.bodyPositions.remove(posKey);
		Node prevNode = this.tail.getPrev();
		prevNode.setNext(null);
		this.tail.setNext(null);
		this.tail.setPrev(null);
		this.tail = prevNode;
		this.size--;
	}
}

class SnakeBoard {
	private int rows;
	private int cols;
	private Snake snake;

	public SnakeBoard(int rows, int cols) {
		this.rows = rows;
		this.cols = cols;
		this.snake = new Snake();
	}

	public int getRows() {
		return this.rows;
	}

	public int getCols() {
		return this.cols;
	}

	public Snake getSnake() {
		return this.snake;
	}
}

class SnakeGameController {
	private SnakeBoard snakeBoard;
	private String[] foodPositions;
	private int foodIdx;

	public SnakeGameController(int rows, int cols, String[] foodPositions) {
		this.snakeBoard = new SnakeBoard(rows, cols);
		this.foodPositions = foodPositions;
		this.foodIdx = 0;
	}

	public int move(String dir) {
		int[] newPosition = this.computeNextPosition(dir);
		if (!this.isValidPosition(newPosition)) {
			return -1;
		}
		boolean hasFood = this.hasFood(newPosition);
		Snake snake = this.snakeBoard.getSnake();
		if (this.willCollide(newPosition, hasFood)) {
			return -1;
		}
		snake.addToFront(newPosition);
		if (!hasFood) {
			snake.removeFromTail();
		} else {
			this.foodIdx++;
		}
		return snake.getScore();
	}

	private boolean hasFood(int[] newPosition) {
		return this.foodIdx < this.foodPositions.length
				&& this.foodPositions[this.foodIdx].equals(newPosition[0] + "," + newPosition[1]);
	}

	private boolean willCollide(int[] newPosition, boolean willGrow) {
		Snake snake = this.snakeBoard.getSnake();
		boolean hasCollision = false;
		if (willGrow) {
			hasCollision = snake.hasPosition(newPosition);
		} else {
			int[] tailPosition = snake.getTailPosition();
			boolean isNewPosAtTail = tailPosition[0] == newPosition[0] && tailPosition[1] == newPosition[1];
			hasCollision = !isNewPosAtTail && snake.hasPosition(newPosition);
		}
		return hasCollision;
	}

	private int[] computeNextPosition(String dir) {
		int[] currPosition = this.snakeBoard.getSnake().getHeadPosition();
		int[] nextPosition = null;
		switch (dir) {
		case "U":
			nextPosition = new int[] { currPosition[0] - 1, currPosition[1] };
			break;
		case "D":
			nextPosition = new int[] { currPosition[0] + 1, currPosition[1] };
			break;
		case "L":
			nextPosition = new int[] { currPosition[0], currPosition[1] - 1 };
			break;
		case "R":
			nextPosition = new int[] { currPosition[0], currPosition[1] + 1 };
		}
		return nextPosition;
	}

	private boolean isValidPosition(int[] position) {
		int rowCount = this.snakeBoard.getRows();
		int colCount = this.snakeBoard.getCols();
		if (position[0] < 0 || position[0] >= rowCount || position[1] < 0 || position[1] >= colCount) {
			return false;
		}
		return true;
	}
}

public class SnakeGame {

}