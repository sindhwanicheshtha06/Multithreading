package TicTacToe;

import java.util.*;

class Board {
	private int size;
	private char[][] cells;

	public Board(int size) {
		this.size = size;
		this.cells = new char[size][size];
		this.initializeCells();
	}

	private void initializeCells() {
		for (int i = 0; i < cells.length; i++) {
			Arrays.fill(this.cells[i], '-');
		}
	}

	public void setSymbol(int rowIdx, int colIdx, char symbol) throws Exception {
		if (rowIdx < 0 || rowIdx >= size || colIdx < 0 || colIdx >= size) {
			throw new Exception("Invalid position");
		}
		if (this.cells[rowIdx][colIdx] != '-') {
			throw new Exception("Cell is already occupied");
		}
		this.cells[rowIdx][colIdx] = symbol;
	}

	public int getSize() {
		return this.size;
	}

	public char getSymbolAt(int rowIdx, int colIdx) {
		return this.cells[rowIdx][colIdx];
	}
}

class Player {
	private int playerId;
	private char symbol;

	public Player(int playerId, char symbol) {
		this.playerId = playerId;
		this.symbol = symbol;
	}

	public char getSymbol() {
		return this.symbol;
	}

	public int getPlayerId() {
		return this.playerId;
	}
}

interface IWinningStrategy {
	boolean hasWon(Board board, char symbol, int rowIdx, int colIdx);
}

class DefaultWinningStrategy implements IWinningStrategy {

	@Override
	public boolean hasWon(Board board, char symbol, int rowIdx, int colIdx) {
		boolean hasWon = true;
		int n = board.getSize();
		// row win
		for (int i = 0; i < n; i++) {
			if (board.getSymbolAt(rowIdx, i) != symbol) {
				hasWon = false;
				break;
			}
		}
		if (hasWon == true) {
			return true;
		}
		hasWon = true;
		// colWin
		for (int i = 0; i < n; i++) {
			if (board.getSymbolAt(i, colIdx) != symbol) {
				hasWon = false;
				break;
			}
		}
		if (hasWon == true) {
			return true;
		}
		// diagonal win
		if (rowIdx == colIdx) {
			hasWon = true;
			for (int i = 0; i < n; i++) {
				if (board.getSymbolAt(i, i) != symbol) {
					hasWon = false;
					break;
				}
			}
			if (hasWon == true) {
				return true;
			}
		}
		// anti diagonal
		if (rowIdx + colIdx == n - 1) {
			hasWon = true;
			for (int i = 0; i < n; i++) {
				if (board.getSymbolAt(i, n - i - 1) != symbol) {
					hasWon = false;
					break;
				}
			}
			if (hasWon == true) {
				return true;
			}
		}
		return false;
	}

}

class GameController {
	private Board board;
	private Player[] players;
	private IWinningStrategy winningStrategy;

	public GameController(int size, IWinningStrategy winningStrategy) {
		this.board = new Board(size);
		this.players = new Player[2];
		this.winningStrategy = winningStrategy;
		this.initializePlayers();
	}

	public void initializePlayers() {
		Player player1 = new Player(1, 'O');
		Player player2 = new Player(2, 'X');
		this.players[0] = player1;
		this.players[1] = player2;
	}

	public int doMove(int rowIdx, int colIdx, int playerId) throws Exception {
		Player player = this.players[playerId - 1];
		this.board.setSymbol(rowIdx, colIdx, player.getSymbol());
		if (this.winningStrategy.hasWon(board, player.getSymbol(), rowIdx, colIdx)) {
			return player.getPlayerId();
		}
		return 0;
	}
}

public class TicTacToe {

}
