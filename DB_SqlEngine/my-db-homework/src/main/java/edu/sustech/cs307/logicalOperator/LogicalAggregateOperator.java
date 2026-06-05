package edu.sustech.cs307.logicalOperator;

import java.util.Collections;

public class LogicalAggregateOperator extends LogicalOperator {
    private final String funcName;   // COUNT, MAX, MIN
    private final String columnName;
    private final String tableName;
    private final LogicalOperator child;

    public LogicalAggregateOperator(LogicalOperator child, String funcName,
                                    String columnName, String tableName) {
        super(Collections.singletonList(child));
        this.child = child;
        this.funcName = funcName;
        this.columnName = columnName;
        this.tableName = tableName;
    }

    public LogicalOperator getChild() { return child; }
    public String getFuncName() { return funcName; }
    public String getColumnName() { return columnName; }
    public String getTableName() { return tableName; }

    @Override
    public String toString() {
        return funcName + "(" + columnName + ")\n"
                + " └── " + child.toString().replace("\n", "\n      ");
    }
}
