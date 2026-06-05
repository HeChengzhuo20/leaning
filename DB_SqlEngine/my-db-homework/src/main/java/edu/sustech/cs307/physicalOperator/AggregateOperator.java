package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;

import java.util.ArrayList;

public class AggregateOperator implements PhysicalOperator {

    private final PhysicalOperator child;
    private final String funcName;   // COUNT, MAX, MIN
    private final String columnName; // "*" or column name
    private final String tableName;
    private Value result;
    private boolean isDone;

    public AggregateOperator(PhysicalOperator child, String funcName,
                             String columnName, String tableName) {
        this.child = child;
        this.funcName = funcName.toUpperCase();
        this.columnName = columnName;
        this.tableName = tableName;
        this.result = null;
        this.isDone = false;
    }

    @Override
    public boolean hasNext() {
        return !isDone;
    }

    @Override
    public void Begin() throws DBException {
        child.Begin();
        long count = 0;
        Value maxVal = null;
        Value minVal = null;

        while (child.hasNext()) {
            child.Next();
            Tuple tuple = child.Current();
            if (tuple == null) continue;

            switch (funcName) {
                case "COUNT" -> {
                    if ("*".equals(columnName)) {
                        count++;
                    } else {
                        try {
                            Value v = tuple.getValue(new TabCol(tableName, columnName));
                            if (v != null && v.value != null) count++;
                        } catch (DBException e) { count++; }
                    }
                }
                case "MAX" -> {
                    Value v = tuple.getValue(new TabCol(tableName, columnName));
                    if (v != null && (maxVal == null
                            || compareValue(v, maxVal) > 0)) {
                        maxVal = v;
                    }
                }
                case "MIN" -> {
                    Value v = tuple.getValue(new TabCol(tableName, columnName));
                    if (v != null && (minVal == null
                            || compareValue(v, minVal) < 0)) {
                        minVal = v;
                    }
                }
            }
        }

        switch (funcName) {
            case "COUNT" -> result = new Value(count, ValueType.INTEGER);
            case "MAX" -> result = maxVal;
            case "MIN" -> result = minVal;
        }
    }

    @Override
    public void Next() { isDone = true; }

    @Override
    public Tuple Current() {
        ArrayList<Value> values = new ArrayList<>();
        values.add(result != null ? result : new Value(0L, ValueType.INTEGER));
        return new TempTuple(values);
    }

    @Override
    public void Close() { child.Close(); }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        ArrayList<ColumnMeta> schema = new ArrayList<>();
        schema.add(new ColumnMeta(funcName.toLowerCase(),
                columnName, ValueType.INTEGER, 0, 0));
        return schema;
    }

    private static int compareValue(Value a, Value b) {
        try {
            return edu.sustech.cs307.value.ValueComparer.compare(a, b);
        } catch (DBException e) {
            return 0;
        }
    }
}
