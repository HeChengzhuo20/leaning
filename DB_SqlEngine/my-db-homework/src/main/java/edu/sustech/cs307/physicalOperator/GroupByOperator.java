package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueComparer;
import edu.sustech.cs307.value.ValueType;

import java.util.*;

public class GroupByOperator implements PhysicalOperator {

    private final PhysicalOperator child;
    private final List<String> groupByColumns;          // columns to group by
    private final List<String> aggFuncs;               // COUNT, MAX, MIN
    private final List<String> aggColumns;             // columns for each agg
    private final String tableName;
    private final List<ColumnMeta> outputCols;

    private List<Tuple> resultRows;
    private int cursor;
    private boolean isOpen;

    public GroupByOperator(PhysicalOperator child, List<String> groupByColumns,
                           List<String> aggFuncs, List<String> aggColumns,
                           String tableName) {
        this.child = child;
        this.groupByColumns = groupByColumns;
        this.aggFuncs = aggFuncs;
        this.aggColumns = aggColumns;
        this.tableName = tableName;
        this.outputCols = new ArrayList<>();
        this.resultRows = new ArrayList<>();
        buildOutputSchema();
    }

    @Override
    public boolean hasNext() {
        return isOpen && cursor < resultRows.size();
    }

    @Override
    public void Begin() throws DBException {
        child.Begin();
        // key: group-by values as string, value: list of rows in this group
        Map<String, List<Tuple>> groups = new LinkedHashMap<>();
        List<String> keyOrder = new ArrayList<>();

        while (child.hasNext()) {
            child.Next();
            Tuple tuple = child.Current();
            if (tuple == null) continue;

            String key = buildGroupKey(tuple);
            if (!groups.containsKey(key)) {
                groups.put(key, new ArrayList<>());
                keyOrder.add(key);
            }
            groups.get(key).add(tuple);
        }

        resultRows = new ArrayList<>();

        for (String key : keyOrder) {
            List<Tuple> groupRows = groups.get(key);
            resultRows.add(computeAggregates(groupRows));
        }
        cursor = 0;
        isOpen = true;
    }

    private String buildGroupKey(Tuple tuple) throws DBException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < groupByColumns.size(); i++) {
            Value v = tuple.getValue(new TabCol(tableName, groupByColumns.get(i)));
            sb.append(v != null ? v.toString() : "NULL");
            if (i < groupByColumns.size() - 1) sb.append("|");
        }
        return sb.toString();
    }

    private Tuple computeAggregates(List<Tuple> groupRows) throws DBException {
        List<Value> values = new ArrayList<>();

        // add group-by column values (from first row)
        if (!groupRows.isEmpty()) {
            Tuple first = groupRows.get(0);
            for (String gbCol : groupByColumns) {
                values.add(first.getValue(new TabCol(tableName, gbCol)));
            }
        }

        // compute aggregates
        for (int i = 0; i < aggFuncs.size(); i++) {
            String func = aggFuncs.get(i).toUpperCase();
            String col = aggColumns.get(i);

            switch (func) {
                case "COUNT" -> {
                    if ("*".equals(col)) {
                        values.add(new Value((long) groupRows.size(), ValueType.INTEGER));
                    } else {
                        long cnt = 0;
                        for (Tuple row : groupRows) {
                            Value v = row.getValue(new TabCol(tableName, col));
                            if (v != null && v.value != null) cnt++;
                        }
                        values.add(new Value(cnt, ValueType.INTEGER));
                    }
                }
                case "MAX" -> {
                    Value maxV = null;
                    for (Tuple row : groupRows) {
                        Value v = row.getValue(new TabCol(tableName, col));
                        if (v != null && (maxV == null
                                || ValueComparer.compare(v, maxV) > 0)) {
                            maxV = v;
                        }
                    }
                    values.add(maxV != null ? maxV
                            : new Value(0L, ValueType.INTEGER));
                }
                case "MIN" -> {
                    Value minV = null;
                    for (Tuple row : groupRows) {
                        Value v = row.getValue(new TabCol(tableName, col));
                        if (v != null && (minV == null
                                || ValueComparer.compare(v, minV) < 0)) {
                            minV = v;
                        }
                    }
                    values.add(minV != null ? minV
                            : new Value(0L, ValueType.INTEGER));
                }
            }
        }

        return new TempTuple(values);
    }

    private void buildOutputSchema() {
        outputCols.clear();
        for (String gbCol : groupByColumns) {
            ColumnMeta source = findColumn(gbCol);
            ValueType type = source == null ? ValueType.CHAR : source.type;
            outputCols.add(new ColumnMeta(tableName, gbCol, type, 0, 0));
        }
        for (int i = 0; i < aggFuncs.size(); i++) {
            ValueType type = ValueType.INTEGER;
            if (!"COUNT".equalsIgnoreCase(aggFuncs.get(i))) {
                ColumnMeta source = findColumn(aggColumns.get(i));
                if (source != null) {
                    type = source.type;
                }
            }
            outputCols.add(new ColumnMeta(
                    aggFuncs.get(i).toLowerCase(), aggColumns.get(i),
                    type, 0, 0));
        }
    }

    private ColumnMeta findColumn(String columnName) {
        for (ColumnMeta column : child.outputSchema()) {
            if (column.name.equalsIgnoreCase(columnName)) {
                return column;
            }
        }
        return null;
    }

    @Override
    public void Next() { cursor++; }

    @Override
    public Tuple Current() {
        return cursor <= resultRows.size() ? resultRows.get(cursor - 1) : null;
    }

    @Override
    public void Close() { child.Close(); isOpen = false; }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        return new ArrayList<>(outputCols);
    }
}
