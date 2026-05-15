package NoOfIsland2;
import java.util.*;

class Cell {
    int row;
    int col;

    public Cell(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public boolean isEquals(Cell other) {
        return this.row == other.row && this.col == other.col;
    }
}

class DSU {
    int m;
    int n;
    Cell[][] parent;
    int[][] rank;

    public DSU(int m, int n) {
        this.m = m;
        this.n = n;
        this.parent = new Cell[m][n];
        this.rank = new int[m][n];
    }

    public void initializeCell(Cell cell) {
        this.parent[cell.row][cell.col] = cell;
    }

    public boolean union(Cell c1, Cell c2) {
        Cell parent1 = findParent(c1);
        Cell parent2 = findParent(c2);
        if (parent1.isEquals(parent2)) {
            return false;
        }
        int rank1 = this.rank[parent1.row][parent1.col];
        int rank2 = this.rank[parent2.row][parent2.col];
        if (rank1 == rank2) {
            this.parent[parent1.row][parent1.col] = parent2;
            this.rank[parent2.row][parent2.col]++;
        } else if (rank1 < rank2) {
            this.parent[parent1.row][parent1.col] = parent2;
        } else if (rank1 > rank2) {
            this.parent[parent2.row][parent2.col] = parent1;
        }
        return true;
    }

    public Cell findParent(Cell cell) {
        if (this.parent[cell.row][cell.col].isEquals(cell)) {
            return cell;
        }
        Cell parent = findParent(this.parent[cell.row][cell.col]);
        this.parent[cell.row][cell.col] = parent;
        return parent;
    }
}

class Solution {
    public List<Integer> numIslands2(int m, int n, int[][] positions) {
        DSU unionFind = new DSU(m, n);
        List<Integer> noOfIslands = new ArrayList<>();
        int currIslands = 0;
        int[][] grid = new int[m][n];
        for (int[] position : positions) {
            int row = position[0];
            int col = position[1];
            if (grid[row][col] == 1) {
                noOfIslands.add(currIslands);
                continue;
            }
            grid[row][col] = 1;
            Cell currCell = new Cell(row, col);
            currIslands++;
            unionFind.initializeCell(currCell);
            // top neighbour
            if (row - 1 >= 0 && grid[row - 1][col] == 1) {
                Cell topParent = unionFind.findParent(new Cell(row - 1, col));
                Cell currParent = unionFind.findParent(currCell);
                if (unionFind.union(topParent, currParent)) {
                    currIslands--;
                }
            }
            // bottom neighbour
            if (row + 1 < m && grid[row + 1][col] == 1) {
                Cell bottomParent = unionFind.findParent(new Cell(row + 1, col));
                Cell currParent = unionFind.findParent(currCell);
                if (unionFind.union(bottomParent, currParent)) {
                    currIslands--;
                }
            }
            // left neighbour
            if (col - 1 >= 0 && grid[row][col - 1] == 1) {
                Cell leftParent = unionFind.findParent(new Cell(row, col - 1));
                Cell currParent = unionFind.findParent(currCell);
                if (unionFind.union(leftParent, currParent)) {
                    currIslands--;
                }
            }
            // right neighbour
            if (col + 1 < n && grid[row][col + 1] == 1) {
                Cell rightParent = unionFind.findParent(new Cell(row, col + 1));
                Cell currParent = unionFind.findParent(currCell);
                if (unionFind.union(rightParent, currParent)) {
                    currIslands--;
                }
            }
            noOfIslands.add(currIslands);
        }
        return noOfIslands;
    }
}