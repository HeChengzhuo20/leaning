package edu.sustech.cs307.logicalOperator;

import java.util.Collections;
import java.util.List;

public class LogicalGroupByOperator extends LogicalOperator {
    private final List<String> groupByColumns;
    private final List<String> aggFuncs;
    private final List<String> aggColumns;
    private final String tableName;
    private final LogicalOperator child;

    public LogicalGroupByOperator(LogicalOperator child, List<String> groupByColumns,
                                  List<String> aggFuncs, List<String> aggColumns,
                                  String tableName) {
        super(Collections.singletonList(child));
        this.child = child;
        this.groupByColumns = groupByColumns;
        this.aggFuncs = aggFuncs;
        this.aggColumns = aggColumns;
        this.tableName = tableName;
    }

    public LogicalOperator getChild() { return child; }
    public List<String> getGroupByColumns() { return groupByColumns; }
    public List<String> getAggFuncs() { return aggFuncs; }
    public List<String> getAggColumns() { return aggColumns; }
    public String getTableName() { return tableName; }

    @Override
    public String toString() {
        return "GroupBy(" + groupByColumns + ", aggs=" + aggFuncs + ")\n"
                + " └── " + child.toString().replace("\n", "\n      ");
    }
}
