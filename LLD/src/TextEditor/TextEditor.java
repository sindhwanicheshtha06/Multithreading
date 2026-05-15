package TextEditor;

import java.util.*;

interface ICommand {
	boolean execute();

	void undo();
}

class AddTextCommand implements ICommand {

	private List<StringBuilder> existingText;
	private int row;
	private int col;
	private String text;

	public AddTextCommand(List<StringBuilder> existingText, int row, int col, String text) {
		this.existingText = existingText;
		this.row = row;
		this.col = col;
		this.text = text;
	}

	@Override
	public boolean execute() {
		int currRowCount = this.existingText.size();
		if (this.row > currRowCount) {
			return false;
		}
		if (this.row == currRowCount) {
			this.existingText.add(new StringBuilder());
		}
		StringBuilder rowString = this.existingText.get(this.row);
		if (this.col > rowString.length()) {
			return false;
		}
		rowString.insert(this.col, this.text);
		return true;
	}

	@Override
	public void undo() {
		StringBuilder rowString = this.existingText.get(this.row);
		rowString.delete(this.col, this.col + this.text.length());
	}

}

class DeleteTextCommand implements ICommand {

	private List<StringBuilder> existingText;
	private int row;
	private int startCol;
	private int length;
	private String text;

	public DeleteTextCommand(List<StringBuilder> existingText, int row, int startCol, int length) {
		this.existingText = existingText;
		this.row = row;
		this.startCol = startCol;
		this.length = length;
	}

	@Override
	public boolean execute() {
		int currRowCount = this.existingText.size();
		if (this.row >= currRowCount) {
			return false;
		}
		StringBuilder rowString = this.existingText.get(this.row);
		if (this.startCol + this.length > rowString.length()) {
			return false;
		}
		this.text = rowString.substring(this.startCol, this.startCol + this.length);
		rowString.delete(this.startCol, this.startCol + this.length);
		return true;
	}

	@Override
	public void undo() {
		StringBuilder rowString = this.existingText.get(this.row);
		rowString.insert(this.startCol, this.text);
	}

}

class InMemoryTextEditor {
	private List<StringBuilder> text;
	private Deque<ICommand> undoStack;
	private Deque<ICommand> redoStack;

	public InMemoryTextEditor() {
		this.text = new ArrayList<>();
		this.undoStack = new ArrayDeque<>();
		this.redoStack = new ArrayDeque<>();
	}

	public List<StringBuilder> getText() {
		return this.text;
	}

	public void addText(int row, int column, String text) {
		ICommand addText = new AddTextCommand(this.text, row, column, text);
		boolean isSuccessful = addText.execute();
		if (isSuccessful) {
			this.redoStack.clear();
			this.undoStack.add(addText);
		}
	}

	public void deleteText(int row, int startColumn, int length) {
		ICommand deleteText = new DeleteTextCommand(this.text, row, startColumn, length);
		boolean isSuccessful = deleteText.execute();
		if (isSuccessful) {
			this.redoStack.clear();
			this.undoStack.add(deleteText);
		}
	}

	public void undo() {
		if (this.undoStack.isEmpty()) {
			return;
		}
		ICommand lastExecutedCommand = this.undoStack.pop();
		lastExecutedCommand.undo();
		this.redoStack.add(lastExecutedCommand);
	}

	public void redo() {
		if (this.redoStack.isEmpty()) {
			return;
		}
		ICommand lastUndoCommand = this.redoStack.pop();
		boolean isSuccessful = lastUndoCommand.execute();
		if (isSuccessful) {
			this.undoStack.add(lastUndoCommand);
		}
	}
}

class TextEditorManager {
	private InMemoryTextEditor textEditor;

	public TextEditorManager(InMemoryTextEditor textEditor) {
		this.textEditor = textEditor;
	}

	public void addText(int row, int column, String text) {
		this.textEditor.addText(row, column, text);
	}

	public void deleteText(int row, int startColumn, int length) {
		this.textEditor.deleteText(row, startColumn, length);
	}

	public void undo() {
		this.textEditor.undo();
	}

	public void redo() {
		this.textEditor.redo();
	}
}

public class TextEditor {

}
