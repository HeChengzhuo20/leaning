package edu.sustech.cs307.logicalOperator;

import java.util.Collections;

public class LogicalCountOperator extends LogicalOperator {
    private final String countColumn; // "*" or column name
    private final LogicalOperator child;

    public LogicalCountOperator(LogicalOperator child, String countColumn) {
        super(Collections.singletonList(child));
        this.child = child;
        this.countColumn = countColumn;
    }

    public LogicalOperator getChild() {
        return child;
    }

    public String getCountColumn() {
        return countColumn;
    }

    @Override
    public String toString() {
        return "CountOperator(column=" + countColumn + ")\n"
                + " └── " + child.toString().replace("\n", "\n      ");
    }
}
