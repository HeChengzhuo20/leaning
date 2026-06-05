package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.index.InMemoryOrderedIndex;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.TableMeta;
import edu.sustech.cs307.record.RID;
import edu.sustech.cs307.record.RecordFileHandle;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import org.pmw.tinylog.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map.Entry;

/**
 * Volcano 模型下的索引扫描算子，遍历 B+ 树条目，按 RID 从磁盘读完整记录。
 */
public class InMemoryIndexScanOperator implements PhysicalOperator {

    private InMemoryOrderedIndex index;
    private DBManager dbManager;
    private String tableName;
    private Iterator<Entry<Value, RID>> entryIterator;
    private RecordFileHandle fileHandle;
    private TableMeta tableMeta;
    private Tuple currentTuple;
    private boolean isOpen;
    private boolean readyForNext;

    public InMemoryIndexScanOperator(InMemoryOrderedIndex index, DBManager dbManager, String tableName)
            throws DBException {
        this.index = index;
        this.dbManager = dbManager;
        this.tableName = tableName;
        // 在构造器中加载 tableMeta 而非延迟到 Begin()，因为 outputSchema()
        // 可能在 Begin() 之前被 ProjectOperator 调用，此时需要 tableMeta 提供列信息。
        this.tableMeta = dbManager.getMetaManager().getTable(tableName);
    }

    @Override
    public void Begin() throws DBException {
        fileHandle = dbManager.getRecordManager().OpenFile(tableName);
        entryIterator = index.entryIterator();
        isOpen = true;
        readyForNext = false;
    }

    @Override
    public boolean hasNext() throws DBException {
        if (!isOpen) {
            return false;
        }
        if (!readyForNext) {
            return findNext();
        }
        return currentTuple != null;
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
        return currentTuple;
    }

    @Override
    public void Close() {
        if (fileHandle != null) {
            try {
                dbManager.getRecordManager().CloseFile(fileHandle);
            } catch (DBException e) {
                Logger.error("Failed to close index scan on table '{}': {}", tableName, e.getMessage());
            }
        }
        isOpen = false;
        currentTuple = null;
        readyForNext = false;
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        if (tableMeta != null) {
            return tableMeta.columns_list;
        }
        return new ArrayList<>();
    }

    private boolean findNext() throws DBException {
        currentTuple = null;
        while (entryIterator.hasNext()) {
            Entry<Value, RID> entry = entryIterator.next();
            RID rid = entry.getValue();
            // RID -> GetRecord -> TableTuple: 从 B+ 树获取 RID，
            // 通过 fileHandle 读取磁盘上的完整记录，封装为 TableTuple
            var record = fileHandle.GetRecord(rid);
            if (record != null) {
                currentTuple = new TableTuple(tableName, tableMeta, record, rid);
                readyForNext = true;
                return true;
            }
        }
        return false;
    }
}
