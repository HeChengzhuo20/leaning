package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.record.RecordFileHandle;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;
import net.sf.jsqlparser.expression.Expression;
import org.pmw.tinylog.Logger;

import java.util.ArrayList;

public class DeleteOperator implements PhysicalOperator {
    private final PhysicalOperator scanner;
    private final String tableName;
    private final Expression whereExpr;
    private final DBManager dbManager;

    private int deleteCount;
    private boolean isDone;
    private RecordFileHandle fileHandle;

    public DeleteOperator(PhysicalOperator inputOperator, String tableName,
                          Expression whereExpr, DBManager dbManager) {
        this.scanner = inputOperator;
        this.tableName = tableName;
        this.whereExpr = whereExpr;
        this.dbManager = dbManager;
        this.deleteCount = 0;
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

        while (scanner.hasNext()) {
            scanner.Next();
            Tuple t = scanner.Current();
            if (t instanceof TableTuple tuple) {
                if (whereExpr == null || tuple.eval_expr(whereExpr)) {
                    // 索引优先于数据：先 deleteFromIndexes 清理索引项，
                    // 再 DeleteRecord 删除数据记录，避免孤悬索引
                    dbManager.deleteFromIndexes(tableName, tuple);
                    fileHandle.DeleteRecord(tuple.getRID());
                    deleteCount++;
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
            result.add(new Value(deleteCount, ValueType.INTEGER));
            return new TempTuple(result);
        }
        throw new RuntimeException("Call Next() first");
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
        schema.add(new ColumnMeta("delete", "numberOfDeletedRows", ValueType.INTEGER, 0, 0));
        return schema;
    }
}
