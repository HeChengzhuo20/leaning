package edu.sustech.cs307.logicalOperator;

import edu.sustech.cs307.meta.TabCol;

import java.util.Collections;
import java.util.List;

public class LogicalSortOperator extends LogicalOperator {
    private final List<TabCol> sortColumns;
    private final List<Boolean> ascending;
    private final String tableName;
    private final LogicalOperator child;

    public LogicalSortOperator(LogicalOperator child, List<TabCol> sortColumns,
                               List<Boolean> ascending, String tableName) {
        super(Collections.singletonList(child));
        this.child = child;
        this.sortColumns = sortColumns;
        this.ascending = ascending;
        this.tableName = tableName;
    }

    public LogicalOperator getChild() { return child; }
    public List<TabCol> getSortColumns() { return sortColumns; }
    public List<Boolean> getAscending() { return ascending; }
    public String getTableName() { return tableName; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Sort(");
        for (int i = 0; i < sortColumns.size(); i++) {
            sb.append(sortColumns.get(i))
              .append(ascending.get(i) ? " ASC" : " DESC");
            if (i < sortColumns.size() - 1) sb.append(", ");
        }
        sb.append(")\n └── ").append(child.toString().replace("\n", "\n      "));
        return sb.toString();
    }
}
