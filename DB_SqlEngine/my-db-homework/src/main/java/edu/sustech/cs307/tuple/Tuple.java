package edu.sustech.cs307.tuple;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueComparer;
import edu.sustech.cs307.value.ValueType;
import net.sf.jsqlparser.expression.*;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.relational.ExistsExpression;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.schema.Column;

import edu.sustech.cs307.system.DBManager;

public abstract class Tuple {
    private static DBManager dbManager;

    public static void setDBManager(DBManager db) {
        dbManager = db;
    }

    public abstract Value getValue(TabCol tabCol) throws DBException;

    public abstract TabCol[] getTupleSchema();

    public abstract Value[] getValues() throws DBException;

    public boolean eval_expr(Expression expr) throws DBException {
        return evaluateCondition(this, expr);
    }

    private boolean evaluateCondition(Tuple tuple, Expression whereExpr) throws DBException {
        if (whereExpr == null) {
            return true;
        }
        if (whereExpr instanceof AndExpression andExpr) {
            return evaluateCondition(tuple, andExpr.getLeftExpression())
                    && evaluateCondition(tuple, andExpr.getRightExpression());
        } else if (whereExpr instanceof OrExpression orExpr) {
            return evaluateCondition(tuple, orExpr.getLeftExpression())
                    || evaluateCondition(tuple, orExpr.getRightExpression());
        } else if (whereExpr instanceof BinaryExpression binaryExpression) {
            return evaluateBinaryExpression(tuple, binaryExpression);
        } else if (whereExpr instanceof InExpression inExpr) {
            return evaluateInExpression(tuple, inExpr);
        } else if (whereExpr instanceof ExistsExpression existsExpr) {
            return evaluateExists(existsExpr);
        } else {
            throw new DBException(ExceptionTypes.UnsupportedExpression(whereExpr));
        }
    }

    private boolean evaluateBinaryExpression(Tuple tuple, BinaryExpression binaryExpr) throws DBException {
        Expression leftExpr = binaryExpr.getLeftExpression();
        Expression rightExpr = binaryExpr.getRightExpression();
        String operator = binaryExpr.getStringExpression();
        Value leftValue = null;
        Value rightValue = null;

        if (leftExpr instanceof Column leftColumn) {
                //get table name
                String table_name = leftColumn.getTableName();
                if (tuple instanceof TableTuple) {
                    TableTuple tableTuple = (TableTuple) tuple;
                    table_name = tableTuple.getTableName();
                }
                leftValue = tuple.getValue(new TabCol(table_name, leftColumn.getColumnName()));
                if (leftValue.type == ValueType.CHAR) {
                    leftValue = new Value(leftValue.toString());
                }
        } else {
            leftValue = getConstantValue(leftExpr); // Handle constant left value
        }

        if (rightExpr instanceof Column rightColumn) {
                //get table name
                String table_name = rightColumn.getTableName();
                if (tuple instanceof TableTuple) {
                    TableTuple tableTuple = (TableTuple) tuple;
                    table_name = tableTuple.getTableName();
                }
                rightValue = tuple.getValue(new TabCol(table_name, rightColumn.getColumnName()));
        } else {
            rightValue = getConstantValue(rightExpr); // Handle constant right value

        }

        if (leftValue == null || rightValue == null)
            return false;

        int comparisonResult = ValueComparer.compare(leftValue, rightValue);
        return switch (operator) {
            case "="  -> comparisonResult == 0;
            case ">"  -> comparisonResult > 0;
            case "<"  -> comparisonResult < 0;
            case ">=" -> comparisonResult >= 0;
            case "<=" -> comparisonResult <= 0;
            default   -> false;
        };
    }

    private boolean evaluateInExpression(Tuple tuple, InExpression inExpr) throws DBException {
        Expression leftExpr = inExpr.getLeftExpression();
        Value leftValue;
        if (leftExpr instanceof Column leftColumn) {
            String tableName = leftColumn.getTableName();
            if (tuple instanceof TableTuple tableTuple) {
                tableName = tableTuple.getTableName();
            }
            leftValue = tuple.getValue(new TabCol(tableName, leftColumn.getColumnName()));
        } else {
            leftValue = getConstantValue(leftExpr);
        }
        if (leftValue == null) return inExpr.isNot();

        Expression rightExpr = inExpr.getRightExpression();
        if (rightExpr instanceof ExpressionList<?> exprList) {
            for (var item : exprList.getExpressions()) {
                Value rightValue = getConstantValue((Expression) item);
                if (rightValue != null && compareValues(leftValue, rightValue) == 0) {
                    return !inExpr.isNot();
                }
            }
            return inExpr.isNot();
        }
        throw new DBException(ExceptionTypes.UnsupportedExpression(inExpr));
    }

    private boolean evaluateExists(ExistsExpression existsExpr) {
        try {
            if (dbManager == null) return true;
            Expression inner = existsExpr.getRightExpression();
            if (inner == null) return !existsExpr.isNot();
            String innerSql = inner.toString();
            var logicalPlan = edu.sustech.cs307.optimizer.LogicalPlanner
                    .resolveAndPlan(dbManager, innerSql);
            if (logicalPlan == null) return existsExpr.isNot();
            var physicalPlan = edu.sustech.cs307.optimizer.PhysicalPlanner
                    .generateOperator(dbManager, logicalPlan);
            physicalPlan.Begin();
            boolean hasRows = physicalPlan.hasNext();
            physicalPlan.Close();
            return existsExpr.isNot() ? !hasRows : hasRows;
        } catch (Exception e) {
            return false;
        }
    }

    private static int compareValues(Value a, Value b) throws DBException {
        return edu.sustech.cs307.value.ValueComparer.compare(a, b);
    }

    private Value getConstantValue(Expression expr) {
        if (expr instanceof StringValue) {
            return new Value(((StringValue) expr).getValue(), ValueType.CHAR);
        } else if (expr instanceof DoubleValue) {
            return new Value(((DoubleValue) expr).getValue(), ValueType.FLOAT);
        } else if (expr instanceof LongValue) {
            return new Value(((LongValue) expr).getValue(), ValueType.INTEGER);
        }
        return null; // Unsupported constant type
    }

    public Value evaluateExpression(Expression expr) throws DBException {
        if (expr instanceof StringValue) {
            return new Value(((StringValue) expr).getValue(), ValueType.CHAR);
        } else if (expr instanceof DoubleValue) {
            return new Value(((DoubleValue) expr).getValue(), ValueType.FLOAT);
        } else if (expr instanceof LongValue) {
            return new Value(((LongValue) expr).getValue(), ValueType.INTEGER);
        } else if (expr instanceof Column) {
            Column col = (Column) expr;
            return getValue(new TabCol(col.getTableName(), col.getColumnName()));
        } else {
            throw new DBException(ExceptionTypes.UnsupportedExpression(expr));
        }
    }

}
