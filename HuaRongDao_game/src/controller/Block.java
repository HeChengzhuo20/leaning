package controller;

import model.Direction;

public class Block {
    public final int row;
    public final int col;
    public final BlockType type;
    public final int id;
    private Direction direction;

    public Block(int row, int col, BlockType type, int id) {
        this.row = row;
        this.col = col;
        this.type = type;
        this.id = id;
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public Direction getDirection() {
        return direction;
    }
}
