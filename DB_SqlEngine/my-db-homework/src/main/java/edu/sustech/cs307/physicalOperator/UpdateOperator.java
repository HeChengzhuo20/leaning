package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.meta.TableMeta;
import edu.sustech.cs307.record.Record;
import edu.sustech.cs307.record.RecordEncoder;
import edu.sustech.cs307.record.RecordFileHandle;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;

import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;

import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.statement.update.UpdateSet;
import org.pmw.tinylog.Logger;

public class UpdateOperator implements PhysicalOperator {
    private final PhysicalOperator scanner;
    private final String tableName;
    private final UpdateSet updateSet;
    private final Expression whereExpr;
    private final DBManager dbManager;

    private int updateCount;
    private boolean isDone;
    private RecordFileHandle fileHandle;

    public UpdateOperator(PhysicalOperator inputOperator, String tableName, UpdateSet updateSet,
                          Expression whereExpr, DBManager dbManager) {
        this.scanner = inputOperator;
        this.tableName = tableName;
        this.updateSet = updateSet;
        this.whereExpr = whereExpr;
        this.dbManager = dbManager;
        this.updateCount = 0;
        this.isDone = false;
    }

    @Override
    public boolean hasNext() {
        return !isDone;
    }

    @Override
    public void Begin() throws DBException {
        scanner.Begin();
        fileHandle = dbManager.getRecordManager().OpenFile(tableName);
        TableMeta tableMeta = dbManager.getMetaManager().getTable(tableName);

        while (scanner.hasNext()) {
            scanner.Next();
            Tuple t = scanner.Current();
            if (t instanceof TableTuple tuple) {
                if (whereExpr == null || tuple.eval_expr(whereExpr)) {
                    Value[] oldValues = tuple.getValues();
                    List<Value> newValues = new ArrayList<>(Arrays.asList(oldValues));
                    TabCol[] schema = tuple.getTupleSchema();

                    for (int i = 0; i < this.updateSet.getColumns().size(); i++) {
                        String targetTable = updateSet.getColumn(i).getTableName();
                        if (targetTable == null) targetTable = tuple.getTableName();
                        String targetColumn = updateSet.getColumn(i).getColumnName();
                        int index = -1;
                        for (int j = 0; j < schema.length; j++) {
                            if (schema[j].getColumnName().equalsIgnoreCase(targetColumn)
                                    && schema[j].getTableName().equalsIgnoreCase(targetTable)) {
                                index = j;
                                break;
                            }
                        }
                        if (index == -1) {
                            throw new DBException(ExceptionTypes.ColumnDoesNotExist(targetColumn));
                        }
                        Value newValue = tuple.evaluateExpression(updateSet.getValue(i));
                        newValues.set(index, newValue);
                    }
                    var buffer = RecordEncoder.encode(tableMeta.columns_list, newValues);

                    // 更新顺序：先删旧值索引，再写新记录，最后插入新值索引
                    // 必须先用旧值删除索引条目，再更新记录，确保索引与数据一致性
                    dbManager.deleteFromIndexes(tableName, tuple);
                    fileHandle.UpdateRecord(tuple.getRID(), buffer);
                    updateCount++;

                    // 重建新值索引
                    Record record = fileHandle.GetRecord(tuple.getRID());
                    TableTuple newTuple = new TableTuple(tableName, tableMeta, record, tuple.getRID());
                    dbManager.insertIntoIndexes(tableName, newTuple, tuple.getRID());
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
        if (isDone) {
            ArrayList<Value> result = new ArrayList<>();
            result.add(new Value(updateCount, ValueType.INTEGER));
            return new TempTuple(result);
        } else {
            throw new RuntimeException("Call Next() first");
        }
    }

    @Override
    public void Close() {
        scanner.Close();
        // DML 完成后打印索引状态
        try {
            dbManager.printIndexesForTable(tableName);
        } catch (DBException e) {
            Logger.error("Failed to print indexes: {}", e.getMessage());
        }
        if (fileHandle != null) {
            try {
                dbManager.getRecordManager().CloseFile(fileHandle);
            } catch (DBException e) {
                throw new RuntimeException(e);
            } finally {
                fileHandle = null;
            }
        }
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        ArrayList<ColumnMeta> schema = new ArrayList<>();
        schema.add(new ColumnMeta("update", "numberOfUpdatedRows", ValueType.INTEGER, 0, 0));
        return schema;
    }

    public String getTableName() {
        return tableName;
    }
}
