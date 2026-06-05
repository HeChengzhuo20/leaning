package controller;

import model.Direction;
import java.util.Arrays;

/*public class Node implements Comparable<Node> {
    private final int[][] state;
    private final Node parent;
    private final Direction moveDir;    // 移动方向
    private final int movedRow;         // 被移动方块的主坐标行
    private final int movedCol;         // 被移动方块的主坐标列
    private final int g;                // 已走步数
    private final int h;                // 启发式估值
    private final int f;                // f = g + h

    // 修正后的构造函数（6个参数）
    public Node(int[][] state, Node parent, Direction moveDir, int movedRow, int movedCol, int g) {
        this.state = deepCopy(state);
        this.parent = parent;
        this.moveDir = moveDir;
        this.movedRow = movedRow;
        this.movedCol = movedCol;
        this.g = g;
        this.h = calculateHeuristic();
        this.f = g + h;
    }

    // 深拷贝二维数组
    private int[][] deepCopy(int[][] matrix) {
        return Arrays.stream(matrix).map(int[]::clone).toArray(int[][]::new);
    }

    // 计算启发式估值（主方块到目标位置的曼哈顿距离）
    private int calculateHeuristic() {
        int targetRow = state.length - 1;
        int targetCol = 1;
        for (int i = 0; i < state.length; i++) {
            for (int j = 0; j < state[0].length; j++) {
                if (state[i][j] == 4) { // 主方块ID=4
                    return Math.abs(i - targetRow) + Math.abs(j - targetCol);
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    @Override
    public int compareTo(Node other) {
        return Integer.compare(this.f, other.f);
    }

    // Getter方法
    public int[][] getState() { return deepCopy(state); }
    public Direction getMoveDir() { return moveDir; }
    public int getMovedRow() { return movedRow; }
    public int getMovedCol() { return movedCol; }
    public Node getParent() { return parent; }

    public int getG() {
        return g;
    }
}*/
public class Node implements Comparable<Node> {
    private final int[][] state;
    private final Node parent;
    private final Direction moveDir;    // 移动方向
    private final int movedRow;         // 被移动方块的主坐标行
    private final int movedCol;         // 被移动方块的主坐标列
    private final int g, h, f;

    // 构造函数（新增 moveDir 参数）
    public Node(int[][] state, Node parent, Direction moveDir, int movedRow, int movedCol, int g) {
        this.state = deepCopy(state);
        this.parent = parent;
        this.moveDir = moveDir;
        this.movedRow = movedRow;
        this.movedCol = movedCol;
        this.g = g;
        this.h = calculateHeuristic();
        this.f = g + h;
    }

    // Getter 方法
    public Direction getMoveDir() { return moveDir; }
    public int getMovedRow() { return movedRow; }
    public int getMovedCol() { return movedCol; }
    private int[][] deepCopy(int[][] matrix) {
        return Arrays.stream(matrix).map(int[]::clone).toArray(int[][]::new);
    }

    public int getG() {
        return g;
    }

    public Node getParent() {
        return parent;
    }

    public int[][] getState() {
        return state;
    }

    // 计算启发式估值（主方块到目标位置的曼哈顿距离）
    private int calculateHeuristic() {
        int targetRow = state.length - 1;
        int targetCol = 1;
        for (int i = 0; i < state.length; i++) {
            for (int j = 0; j < state[0].length; j++) {
                if (state[i][j] == 4) { // 主方块ID=4
                    return Math.abs(i - targetRow) + Math.abs(j - targetCol);
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    @Override
    public int compareTo(Node other) {
        return Integer.compare(this.f, other.f);
    }

}