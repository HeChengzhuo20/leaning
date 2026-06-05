package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;

import java.util.ArrayList;

public class CountOperator implements PhysicalOperator {

    private final PhysicalOperator child;
    private final String countColumn;
    private long count;
    private boolean isDone;

    public CountOperator(PhysicalOperator child, String countColumn) {
        this.child = child;
        this.countColumn = countColumn;
        this.count = 0;
        this.isDone = false;
    }

    @Override
    public boolean hasNext() {
        return !isDone;
    }

    @Override
    public void Begin() throws DBException {
        child.Begin();
        count = 0;
        while (child.hasNext()) {
            child.Next();
            Tuple tuple = child.Current();
            if (tuple != null) {
                if ("*".equals(countColumn)) {
                    count++;
                } else {
                    // COUNT(column): only count non-null values
                    try {
                        Value[] values = tuple.getValues();
                        for (Value v : values) {
                            if (v != null && v.value != null) {
                                count++;
                                break; // count the row if any column has a value
                            }
                        }
                    } catch (DBException e) {
                        count++; // fallback: count the row
                    }
                }
            }
        }
    }

    @Override
    public void Next() {
        isDone = true;
    }

    @Override
    public Tuple Current() {
        ArrayList<Value> values = new ArrayList<>();
        values.add(new Value(count, ValueType.INTEGER));
        return new TempTuple(values);
    }

    @Override
    public void Close() {
        child.Close();
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        ArrayList<ColumnMeta> schema = new ArrayList<>();
        schema.add(new ColumnMeta("count", countColumn, ValueType.INTEGER, 0, 0));
        return schema;
    }
}
