package view.game;

import java.util.*;

class GameState implements Comparable<GameState> {
    private int[][] matrix;
    private GameState parent;
    private int g; // 实际代价
    private int h; // 启发式函数
    private int f; // 评估函数

    public GameState(int[][] matrix, GameState parent, int g, int h) {
        this.matrix = matrix;
        this.parent = parent;
        this.g = g;
        this.h = h;
        this.f = g + h;
    }

    public int[][] getMatrix() {
        return matrix;
    }

    public GameState getParent() {
        return parent;
    }

    public int getF() {
        return f;
    }

    @Override
    public int compareTo(GameState other) {
        return Integer.compare(this.f, other.f);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GameState gameState = (GameState) o;
        return Arrays.deepEquals(matrix, gameState.matrix);
    }

    @Override
    public int hashCode() {
        return Arrays.deepHashCode(matrix);
    }

    public int getG() {
        return g;
    }
}
