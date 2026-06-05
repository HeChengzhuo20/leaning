
package controller;

import model.Direction;
import model.MapModel;
import java.util.*;

public class ASTarSolver {
    private final MapModel model;
    private final int targetRow;
    private final int targetCol;

    public ASTarSolver(MapModel model) {
        this.model = model;
        this.targetRow = model.getHeight() - 1;
        this.targetCol = 1; // 根据胜利条件调整目标列
    }

   /* public List<int[][]> solve() {
        PriorityQueue<Node> open = new PriorityQueue<>();
        Set<String> visited = new HashSet<>();

        // 初始节点：移动方向为null，主坐标为(-1, -1)
        int[][] initialState = model.getMatrix();
        open.add(new Node(initialState, null, null, -1, -1, 0));

        while (!open.isEmpty()) {
            Node current = open.poll();
            int[][] currentState = current.getState();

            // 胜利条件检查
            if (isGoal(currentState)) {
                return buildPath(current);
            }

            // 状态去重（使用矩阵哈希）
            String stateKey = Arrays.deepToString(currentState);
            if (visited.contains(stateKey)) continue;
            visited.add(stateKey);

            // 生成所有可能的邻居节点
            for (Node neighbor : generateNeighbors(current)) {
                open.add(neighbor);
            }
        }
        return null;
    }*/
   public List<Node> solve() { // 返回 Node 列表，而非 int[][]
       PriorityQueue<Node> open = new PriorityQueue<>();
       Set<String> visited = new HashSet<>();

       int[][] initialState = model.getMatrix();
       open.add(new Node(initialState, null, null, -1, -1, 0));

       while (!open.isEmpty()) {
           Node current = open.poll();
           if (isGoal(current.getState())) {
               return buildPath(current); // 返回 Node 列表
           }

           String stateKey = Arrays.deepToString(current.getState());
           if (visited.contains(stateKey)) continue;
           visited.add(stateKey);

           for (Node neighbor : generateNeighbors(current)) {
               open.add(neighbor);
           }
       }
       return null;
   }


    /*private List<Node> generateNeighbors(Node node) {
        List<Node> neighbors = new ArrayList<>();
        int[][] state = node.getState();
        List<Block> blocks = identifyBlocks(state);

        for (Block block : blocks) {
            for (Direction dir : Direction.values()) {
                if (canMove(state, block, dir)) {
                    int[][] newState = applyMove(state, block, dir);
                    neighbors.add(new Node(
                            newState,       // 新状态
                            node,           // 父节点
                            dir,             // 移动方向
                            block.row,       // 被移动方块的主坐标行
                            block.col,       // 被移动方块的主坐标列
                            node.getG() + 1       // 步数+1
                    ));
                }
            }
        }
        return neighbors;
    }*/
    private List<Node> generateNeighbors(Node node) {
        List<Node> neighbors = new ArrayList<>();
        int[][] state = node.getState();
        List<Block> blocks = identifyBlocks(state);

        for (Block block : blocks) {
            for (Direction dir : Direction.values()) {
                if (canMove(state, block, dir)) {
                    int[][] newState = applyMove(state, block, dir);
                    // 将移动方向 dir 和主坐标传递给新节点
                    neighbors.add(new Node(
                            newState, node, dir, block.row, block.col, node.getG() + 1
                    ));
                }
            }
        }
        return neighbors;
    }



private List<Node> buildPath(Node node) {
        List<Node> path = new ArrayList<>();
        //LinkedList<int[][]> path = new LinkedList<>();
        while (node != null) {
            path.add(node);
            //path.addFirst(node.getState());
            node = node.getParent();
        }
        return path;
    }

    private boolean canMove(int[][] state, Block block, Direction dir) {
        switch (block.type) {
            case SINGLE:
                return canMoveSingle(state, block, dir);
            case HORIZONTAL:
                return canMoveHorizontal(state, block, dir);
            case VERTICAL:
                return canMoveVertical(state, block, dir);
            case BIG:
                return canMoveBig(state, block, dir);
            default:
                return false;
        }
    }

    private boolean canMoveBig(int[][] state, Block block, Direction dir) {
        int row = block.row;
        int col = block.col;
        switch (dir) {
            case LEFT:if(col > 0 && state[row][col - 1] == 0&&state[row + 1][col-1] == 0)block.setDirection(Direction.LEFT);
                return col > 0 && state[row][col - 1] == 0&&state[row + 1][col-1] == 0;
            case RIGHT:if (col + 2 < state[0].length && state[row][col + 2] == 0&& state[row+1][col + 2] == 0)block.setDirection(Direction.RIGHT);
                return col + 2 < state[0].length && state[row][col + 2] == 0&& state[row+1][col + 2] == 0;
            case UP:if (row > 0 && state[row - 1][col] == 0 && state[row - 1][col + 1] == 0)block.setDirection(Direction.UP);
                return row > 0 && state[row - 1][col] == 0 && state[row - 1][col + 1] == 0;
            case DOWN:if(row + 2 < state.length && state[row + 2][col] == 0 && state[row + 2][col + 1] == 0)block.setDirection(Direction.DOWN);
                return row + 2 < state.length && state[row + 2][col] == 0 && state[row + 2][col + 1] == 0;
            default:
                return false;
        }
    }

    private boolean canMoveVertical(int[][] state, Block block, Direction dir) {
        int row = block.row;
        int col = block.col;
        switch (dir) {
            case LEFT:if (col > 0 && state[row][col - 1] == 0&&state[row + 1][col-1] == 0)block.setDirection(Direction.LEFT);
                return col > 0 && state[row][col - 1] == 0&&state[row + 1][col-1] == 0;
            case RIGHT:if (col + 1< state[0].length && state[row][col + 1] == 0&& state[row+1][col + 1] == 0)block.setDirection(Direction.RIGHT);
                return col + 1< state[0].length && state[row][col + 1] == 0&& state[row+1][col + 1] == 0;
            case UP:if (row > 0 && state[row - 1][col] == 0 )block.setDirection(Direction.UP);
                return row > 0 && state[row - 1][col] == 0 ;
            case DOWN:if (row + 2< state.length && state[row + 2][col] == 0)block.setDirection(Direction.DOWN);
                return row + 2 < state.length && state[row + 2][col] == 0;
            default:
                return false;
        }
    }

    private boolean canMoveHorizontal(int[][] state, Block block, Direction dir) {
        int row = block.row;
        int col = block.col;
        switch (dir) {
            case LEFT:if (col > 0 && state[row][col - 1] == 0)block.setDirection(Direction.LEFT);
                return col > 0 && state[row][col - 1] == 0;
            case RIGHT:if (col + 2 < state[0].length && state[row][col + 2] == 0)block.setDirection(Direction.RIGHT);
                return col + 2 < state[0].length && state[row][col + 2] == 0;
            case UP:if (row > 0 && state[row - 1][col] == 0 && state[row - 1][col + 1] == 0)block.setDirection(Direction.UP);
                return row > 0 && state[row - 1][col] == 0 && state[row - 1][col + 1] == 0;
            case DOWN:if ( row + 1 < state.length && state[row + 1][col] == 0 && state[row + 1][col + 1] == 0)block.setDirection(Direction.DOWN);
                return row + 1 < state.length && state[row + 1][col] == 0 && state[row + 1][col + 1] == 0;
            default:
                return false;
        }
    }

    private boolean canMoveSingle(int[][] state, Block block, Direction dir) {
        int row = block.row;
        int col = block.col;
        switch (dir) {
            case LEFT:if (col > 0 && state[row][col - 1] == 0)block.setDirection(Direction.LEFT);
                return col > 0 && state[row][col - 1] == 0;
            case RIGHT:if (col + 1< state[0].length && state[row][col + 1] == 0)block.setDirection(Direction.RIGHT);
                return col + 1< state[0].length && state[row][col + 1] == 0;
            case UP:if (row > 0 && state[row - 1][col] == 0)block.setDirection(Direction.UP);
                return row > 0 && state[row - 1][col] == 0;
            case DOWN:if (row + 1 < state.length && state[row + 1][col] == 0)block.setDirection(Direction.DOWN);
                return row + 1 < state.length && state[row + 1][col] == 0 ;
            default:
                return false;
        }

    }





















    private int[][] applyMove(int[][] state, Block block, Direction dir) {
        int[][] newState = deepCopy(state);
        int width = 1, height = 1;
        switch (block.type) {
            case HORIZONTAL: width = 2; break;
            case VERTICAL: height = 2; break;
            case BIG: width = 2; height = 2; break;
        }

        // 清空原位置
        for (int i = block.row; i < block.row + height; i++) {
            for (int j = block.col; j < block.col + width; j++) {
                newState[i][j] = 0;
            }
        }

        // 设置新位置
        int newRow = block.row + dir.getRow();
        int newCol = block.col + dir.getCol();
        for (int i = newRow; i < newRow + height; i++) {
            for (int j = newCol; j < newCol + width; j++) {
                newState[i][j] = block.id;
            }
        }
        return newState;
    }

    private boolean isGoal(int[][] state) {
        return state[targetRow][targetCol] == 4 &&
                state[targetRow][targetCol + 1] == 4;
    }

    private int[][] deepCopy(int[][] matrix) {
        return Arrays.stream(matrix).map(int[]::clone).toArray(int[][]::new);
    }
    public List<Block> identifyBlocks(int[][] state) {
        List<Block> blocks = new ArrayList<>();
        boolean[][] visited = new boolean[state.length][state[0].length];

        for (int row = 0; row < state.length; row++) {
            for (int col = 0; col < state[0].length; col++) {
                if (state[row][col] == 0 || visited[row][col]) continue;

                int blockId = state[row][col];
                BlockType type = BlockType.UNKNOWN;
                int width = 1, height = 1;

                // 识别方块类型（仅处理主坐标）
                switch (blockId) {
                    case 1: // 1x1
                        type = BlockType.SINGLE;
                        break;
                    case 2: // 1x2
                        if (col + 1 < state[0].length && state[row][col + 1] == 2) {
                            type = BlockType.HORIZONTAL;
                            width = 2;
                        }
                        break;
                    case 3: // 2x1
                        if (row + 1 < state.length && state[row + 1][col] == 3) {
                            type = BlockType.VERTICAL;
                            height = 2;
                        }
                        break;
                    case 4: // 2x2
                        if (row + 1 < state.length && col + 1 < state[0].length &&
                                state[row][col + 1] == 4 && state[row + 1][col] == 4) {
                            type = BlockType.BIG;
                            width = 2;
                            height = 2;
                        }
                        break;
                }

                if (type != BlockType.UNKNOWN) {
                    blocks.add(new Block(row, col, type, blockId));
                    // 标记已访问的单元格
                    for (int i = row; i < row + height; i++) {
                        for (int j = col; j < col + width; j++) {
                            visited[i][j] = true;
                        }
                    }
                }
            }
        }
        return blocks;
    }
}