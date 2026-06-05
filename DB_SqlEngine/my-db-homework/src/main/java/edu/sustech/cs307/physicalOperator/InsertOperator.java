package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TableMeta;
import edu.sustech.cs307.record.RID;
import edu.sustech.cs307.record.Record;
import edu.sustech.cs307.record.RecordEncoder;
import edu.sustech.cs307.record.RecordFileHandle;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.tuple.TempTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;
import org.pmw.tinylog.Logger;

import java.util.List;
import java.util.ArrayList;

public class InsertOperator implements PhysicalOperator {
    private final String data_file;
    private final List<Value> values;
    private final DBManager dbManager;
    private final List<String> columnNames;
    private int rowCount;
    private boolean outputed;
    private RecordFileHandle fileHandle;

    public InsertOperator(String data_file, List<String> columnNames, List<Value> values, DBManager dbManager) {
        this.data_file = data_file;
        this.values = values;
        this.dbManager = dbManager;
        this.columnNames = columnNames;
        this.rowCount = 0;
        this.outputed = false;
    }

    @Override
    public boolean hasNext() {
        return !this.outputed;
    }

    @Override
    public void Begin() throws DBException {
        fileHandle = dbManager.getRecordManager().OpenFile(data_file);
        TableMeta tableMeta = dbManager.getMetaManager().getTable(data_file);
        ArrayList<ColumnMeta> schema = resolveInsertSchema(tableMeta);
        ArrayList<RID> insertedRIDs = new ArrayList<>();
        int colSize = schema.size();

        // 第一阶段：写入数据，捕获 RID
        for (int i = 0; i < values.size(); i += colSize) {
            List<Value> rowValues = values.subList(i, i + colSize);
            try {
                var buffer = RecordEncoder.encode(schema, rowValues);
                RID rid = fileHandle.InsertRecord(buffer);
                insertedRIDs.add(rid);
            } catch (IndexOutOfBoundsException e) {
                throw new DBException(edu.sustech.cs307.exception.ExceptionTypes.InsertColumnSizeMismatch());
            }
        }
        this.rowCount = insertedRIDs.size();

        // 第二阶段：如果表上有索引，回读每条记录并同步到所有索引
        if (tableMeta != null && !tableMeta.getIndexes().isEmpty()) {
            for (int row = 0; row < insertedRIDs.size(); row++) {
                RID rid = insertedRIDs.get(row);
                Record record = fileHandle.GetRecord(rid);
                TableTuple tuple = new TableTuple(data_file, tableMeta, record, rid);
                dbManager.insertIntoIndexes(data_file, tuple, rid);
            }
        }
    }

    private ArrayList<ColumnMeta> resolveInsertSchema(TableMeta tableMeta) {
        ArrayList<ColumnMeta> schema = new ArrayList<>();
        for (String columnName : columnNames) {
            schema.add(tableMeta.getColumnMeta(columnName));
        }
        return schema;
    }

    @Override
    public void Next() {
    }

    @Override
    public Tuple Current() {
        ArrayList<Value> values = new ArrayList<>();
        values.add(new Value(rowCount, ValueType.INTEGER));
        this.outputed = true;
        return new TempTuple(values);
    }

    @Override
    public void Close() {
        // 在所有结果输出后打印索引状态
        try {
            dbManager.printIndexesForTable(data_file);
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
        ArrayList<ColumnMeta> outputSchema = new ArrayList<>();
        outputSchema.add(new ColumnMeta("insert", "numberOfInsertRows", ValueType.INTEGER, 0, 0));
        return outputSchema;
    }
}
