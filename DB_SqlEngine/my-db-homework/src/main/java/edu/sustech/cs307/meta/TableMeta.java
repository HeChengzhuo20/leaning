package edu.sustech.cs307.meta;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class TableMeta {
    public String tableName;
    public ArrayList<ColumnMeta> columns_list;

    @JsonIgnore
    public Map<String, ColumnMeta> columns; // 列名 -> 列的元数据

    private Map<String, IndexMeta> indexes;

    private Map<String, Integer> column_rank;

    // 索引类型枚举，当前仅支持 B+Tree
    public enum IndexType {
        BTREE
    }

    // 索引元数据：记录建立在哪一列上，DML 操作时用于维护索引
    public static class IndexMeta {
        @JsonProperty("type")
        public IndexType type;

        @JsonProperty("columnName")
        public String columnName;

        @JsonCreator
        public IndexMeta(@JsonProperty("type") IndexType type,
                         @JsonProperty("columnName") String columnName) {
            this.type = type;
            this.columnName = columnName;
        }

        public String getColumnName() {
            return columnName;
        }
    }

    public TableMeta(String tableName) {
        this.tableName = tableName;
        this.columns = new HashMap<>();
        this.indexes = new HashMap<>();
    }

    public TableMeta(String tableName, ArrayList<ColumnMeta> columns) {
        this.tableName = tableName;
        this.columns_list = columns;
        this.columns = new HashMap<>();
        this.indexes = new HashMap<>();
        for (ColumnMeta column : columns) {
            this.columns.put(column.name, column);
        }
    }

    @JsonCreator
    public TableMeta(@JsonProperty("tableName") String tableName, @JsonProperty("columns_list") ArrayList<ColumnMeta> columns_list, @JsonProperty("indexes")  Map<String, IndexMeta> indexes) {
        this.tableName = tableName;
        this.columns_list = columns_list;
        this.columns = new HashMap<>();
        this.indexes = indexes != null ? indexes : new HashMap<>();
        for (var column : columns_list) {
            this.columns.put(column.name, column);
        }
    }

    public void addColumn(ColumnMeta column) throws DBException {
        String columnName = column.name;
        if (this.columns.containsKey(columnName)) {
            throw new DBException(ExceptionTypes.ColumnAlreadyExist(columnName));
        }
        if (this.columns_list == null) {
            this.columns_list = new ArrayList<>();
        }
        column.offset = nextOffset();
        this.columns.put(columnName, column);
        this.columns_list.add(column);
    }

    public void dropColumn(String columnName) throws DBException {
        if (!this.columns.containsKey(columnName)) {
            throw new DBException(ExceptionTypes.ColumnDoesNotExist(columnName));
        }
        this.columns.remove(columnName);
        this.columns_list.removeIf(col -> col.name.equals(columnName));
        recomputeOffsets();
    }

    public void rebuildColumns(ArrayList<ColumnMeta> newColumns) {
        this.columns_list = newColumns;
        this.columns = new HashMap<>();
        for (ColumnMeta column : newColumns) {
            this.columns.put(column.name, column);
        }
    }

    private int nextOffset() {
        int offset = 0;
        for (ColumnMeta column : columns_list) {
            offset = Math.max(offset, column.offset + column.len);
        }
        return offset;
    }

    private void recomputeOffsets() {
        int offset = 0;
        for (ColumnMeta column : columns_list) {
            column.offset = offset;
            offset += column.len;
        }
    }

    public ColumnMeta getColumnMeta(String columnName) {
        if (this.columns.containsKey(columnName)) {
            return this.columns.get(columnName);
        }
        return null;
    }

    public Map<String, ColumnMeta> getColumns() {
        return this.columns;
    }

    public void setColumns(Map<String, ColumnMeta> columns) {
        this.columns = columns;
    }

    public int columnCount() {
        return this.columns.size();
    }

    public boolean hasColumn(String columnName) {
        return this.columns.containsKey(columnName);
    }

    public Map<String, IndexMeta> getIndexes() {
        return indexes;
    }

    public void setIndexes(Map<String, IndexMeta> indexes) {
        this.indexes = indexes;
    }

    public void addIndex(String indexName, IndexMeta meta) {
        this.indexes.put(indexName, meta);
    }

    public void removeIndex(String indexName) {
        this.indexes.remove(indexName);
    }

    public IndexMeta getIndex(String indexName) {
        return this.indexes.get(indexName);
    }
}
