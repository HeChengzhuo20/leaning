package edu.sustech.cs307.physicalOperator;

import java.util.ArrayList;
import java.util.Collection;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.tuple.JoinTuple;
import edu.sustech.cs307.tuple.Tuple;
import net.sf.jsqlparser.expression.Expression;

public class NestedLoopJoinOperator implements PhysicalOperator {

    private PhysicalOperator leftOperator;
    private PhysicalOperator rightOperator;
    private Collection<Expression> joinExprs;
    private Tuple leftTuple;
    private Tuple rightTuple;
    private TabCol[] mergedSchema;
    private boolean isOpen = false;
    private boolean readyForNext = false;

    public NestedLoopJoinOperator(PhysicalOperator leftOperator, PhysicalOperator rightOperator,
            Collection<Expression> joinExprs) {
        this.leftOperator = leftOperator;
        this.rightOperator = rightOperator;
        this.joinExprs = joinExprs;
    }

    @Override
    public void Begin() throws DBException {
        leftOperator.Begin();
        rightOperator.Begin();
        if (leftOperator.hasNext()) {
            leftOperator.Next();
            leftTuple = leftOperator.Current();
        }
        isOpen = true;
        readyForNext = false;

        ArrayList<ColumnMeta> leftSchema = leftOperator.outputSchema();
        ArrayList<ColumnMeta> rightSchema = rightOperator.outputSchema();
        ArrayList<TabCol> schema = new ArrayList<>();
        if (leftSchema != null) {
            for (ColumnMeta col : leftSchema) {
                schema.add(new TabCol(col.tableName, col.name));
            }
        }
        if (rightSchema != null) {
            for (ColumnMeta col : rightSchema) {
                schema.add(new TabCol(col.tableName, col.name));
            }
        }
        mergedSchema = schema.toArray(new TabCol[0]);
    }

    @Override
    public boolean hasNext() throws DBException {
        if (!isOpen) {
            return false;
        }
        if (!readyForNext) {
            return findNext();
        }
        return leftTuple != null && rightTuple != null;
    }

    @Override
    public void Next() throws DBException {
        if (!isOpen) {
            return;
        }
        if (!readyForNext) {
            hasNext();
        }
        readyForNext = false;
    }

    @Override
    public Tuple Current() {
        if (leftTuple == null || rightTuple == null) {
            return null;
        }
        return new JoinTuple(leftTuple, rightTuple, mergedSchema);
    }

    @Override
    public void Close() {
        if (leftOperator != null) {
            leftOperator.Close();
        }
        if (rightOperator != null) {
            rightOperator.Close();
        }
        isOpen = false;
        leftTuple = null;
        rightTuple = null;
        readyForNext = false;
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        ArrayList<ColumnMeta> schema = new ArrayList<>();
        ArrayList<ColumnMeta> leftSchema = leftOperator.outputSchema();
        ArrayList<ColumnMeta> rightSchema = rightOperator.outputSchema();
        if (leftSchema != null) {
            schema.addAll(leftSchema);
        }
        if (rightSchema != null) {
            schema.addAll(rightSchema);
        }
        return schema;
    }

    private boolean findNext() throws DBException {
        while (leftTuple != null) {
            while (rightOperator.hasNext()) {
                rightOperator.Next();
                rightTuple = rightOperator.Current();
                if (rightTuple != null) {
                    readyForNext = true;
                    return true;
                }
            }
            // Right exhausted, advance left and reset right
            rightOperator.Close();
            rightOperator.Begin();
            if (leftOperator.hasNext()) {
                leftOperator.Next();
                leftTuple = leftOperator.Current();
            } else {
                leftTuple = null;
            }
        }
        return false;
    }
}
