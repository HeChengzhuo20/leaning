package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueComparer;

import java.util.ArrayList;
import java.util.List;

public class SortOperator implements PhysicalOperator {

    private final PhysicalOperator child;
    private final List<TabCol> sortColumns;
    private final List<Boolean> ascending; // true = ASC, false = DESC
    private final String tableName;

    private List<Tuple> sortedRows;
    private int cursor;
    private boolean isOpen;

    public SortOperator(PhysicalOperator child, List<TabCol> sortColumns,
                        List<Boolean> ascending, String tableName) {
        this.child = child;
        this.sortColumns = sortColumns;
        this.ascending = ascending;
        this.tableName = tableName;
    }

    @Override
    public boolean hasNext() {
        return isOpen && cursor < sortedRows.size();
    }

    @Override
    public void Begin() throws DBException {
        child.Begin();
        List<Tuple> rows = new ArrayList<>();
        while (child.hasNext()) {
            child.Next();
            Tuple tuple = child.Current();
            if (tuple != null) rows.add(tuple);
        }

        rows.sort((a, b) -> {
            for (int i = 0; i < sortColumns.size(); i++) {
                TabCol col = resolveSortColumn(sortColumns.get(i));
                boolean asc = ascending.get(i);
                try {
                    Value va = a.getValue(col);
                    Value vb = b.getValue(col);
                    if (va == null && vb == null) continue;
                    if (va == null) return asc ? -1 : 1;
                    if (vb == null) return asc ? 1 : -1;
                    int cmp = ValueComparer.compare(va, vb);
                    if (cmp != 0) return asc ? cmp : -cmp;
                } catch (DBException e) { /* skip this column on error */ }
            }
            return 0;
        });

        sortedRows = rows;
        cursor = 0;
        isOpen = true;
    }

    private TabCol resolveSortColumn(TabCol requested) {
        String requestedTable = requested.getTableName();
        if (requestedTable != null && !requestedTable.isEmpty()) {
            return requested;
        }
        for (ColumnMeta col : child.outputSchema()) {
            if (col.name.equalsIgnoreCase(requested.getColumnName())) {
                return new TabCol(col.tableName, col.name);
            }
        }
        return new TabCol(tableName, requested.getColumnName());
    }

    @Override
    public void Next() { cursor++; }

    @Override
    public Tuple Current() {
        return cursor <= sortedRows.size() ? sortedRows.get(cursor - 1) : null;
    }

    @Override
    public void Close() {
        child.Close();
        isOpen = false;
        sortedRows = null;
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        return child.outputSchema();
    }
}
