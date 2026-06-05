package edu.sustech.cs307.physicalOperator;

import edu.sustech.cs307.meta.ColumnMeta;

import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.tuple.TableTuple;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.meta.TableMeta;
import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.record.RID;
import edu.sustech.cs307.record.RecordPageHandle;
import edu.sustech.cs307.record.BitMap;
import edu.sustech.cs307.record.Record;
import edu.sustech.cs307.record.RecordFileHandle;
import org.pmw.tinylog.Logger;

import java.util.ArrayList;

public class SeqScanOperator implements PhysicalOperator {
    private String tableName;
    private DBManager dbManager;
    private TableMeta tableMeta;
    private RecordFileHandle fileHandle;
    private Record currentRecord;

    private int currentPageNum;
    private int currentSlotNum;
    private int totalPages;
    private int recordsPerPage;
    private boolean isOpen = false;
    private RID currentRid;

    public SeqScanOperator(String tableName, DBManager dbManager) throws DBException {
        this.tableName = tableName;
        this.dbManager = dbManager;
        this.tableMeta = dbManager.getMetaManager().getTable(tableName);
    }

    @Override
    public boolean hasNext() throws DBException {
        if (!isOpen)
            return false;

        while (currentPageNum < totalPages) {
            RecordPageHandle pageHandle = fileHandle.FetchPageHandle(currentPageNum);
            try {
                while (currentSlotNum < recordsPerPage) {
                    if (BitMap.isSet(pageHandle.bitmap, currentSlotNum)) {
                        return true;
                    }
                    currentSlotNum++;
                }
            } finally {
                fileHandle.UnpinPageHandle(currentPageNum, false);
            }
            currentPageNum++;
            currentSlotNum = 0;
        }
        return false;
    }

    @Override
    public void Begin() throws DBException {
        fileHandle = dbManager.getRecordManager().OpenFile(tableName);
        totalPages = fileHandle.getFileHeader().getNumberOfPages() - 1;
        recordsPerPage = fileHandle.getFileHeader().getNumberOfRecordsPrePage();
        currentPageNum = 0;
        currentSlotNum = 0;
        currentRecord = null;
        currentRid = null;
        isOpen = true;
    }

    @Override
    public void Next() throws DBException {
        if (!isOpen)
            return;
        if (hasNext()) {
            currentRid = new RID(currentPageNum, currentSlotNum);
            currentRecord = fileHandle.GetRecord(currentRid);
            currentSlotNum++;
            if (currentSlotNum >= recordsPerPage) {
                currentPageNum++;
                currentSlotNum = 0;
            }
        } else {
            currentRecord = null;
            currentRid = null;
        }
    }

    @Override
    public Tuple Current() {
        if (!isOpen || currentRecord == null) {
            return null;
        }
        return new TableTuple(tableName, tableMeta, currentRecord, new RID(currentRid));
    }

    @Override
    public void Close() {
        if (!isOpen)
            return;
        try {
            dbManager.getRecordManager().CloseFile(fileHandle);
        } catch (DBException e) {
            Logger.error("Failed to close sequential scan on table '{}': {}", tableName, e.getMessage());
        }
        fileHandle = null;
        currentRecord = null;
        currentRid = null;
        isOpen = false;
    }

    @Override
    public ArrayList<ColumnMeta> outputSchema() {
        return tableMeta.columns_list;
    }

    public RecordFileHandle getFileHandle() {
        return fileHandle;
    }
}
