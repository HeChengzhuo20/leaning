# QA 答辩准备（按项目要求文件整理）

---

## 任务 2.1.3 SeqScan（10 分）

> 展示环节问答 —— 理解所提供的 SeqScan，能够详细解释其实现与执行逻辑。

**Q: SeqScan 的执行逻辑？**

A: 火山模型叶子节点，`Begin()` 打开文件句柄 → `hasNext()`/`Next()` 双层循环遍历。

```
hasNext() 外层翻页: for pageNum in 0..totalPages-1
            FetchPageHandle(pageNum) 从 BufferPool 拿这页
  内层扫槽位: for slotNum in 0..recordsPerPage-1
            BitMap.isSet(bitmap, slotNum) → 是1返回true
            → 空槽跳过
  这页扫完: UnpinPageHandle 释放引用 → 下一页
```

`Next()` 才真正消费：`GetRecord(RID)` 从 BufferPool 读 slot 内容 → `currentSlotNum++`。

**Q: totalPages 为什么减 1？**

A: `getNumberOfPages()` 返回物理页数（含 Header Page）。物理第 0 页是 Header Page 不存数据，`totalPages = numPages - 1`。`FetchPageHandle(logicalId)` 内部 `+1` 映射回物理页号。

**Q: hasNext() 和 Next() 的职责分离？**

A: `hasNext()` 只探测"下一个有效记录在哪"不消费数据不推进游标。`Next()` 才真正 `GetRecord` + `currentSlotNum++`。EXISTS 子查询利用这一点：只调 `hasNext()` 判断有没有行。

**Q: DELETE 后 SEQSCAN 还能扫到吗？**

A: 不能。DELETE 是 `BitMap.reset(bitmap, slot)` 逻辑删除，数据字节还在但 `isSet` 返回 false。

---

> 阐述你对 COUNT 操作的设计，并在展示环节接受问答。

**Q: COUNT 怎么实现的？**

A: `isAggregateQuery()` 识别 SELECT 只有一项且是 Function(COUNT/MAX/MIN) → `buildAggregate` 创建 `LogicalAggregateOperator` → 物理层 `AggregateOperator.Begin()` 全量吸干 child 数据：

```java
while (child.hasNext()) {
    child.Next();
    if ("*".equals(columnName)) count++;
    else {
        Value v = tuple.getValue(TabCol(t, col));
        if (v != null && v.value != null) count++;
    }
}
```

`hasNext()` 只返回一次 true，`Current()` 返回 `TempTuple([count值])`。

**Q: COUNT(*) 和 COUNT(col) 的区别？**

A: `*` 直接 count++，指定列会取 `tuple.getValue(col)`，值非 null 才 +1。

**Q: 支持哪些条件？**

A: AND、OR、=、>、>=、<、<=。条件求值在 `Tuple.evaluateCondition()` 里，递归处理 AndExpression/OrExpression，BinaryExpression 按操作符比较。

---

## DELETE 操作（10 分）

> 支持 DELETE 操作，完整支持条件（AND, OR, 等值及范围过滤）。Q&A during the presentation。

**Q: DELETE 的完整链路？**

A: `DELETE FROM t WHERE age > 20`
1. 逻辑计划：`handleDelete()` → `LogicalDeleteOperator(TableScan("t"), "t", whereExpr)`。DELETE 的逻辑树没有独立的 Filter 节点，WHERE 条件直接存在 LogicalDeleteOperator 里
2. 物理计划：`PhysicalPlanner.handleDelete()` → `SeqScanOperator` + `DeleteOperator(scanner, whereExpr)`
3. 执行：`DeleteOperator.Begin()` 里 SeqScan 逐行 → `tuple.eval_expr(whereExpr)` 匹配 → `fileHandle.DeleteRecord(rid)` → `deleteFromIndexes()` 同步索引

**Q: DELETE 是真删还是逻辑删除？**

A: 逻辑删除。`DeleteRecord` 调 `BitMap.reset(bitmap, slot)` 把对应 bit 置 0。数据字节还在原位，但 `SeqScan.hasNext()` 的 `isSet` 返回 false 不会再扫到。插入时 `firstBit(false, bitmap)` 找第一个 0，会优先复用被删槽位。

**Q: 被删的槽位能复用吗？什么机制？**

A: 能。`InsertRecord` 用 `firstBit(false, bitmap, maxN)` 找第一个 bit=0 的槽位。被删槽位 bit=0 → 优先被选中 → `set(bitmap, slot)` 置 1 → 写入新数据。同时页满时被删的页会加入空闲链表 `deletePageHandle`。

**Q: DELETE 支持哪些条件？**

A: 和 SELECT WHERE 完全一样（AND、OR、=、>、>=、<、<=）。`Tuple.eval_expr()` 走同一个 `evaluateCondition()`，递归处理 AndExpression/OrExpression，BinaryExpression 按操作符比较。

**Q: DELETE 后索引怎么同步？**

A: `dbManager.deleteFromIndexes(tableName, tuple)` → 遍历该表所有索引 → `InMemoryOrderedIndex.deleteEntry(key, rid)` → `saveToJson()` 持久化。

**Q: DELETE 的逻辑树为什么没有独立的 Filter 节点？**

A: SELECT 的 Filter 是独立流水线节点，夹在 SeqScan 和 Project 之间，负责把过滤后的行传给下游。DELETE 过滤完直接删了只输出行数，不需要传给下游，所以 WHERE 内联在 DeleteOperator.Begin() 的 while 循环里即可。

---

## 任务 2.2 进阶：连接算子与高级 SeqScan 计算（10 分）

> 展示环节问答（若此项未通过，则任务 2 进阶部分不得分）

### MAX() / MIN()

**Q: MAX/MIN 怎么实现的？**

A: `AggregateOperator.Begin()` 全量遍历 child，维护 `maxVal`/`minVal`：

```java
case "MAX": Value v = tuple.getValue(...);
            if (maxVal == null || compare(v, maxVal) > 0) maxVal = v;
case "MIN": if (minVal == null || compare(v, minVal) < 0) minVal = v;
```

### GROUP BY

**Q: GROUP BY 怎么分组的？**

A: HashMap。`buildGroupKey()` 把分组列值拼成字符串（多列用 `|` 分隔）→ 相同 key 的行归入同一桶 → 对每组调 `computeAggregates()` 算聚合 → 输出 `TempTuple`。

**Q: 如果 SELECT 里没有聚合函数怎么办？**

A: 自动兜底补 `COUNT(*)`。`SELECT dept FROM t GROUP BY dept` 等价于 `SELECT dept, COUNT(*) FROM t GROUP BY dept`。

### ORDER BY

**Q: ORDER BY 怎么实现的？**

A: 全量收集 child → `List.sort(Comparator)` → 多列逐级比较。DESC 原理：`asc ? cmp : -cmp`（比较结果取反）。

**Q: 多列排序规则？**

A: 先比第一列，不等直接返回；相等继续比第二列。

### Nested Loop Join

**Q: NLJ 执行流程？**

A: 左表固定一行 → 右表全扫一轮 → 匹配的行输出 → 右表扫完 `Close()+Begin()` 重置 → 左表推进一行 → 重复。复杂度 O(|左| × |右|)。JOIN 条件过滤由 `PhysicalPlanner` 额外包的 `FilterOperator` 完成，JoinOperator 本身只做笛卡尔积。

**Q: 三表 JOIN 怎么执行？**

A: 左深树——`Join(Join(a,b), c)`，物理上是两层 NLJ 嵌套。外层左孩子是第一层 NLJ 的输出，右孩子是 SeqScan(c)。

### IN / NOT IN

**Q: 怎么实现的？**

A: `Tuple.evaluateInExpression()`：从当前行取左边列值 → 遍历右边常量列表逐一比较 → `!isNot()` 翻转 IN/NOT IN。同一个循环体通过 `isNot` 控制互逆语义。

### EXISTS / NOT EXISTS

**Q: 怎么实现的？**

A: `Tuple.evaluateExists()`：子查询转 SQL 字符串 → 重走完整 `LogicalPlanner.resolveAndPlan()` + `PhysicalPlanner.generateOperator()` → 只用 `hasNext()` 探测有没有行，不调 `Next()` → `isNot ? !hasRows : hasRows`。对每行外查询数据都重跑一次子查询。

### ALTER TABLE

**Q: 怎么实现的？**

A: 全表重建——正则匹配截获 SQL（不走 JSqlParser）→ `readAllRows()` 全表扫描到内存 → 新增列填默认值（INT=0, FLOAT=0.0, CHAR=""），被删列跳过 → 清空所有旧索引（列偏移变了）→ `DeleteFile()` 删旧 data 文件 → `CreateFile()` 建新 data 文件 → 所有行重新编码插入 → 更新 meta JSON。

### 查询优化器

**Q: 索引怎么选择？**

A: `PhysicalPlanner.handleTableScan()` 查 `tableMeta.getIndexes()`，有索引 → `InMemoryIndexScanOperator`，没有 → `SeqScanOperator`。

---

## 任务 3：索引（10 分）

> 展示环节问答 —— 关注学生对查询优化器核心组件的理解与实现

**Q: 索引数据怎么构建的？**

A: `DBManager.createIndex()` 全表扫描已有记录 → 对每条记录取索引列值 → `InMemoryOrderedIndex.insertEntry(key, rid)` → JSON 持久化到 `CS307-DB/tableName/indexName.index`。

**Q: 索引文件存在哪？格式是什么？**

A: `CS307-DB/tableName/indexName.index`，JSON 格式持久化。

**Q: INSERT/DELETE/UPDATE 时索引怎么同步？**

A: INSERT → `insertIntoIndexes()` 遍历所有索引 `insertEntry(key, rid)`。DELETE → `deleteFromIndexes()` 遍历所有索引 `deleteEntry(key, rid)`。UPDATE → 先 `deleteFromIndexes`(旧值) → 更新记录 → `insertIntoIndexes`(新值)。

**Q: ALTER TABLE 后索引怎么处理？**

A: `clearIndexes()` 全部删除。ALTER TABLE 改变了列偏移（offset），旧索引文件全部失效，必须重建。

---

## 任务 4：事务（8 分）

> 展示环节问答（若此项未通过，则任务 4 不得分）

### Q1: 解释如何在 begin 命令中设计快照

A: `TransactionManager.begin()` → `createSnapshot()`：
1. `dbManager.persistRuntimeState()` 保证状态一致（FlushAllPages + dumpDiskMeta + saveMetaJson）
2. `Files.createTempDirectory()` 创建临时目录
3. `copyDirectoryContents()` 把整个 `CS307-DB/` 目录拷贝到临时目录
4. `inTransaction = true`，后续操作直接作用在原目录上

### Q2: 解释执行 commit 命令时，物理和逻辑结构会发生什么

A: `commit()`：
1. `dbManager.persistRuntimeState()` — BufferPool 脏页刷盘、meta_data.json 写入、disk_manager_meta.json 更新。所有内存中的修改落盘
2. `cleanupSnapshots()` — 删除 BEGIN 时创建的临时快照目录
3. `inTransaction = false`

逻辑结构（MetaManager 中 TableMeta）在事务中的操作已实时更新。物理结构（磁盘 data 文件）通过 FlushAllPages 保证一致。提交后数据永久落盘。

### Q3: 阐述你对保存点和回滚的设计

A:
- `savepoint(name)` — 在事务中再打一个快照（`createSnapshot()`），压入 `savepoints[name]` 栈。不影响 `inTransaction`
- `rollbackToSavepoint(name)` — 取栈顶快照，`restoreSnapshot()` 覆盖数据库目录 + `bufferPool.ResetAll()` + `metaManager.reload()`。回滚后**事务仍然活跃**，可继续操作
- `releaseSavepoint(name)` — 栈顶出栈 + 删除快照目录。只是清理资源，不恢复数据
- `rollback()` — 恢复到 `transactionSnapshot`（BEGIN 时拍的），清理所有 savepoint，`inTransaction = false`

整体方案：基于文件快照的简易事务实现。优点实现简单；缺点大数据库复制开销大，非 WAL/MVCC。
