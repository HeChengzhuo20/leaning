package edu.sustech.cs307.index;

import edu.sustech.cs307.record.RID;
import edu.sustech.cs307.value.Value;
import edu.sustech.cs307.value.ValueComparator;
import edu.sustech.cs307.value.ValueType;

import org.pmw.tinylog.Logger;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * 基于 B+ 树的内存有序索引实现，支持 JSON 持久化。
 * Key 为列值（Value），Value 为该列值对应的 RID 列表，天然支持非唯一索引。
 */
public class InMemoryOrderedIndex implements Index {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final ValueComparator VC = new ValueComparator();

    private BPlusTree<Value, List<RID>> bptree;
    private String columnName;

    private static class IndexEntryDTO {
        @JsonProperty("keyType")  public String keyType;
        @JsonProperty("keyValue") public Object keyValue;
        @JsonProperty("pageNum")  public int pageNum;
        @JsonProperty("slotNum")  public int slotNum;

        @JsonCreator
        public IndexEntryDTO(@JsonProperty("keyType") String keyType,
                             @JsonProperty("keyValue") Object keyValue,
                             @JsonProperty("pageNum") int pageNum,
                             @JsonProperty("slotNum") int slotNum) {
            this.keyType = keyType;
            this.keyValue = keyValue;
            this.pageNum = pageNum;
            this.slotNum = slotNum;
        }
    }

    private static class IndexFileDTO {
        @JsonProperty("columnName") public String columnName;
        @JsonProperty("entries")    public List<IndexEntryDTO> entries;

        @JsonCreator
        public IndexFileDTO(@JsonProperty("columnName") String columnName,
                            @JsonProperty("entries") List<IndexEntryDTO> entries) {
            this.columnName = columnName;
            this.entries = entries;
        }
    }

    public InMemoryOrderedIndex(String persistPath) {
        this(persistPath, null);
    }

    public InMemoryOrderedIndex(String persistPath, String columnName) {
        this.bptree = new BPlusTree<>(50, VC);
        this.columnName = columnName;
        if (persistPath != null) {
            loadFromJson(persistPath);
        }
    }

    public String getColumnName() {
        return columnName;
    }

    /**
     * Print B+ tree structure with context information.
     * @param indexName name of the index
     * @param tableName name of the table this index belongs to
     */
    public void print(String indexName, String tableName) {
        int totalEntries = bptree.size();
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("┌───────────────────────────────────────────────────┐\n");
        sb.append(String.format("│  Index: %-13s        Table: %-13s │\n", indexName, tableName));
        sb.append(String.format("│  Column: %-14s Order: %-3d Entries: %-5d │\n",
                columnName != null ? columnName : "(unknown)", 50, totalEntries));
        sb.append("└───────────────────────────────────────────────────┘\n");
        Logger.info(sb.toString());
        String treeOutput = bptree.print();
        // Print tree line by line so Logger formats each line properly
        for (String line : treeOutput.split("\n")) {
            Logger.info(line);
        }
    }

    /**
     * 插入一条索引条目。若 key 已存在，则将 RID 追加到已有列表中；
     * 若 key 不存在，则创建新的 RID 列表并插入 B+ 树。
     */
    public void insertEntry(Value key, RID rid) {
        List<RID> existing = bptree.search(key);
        if (existing == null) {
            existing = new ArrayList<>();
            bptree.insert(key, existing);
        }
        if (!existing.contains(rid)) {
            existing.add(rid);
        }
    }

    /** 删除整个 key 对应的所有 RID 条目（直接从 B+ 树中移除该键）。 */
    public void deleteEntry(Value key) {
        bptree.delete(key);
    }

    /**
     * 删除 key 下指定的单个 RID。仅当该 key 对应的 RID 列表被清空后，
     * 才从 B+ 树中移除该键。
     */
    public void deleteEntry(Value key, RID rid) {
        List<RID> existing = bptree.search(key);
        if (existing == null) {
            return;
        }
        existing.remove(rid);
        if (existing.isEmpty()) {
            bptree.delete(key);
        }
    }

    /**
     * 等值查询：返回匹配 key 的第一个 RID。
     * 当前仅返回列表首元素；预留为后续索引感知优化使用，当前 PhysicalPlanner 未调用。
     */
    @Override
    public RID EqualTo(Value value) {
        List<RID> rids = bptree.search(value);
        return rids == null || rids.isEmpty() ? null : rids.get(0);
    }

    /**
     * 小于查询：返回所有 key 小于 value 的 (Value, RID) 对，
     * 若 isEqual 为 true 则同时包含等于 value 的条目。
     * 预留为后续索引感知优化使用。
     */
    @Override
    public Iterator<Map.Entry<Value, RID>> LessThan(Value value, boolean isEqual) {
        return directionalScan(value, isEqual, true);
    }

    /**
     * 大于查询：返回所有 key 大于 value 的 (Value, RID) 对，
     * 若 isEqual 为 true 则同时包含等于 value 的条目。
     * 预留为后续索引感知优化使用。
     */
    @Override
    public Iterator<Map.Entry<Value, RID>> MoreThan(Value value, boolean isEqual) {
        return directionalScan(value, isEqual, false);
    }

    private Iterator<Map.Entry<Value, RID>> directionalScan(Value boundary, boolean inclusive, boolean lessThan) {
        List<Map.Entry<Value, RID>> result = new ArrayList<>();
        var it = bptree.entryIterator();
        while (it.hasNext()) {
            var entry = it.next();
            int cmp = VC.compare(entry.getKey(), boundary);
            boolean matches = lessThan
                    ? (cmp < 0 || (inclusive && cmp == 0))
                    : (cmp > 0 || (inclusive && cmp == 0));
            if (matches) {
                addExpandedEntries(result, entry);
            } else if (lessThan) {
                break;
            }
        }
        if (lessThan) Collections.reverse(result);
        return result.iterator();
    }

    /**
     * 范围查询：返回 key 在 [low, high] 区间内的 (Value, RID) 对。
     * leftEqual/rightEqual 控制边界是否包含端点。
     * 预留为后续索引感知优化使用。
     */
    @Override
    public Iterator<Map.Entry<Value, RID>> Range(Value low, Value high, boolean leftEqual, boolean rightEqual) {
        List<Map.Entry<Value, RID>> result = new ArrayList<>();
        for (var entry : bptree.rangeSearch(low, high, leftEqual, rightEqual)) {
            addExpandedEntries(result, entry);
        }
        return result.iterator();
    }

    /**
     * 将 B+ 树中的所有条目展开为扁平的 (Value, RID) 迭代器。
     * B+ 树内部每个 key 对应一个 RID 列表，此方法将列表中的每个 RID
     * 与 key 组合成独立条目。
     */
    public Iterator<Map.Entry<Value, RID>> entryIterator() {
        List<Map.Entry<Value, RID>> result = new ArrayList<>();
        var it = bptree.entryIterator();
        while (it.hasNext()) {
            addExpandedEntries(result, it.next());
        }
        return result.iterator();
    }

    /** 将一个 B+ 树条目（Key -> List<RID>）展开为多个 (Key, RID) 对并添加到结果列表。 */
    private void addExpandedEntries(List<Map.Entry<Value, RID>> result, Map.Entry<Value, List<RID>> entry) {
        for (RID rid : entry.getValue()) {
            result.add(Map.entry(entry.getKey(), rid));
        }
    }

    /**
     * 将当前 B+ 树索引序列化为 JSON 文件。
     * 流程：通过 entryIterator 将 B+ 树展开为扁平 (Value, RID) 列表，
     * 封装为 IndexFileDTO，再由 Jackson ObjectMapper 写入文件。
     */
    public void saveToJson(String persistPath) {
        try {
            List<IndexEntryDTO> entries = new ArrayList<>();
            var it = entryIterator();
            while (it.hasNext()) {
                var e = it.next();
                entries.add(new IndexEntryDTO(
                        e.getKey().type.name(), e.getKey().value,
                        e.getValue().pageNum, e.getValue().slotNum));
            }
            IndexFileDTO dto = new IndexFileDTO(columnName, entries);
            objectMapper.writeValue(new File(persistPath), dto);
        } catch (IOException e) {
            Logger.error("Error saving index data: " + e.getMessage());
        }
    }

    /**
     * 从 JSON 文件反序列化并重建 B+ 树索引。
     *
     * <p>Jackson 类型修正：Jackson 在反序列化数值时，小整数会被推断为 Integer 而非 Long，
     * 浮点数可能被推断为 Integer/Long。而 {@link ValueComparator} 要求 INTEGER 类型的
     * 值必须为 Long，否则类型不匹配会导致 B+ 树比较异常。此处对三种常见偏离做归一化修正：
     * Integer -> Long（INTEGER 列）、Integer -> Double（FLOAT 列）、Long -> Double（FLOAT 列）。
     */
    private void loadFromJson(String persistPath) {
        try {
            File file = new File(persistPath);
            if (!file.exists()) return;
            IndexFileDTO dto = objectMapper.readValue(file, IndexFileDTO.class);
            this.columnName = dto.columnName;
            for (var entry : dto.entries) {
                ValueType vt = ValueType.valueOf(entry.keyType);
                Object keyVal = entry.keyValue;
                if (vt == ValueType.INTEGER && keyVal instanceof Integer) {
                    keyVal = ((Integer) keyVal).longValue();
                } else if (vt == ValueType.FLOAT && keyVal instanceof Integer) {
                    keyVal = ((Integer) keyVal).doubleValue();
                } else if (vt == ValueType.FLOAT && keyVal instanceof Long) {
                    keyVal = ((Long) keyVal).doubleValue();
                }
                Value key = new Value(keyVal, vt);
                RID rid = new RID(entry.pageNum, entry.slotNum);
                insertEntry(key, rid);
            }
        } catch (IOException e) {
            Logger.error("Error loading index data: " + e.getMessage());
        }
    }
}
