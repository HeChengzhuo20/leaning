package edu.sustech.cs307.system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.index.InMemoryOrderedIndex;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.MetaManager;
import edu.sustech.cs307.meta.TableMeta;
import edu.sustech.cs307.record.*;
import edu.sustech.cs307.storage.BufferPool;
import edu.sustech.cs307.storage.DiskManager;
import edu.sustech.cs307.storage.replacer.ClockReplacer;
import edu.sustech.cs307.storage.replacer.PageReplacer;
import edu.sustech.cs307.meta.TabCol;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueType;
import io.netty.buffer.ByteBuf;
import org.apache.commons.lang3.StringUtils;
import org.pmw.tinylog.Logger;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

public class DBManager {
    private final MetaManager metaManager;
    /* --- --- --- */
    private final DiskManager diskManager;
    private final BufferPool bufferPool;
    private final RecordManager recordManager;
    private TransactionManager transactionManager;
    private final IntFunction<PageReplacer> replacerFactory;

    public DBManager(DiskManager diskManager, BufferPool bufferPool, RecordManager recordManager,
                     MetaManager metaManager) {
        this(diskManager, bufferPool, recordManager, metaManager, null, ClockReplacer::new);
    }

    public DBManager(DiskManager diskManager, BufferPool bufferPool, RecordManager recordManager,
                     MetaManager metaManager, TransactionManager transactionManager,
                     IntFunction<PageReplacer> replacerFactory) {
        this.diskManager = diskManager;
        this.bufferPool = bufferPool;
        this.recordManager = recordManager;
        this.metaManager = metaManager;
        this.replacerFactory = replacerFactory;
        this.transactionManager = transactionManager == null ? new TransactionManager(this) : transactionManager;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }

    public void setTransactionManager(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public BufferPool getBufferPool() {
        return bufferPool;
    }

    public RecordManager getRecordManager() {
        return recordManager;
    }

    public DiskManager getDiskManager() {
        return diskManager;
    }

    public MetaManager getMetaManager() {
        return metaManager;
    }

    public boolean isDirExists(String dir) {
        File file = new File(dir);
        return file.exists() && file.isDirectory();
    }

    // 以 ASCII 表格形式列出所有已存在的表。
    public void showTables() {
        Logger.info("| -- TABLE -- |");
        for (String tableName : metaManager.getTableNames()) {
            Logger.info("| -- {} -- |", tableName);
        }
        Logger.info("| ----------- |");
    }

    public void descTable(String table_name) throws DBException {
        TableMeta tableMeta = metaManager.getTable(table_name);
        Logger.info("| -- TABLE Field -- | -- Column Type -- |");
        for (ColumnMeta col : tableMeta.columns_list) {
            Logger.info("| -- {} -- | -- {} -- |", col.name, col.type);
        }
    }

    // 创建新表：注册元数据并初始化物理存储文件。
    public void createTable(String table_name, ArrayList<ColumnMeta> columns) throws DBException {
        TableMeta tableMeta = new TableMeta(
                table_name, columns);
        metaManager.createTable(tableMeta);
        String table_folder = String.format("%s/%s", diskManager.getCurrentDir(), table_name);
        File file_folder = new File(table_folder);
        if (!file_folder.exists()) {
            file_folder.mkdirs();
        }
        int record_size = 0;
        for (var col : columns) {
            record_size += col.len;
        }
        String data_file = String.format("%s/%s", table_name, "data");
        recordManager.CreateFile(data_file, record_size);
    }

    // 删除表：移除元数据及关联文件。
    public void dropTable(String table_name, boolean ifExists) throws DBException {
        if (!metaManager.getTableNames().contains(table_name)) {
            if (ifExists) {
                return;
            }
            throw new DBException(ExceptionTypes.TableDoesNotExist(table_name));
        }
        doDropTable(table_name);
    }

    private void doDropTable(String table_name) throws DBException {
        metaManager.dropTable(table_name);
        recordManager.DeleteFile(String.format("%s/%s", table_name, "data"));
        String table_folder = String.format("%s/%s", diskManager.getCurrentDir(), table_name);
        File file_folder = new File(table_folder);
        if (file_folder.exists()) {
            deleteDirectory(file_folder);
        }
        Logger.info("Table '{}' dropped successfully.", table_name);
    }

    public void addColumn(String tableName, ColumnMeta column) throws DBException {
        TableMeta tableMeta = metaManager.getTable(tableName);
        if (tableMeta.hasColumn(column.name)) {
            throw new DBException(ExceptionTypes.ColumnAlreadyExist(column.name));
        }
        ArrayList<ColumnMeta> newColumns = cloneColumns(tableMeta.columns_list);
        column.offset = totalRecordSize(newColumns);
        newColumns.add(column);
        rebuildTable(tableName, tableMeta, newColumns, column.name);
        Logger.info("Column '{}' added to table '{}'.", column.name, tableName);
    }

    public void dropColumn(String tableName, String columnName) throws DBException {
        TableMeta tableMeta = metaManager.getTable(tableName);
        if (!tableMeta.hasColumn(columnName)) {
            throw new DBException(ExceptionTypes.ColumnDoesNotExist(columnName));
        }
        ArrayList<ColumnMeta> newColumns = new ArrayList<>();
        int offset = 0;
        for (ColumnMeta column : tableMeta.columns_list) {
            if (column.name.equals(columnName)) {
                continue;
            }
            ColumnMeta cloned = new ColumnMeta(tableName, column.name, column.type, column.len, offset);
            newColumns.add(cloned);
            offset += cloned.len;
        }
        rebuildTable(tableName, tableMeta, newColumns, null);
        Logger.info("Column '{}' dropped from table '{}'.", columnName, tableName);
    }

    private ArrayList<ColumnMeta> cloneColumns(List<ColumnMeta> columns) {
        ArrayList<ColumnMeta> result = new ArrayList<>();
        int offset = 0;
        for (ColumnMeta column : columns) {
            ColumnMeta cloned = new ColumnMeta(column.tableName, column.name, column.type, column.len, offset);
            result.add(cloned);
            offset += cloned.len;
        }
        return result;
    }

    private int totalRecordSize(List<ColumnMeta> columns) {
        int size = 0;
        for (ColumnMeta column : columns) {
            size += column.len;
        }
        return size;
    }

    private void rebuildTable(String tableName, TableMeta oldMeta, ArrayList<ColumnMeta> newColumns,
                              String addedColumnName) throws DBException {
        ArrayList<List<Value>> rows = readAllRows(tableName, oldMeta, newColumns, addedColumnName);
        clearIndexes(tableName, oldMeta);
        String dataFile = String.format("%s/%s", tableName, "data");
        recordManager.DeleteFile(dataFile);
        recordManager.CreateFile(dataFile, totalRecordSize(newColumns));
        RecordFileHandle fh = recordManager.OpenFile(tableName);
        try {
            for (List<Value> row : rows) {
                fh.InsertRecord(RecordEncoder.encode(newColumns, row));
            }
        } finally {
            recordManager.CloseFile(fh);
        }
        oldMeta.rebuildColumns(newColumns);
        metaManager.saveToJson();
        DiskManager.dump_disk_manager_meta(diskManager);
    }

    private ArrayList<List<Value>> readAllRows(String tableName, TableMeta oldMeta, ArrayList<ColumnMeta> newColumns,
                                               String addedColumnName) throws DBException {
        ArrayList<List<Value>> rows = new ArrayList<>();
        RecordFileHandle fh = recordManager.OpenFile(tableName);
        try {
            int numPages = fh.getFileHeader().getNumberOfPages() - 1;
            int recordsPerPage = fh.getFileHeader().getNumberOfRecordsPrePage();
            for (int pageId = 0; pageId < numPages; pageId++) {
                RecordPageHandle pageHandle = fh.FetchPageHandle(pageId);
                try {
                    for (int slot = 0; slot < recordsPerPage; slot++) {
                        if (!BitMap.isSet(pageHandle.bitmap, slot)) {
                            continue;
                        }
                        edu.sustech.cs307.record.Record record =
                                new edu.sustech.cs307.record.Record(pageHandle.getSlot(slot));
                        TableTuple tuple = new TableTuple(tableName, oldMeta, record, new RID(pageId, slot));
                        ArrayList<Value> row = new ArrayList<>();
                        for (ColumnMeta column : newColumns) {
                            if (column.name.equals(addedColumnName)) {
                                row.add(defaultValue(column.type));
                            } else {
                                row.add(tuple.getValue(new TabCol(tableName, column.name)));
                            }
                        }
                        rows.add(row);
                    }
                } finally {
                    bufferPool.unpin_page(pageHandle.page.position, false);
                }
            }
        } finally {
            recordManager.CloseFile(fh);
        }
        return rows;
    }

    private Value defaultValue(ValueType type) {
        return switch (type) {
            case INTEGER -> new Value(0L, ValueType.INTEGER);
            case FLOAT -> new Value(0.0, ValueType.FLOAT);
            case CHAR -> new Value("", ValueType.CHAR);
            default -> new Value(0L, ValueType.INTEGER);
        };
    }

    // 表结构变更（如 ALTER TABLE）时列偏移变化，旧索引文件必须清除。
    private void clearIndexes(String tableName, TableMeta tableMeta) {
        for (String indexName : new ArrayList<>(tableMeta.getIndexes().keySet())) {
            new File(getIndexPath(tableName, indexName)).delete();
        }
        tableMeta.getIndexes().clear();
    }

    
    public String getIndexPath(String tableName, String indexName) {
        return String.format("%s/%s/%s.index",
                diskManager.getCurrentDir(), tableName, indexName);
    }

    // 创建索引：校验合法性 -> 扫描全表填充 B+ 树 -> 持久化 JSON -> 更新元数据
    public void createIndex(String tableName, String indexName, String columnName) throws DBException {
        // 校验表、列、索引名合法性
        TableMeta tableMeta = metaManager.getTable(tableName);
        if (tableMeta == null) {
            throw new DBException(ExceptionTypes.TableDoesNotExist(tableName));
        }
        ColumnMeta columnMeta = tableMeta.getColumnMeta(columnName);
        if (columnMeta == null) {
            throw new DBException(ExceptionTypes.ColumnDoesNotExist(columnName));
        }
        if (tableMeta.getIndexes().containsKey(indexName)) {
            throw new DBException(ExceptionTypes.IndexAlreadyExist(indexName));
        }

        // 创建空 B+ 树，全表扫描已有记录填充索引
        String indexPath = getIndexPath(tableName, indexName);
        InMemoryOrderedIndex index = new InMemoryOrderedIndex(null, columnName);

        RecordFileHandle fh = recordManager.OpenFile(tableName);
        int numPages = fh.getFileHeader().getNumberOfPages() - 1;
        int recordsPerPage = fh.getFileHeader().getNumberOfRecordsPrePage();

        for (int pageId = 0; pageId < numPages; pageId++) {
            RecordPageHandle pageHandle = fh.FetchPageHandle(pageId);
            try {
                for (int slot = 0; slot < recordsPerPage; slot++) {
                    if (BitMap.isSet(pageHandle.bitmap, slot)) {
                        edu.sustech.cs307.record.Record record =
                                new edu.sustech.cs307.record.Record(pageHandle.getSlot(slot));
                        ByteBuf colData = record.GetColumnValue(columnMeta.offset, columnMeta.len);
                        byte[] bytes = new byte[columnMeta.len];
                        colData.getBytes(0, bytes);
                        Value keyValue = Value.FromByte(bytes, columnMeta.type);
                        RID rid = new RID(pageId, slot);
                        index.insertEntry(keyValue, rid);
                    }
                }
            } finally {
                bufferPool.unpin_page(pageHandle.page.position, false);
            }
        }

        index.saveToJson(indexPath);
        index.print(indexName, tableName);
        tableMeta.addIndex(indexName, new TableMeta.IndexMeta(TableMeta.IndexType.BTREE, columnName));
        metaManager.saveToJson();
        Logger.info("Index '{}' created on table '{}' (column '{}').", indexName, tableName, columnName);
    }

    // 删除索引（需同时提供表名和索引名），同时删除 .index 文件并更新元数据。
    public void dropIndex(String tableName, String indexName) throws DBException {
        TableMeta tableMeta = metaManager.getTable(tableName);
        if (tableMeta == null) {
            throw new DBException(ExceptionTypes.TableDoesNotExist(tableName));
        }
        if (!tableMeta.getIndexes().containsKey(indexName)) {
            throw new DBException(ExceptionTypes.IndexDoesNotExist(indexName));
        }
        String indexPath = getIndexPath(tableName, indexName);
        new File(indexPath).delete();
        tableMeta.removeIndex(indexName);
        metaManager.saveToJson();
        Logger.info("Index '{}' dropped from table '{}'.", indexName, tableName);
    }

    // 仅提供索引名删除索引，遍历所有表查找。
    public void dropIndex(String indexName) throws DBException {
        for (String tableName : metaManager.getTableNames()) {
            TableMeta tableMeta = metaManager.getTable(tableName);
            if (tableMeta.getIndexes().containsKey(indexName)) {
                dropIndex(tableName, indexName);
                return;
            }
        }
        throw new DBException(ExceptionTypes.IndexDoesNotExist(indexName));
    }

    // 将新插入记录同步到该表所有索引。
    public void insertIntoIndexes(String tableName, TableTuple tuple, RID rid) throws DBException {
        modifyIndexes(tableName, tuple, (idx, keyValue) -> idx.insertEntry(keyValue, rid));
    }

    // 将已删除记录从该表所有索引中移除。
    public void deleteFromIndexes(String tableName, TableTuple tuple) throws DBException {
        modifyIndexes(tableName, tuple, (idx, keyValue) -> idx.deleteEntry(keyValue, tuple.getRID()));
    }

    // 从磁盘重新加载表的所有索引文件并打印 B+ 树结构。
    // DML 操作后调用以展示索引最新状态（直接从文件反序列化）。
    public void printIndexesForTable(String tableName) throws DBException {
        TableMeta meta = metaManager.getTable(tableName);
        if (meta == null || meta.getIndexes().isEmpty()) return;
        for (var entry : meta.getIndexes().entrySet()) {
            String indexName = entry.getKey();
            String indexPath = getIndexPath(tableName, indexName);
            InMemoryOrderedIndex idx = new InMemoryOrderedIndex(indexPath, entry.getValue().getColumnName());
            idx.print(indexName, tableName);
        }
    }

    // 模板方法：加载索引 -> 应用操作 -> 立即写回，保证事务快照一致性。
    private void modifyIndexes(String tableName, TableTuple tuple,
                               IndexAction action) throws DBException {
        TableMeta meta = metaManager.getTable(tableName);
        if (meta == null || meta.getIndexes().isEmpty()) return;
        for (var entry : meta.getIndexes().entrySet()) {
            String indexName = entry.getKey();
            String colName = entry.getValue().getColumnName();
            Value keyValue = tuple.getValue(new TabCol(tableName, colName));
            String indexPath = getIndexPath(tableName, indexName);
            InMemoryOrderedIndex idx = new InMemoryOrderedIndex(indexPath, colName);
            action.apply(idx, keyValue);
            idx.saveToJson(indexPath);
        }
    }

    // 封装对 B+ 树索引的单次操作（插入或删除），供 modifyIndexes 模板方法使用。
    @FunctionalInterface
    private interface IndexAction {
        void apply(InMemoryOrderedIndex idx, Value keyValue) throws DBException;
    }

    /** 递归删除目录及其下所有内容。 */
    private void deleteDirectory(File file) throws DBException {
        if (file.isDirectory()) {
            File[] entries = file.listFiles();
            if (entries != null) {
                for (File entry : entries) {
                    deleteDirectory(entry);
                }
            }
        }
        if (!file.delete()) {
            throw new DBException(ExceptionTypes.BadIOError("File deletion failed: " + file.getAbsolutePath()));
        }
    }

    /** 检查表是否存在。 */
    public boolean isTableExists(String table) {
        return metaManager.getTableNames().contains(table);
    }

    /** 关闭数据库管理器，刷脏页并持久化磁盘/元数据状态。 */
    public void closeDBManager() throws DBException {
        this.bufferPool.FlushAllPages(null);
        DiskManager.dump_disk_manager_meta(this.diskManager);
        this.metaManager.saveToJson();
    }

    /** 开启事务 */
    public void beginTransaction() throws DBException {
        transactionManager.begin();
    }

    /** 提交事务 */
    public void commitTransaction() throws DBException{
        transactionManager.commit();
    }

    /** 三层持久化：脏页 -> 数据文件，disk_manager_meta.json，meta_data.json。 */
    public void persistRuntimeState() throws DBException {
        this.bufferPool.FlushAllPages("");
        DiskManager.dump_disk_manager_meta(this.diskManager);
        this.metaManager.saveToJson();
    }
}
