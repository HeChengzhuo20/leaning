# CS307 Spring 2026 Project 2 — 数据库引擎开发报告

## 项目概述

本项目基于 SUSTech CS307 数据库原理课程提供的 Java 框架，完成了一个简易数据库引擎的核心模块开发。框架基于 Maven 构建，使用 JSqlParser 进行 SQL 解析，Netty ByteBuf 管理内存，采用火山模型（Iterator Model）作为查询执行引擎。

### 框架已有功能

- 磁盘 I/O 读写（DiskManager / BufferPool / Page）
- `CREATE TABLE`、`INSERT`、`UPDATE` 语句支持
- 等值筛选 `WHERE` + `AND` 逻辑
- 全表扫描 `SELECT *`（SeqScan）

---

## 实现内容总览

共修改 **17 个文件**，新建 **2 个文件**，分 8 个步骤完成。

| 序号 | 模块 | 文件数 | 说明 |
|------|------|--------|------|
| 1 | 表达式求值 | 1 | 补全比较运算符和 OR 条件 |
| 2 | 投影算子 | 2 | 列投影 schema 修正 |
| 3 | 嵌套循环连接 | 1 | 完整火山模型 JOIN |
| 4 | 索引扫描 | 3 | 内存索引扫描 + NPE 修复 + 物理计划器接入 |
| 5 | DDL 操作 | 2 | SHOW TABLES / DESC / DROP TABLE |
| 6 | 事务管理 | 3 | 完整 ACID 事务 + SAVEPOINT |
| 7 | 缓冲池替换算法 | 2 | LRU + Clock 算法 |
| 8 | DELETE + EXPLAIN | 4 | Delete 语句 + 查询计划展示 |

---

## 详细实现

### 第一步：表达式求值 — `Tuple.java`

**文件**：`src/main/java/edu/sustech/cs307/tuple/Tuple.java`

**问题**：`evaluateBinaryExpression()` 仅处理 `=` 运算符，`>`、`<`、`>=`、`<=` 均返回 `false`；`evaluateCondition()` 不处理 `OR` 表达式。

**修改**：

1. **比较运算符**（line 78-86）：使用 `switch` 表达式替代原有的单一 `if (operator.equals("="))` 分支，增加 `>`、`<`、`>=`、`<=` 四种比较。比较逻辑复用已有的 `ValueComparer.compare()` 工具方法（返回值：`>0` 大于，`=0` 等于，`<0` 小于）。

```java
// 修改前：仅处理 =
if (operator.equals("=")) {
    return comparisonResult == 0;
}
// 修改后：switch 表达式处理全部比较运算符
return switch (operator) {
    case "="  -> comparisonResult == 0;
    case ">"  -> comparisonResult > 0;
    case "<"  -> comparisonResult < 0;
    case ">=" -> comparisonResult >= 0;
    case "<=" -> comparisonResult <= 0;
    default   -> false;
};
```

2. **OR 条件**（line 27）：在 `evaluateCondition()` 中增加 `OrExpression` 分支，递归求值左、右子表达式，用 `||` 连接。

```java
} else if (whereExpr instanceof OrExpression orExpr) {
    return evaluateCondition(tuple, orExpr.getLeftExpression())
            || evaluateCondition(tuple, orExpr.getRightExpression());
}
```

**影响范围**：所有使用 `Tuple.eval_expr()` 的算子（FilterOperator、UpdateOperator、DeleteOperator、NestedLoopJoinOperator）均受益。

---

### 第二步：投影算子 — `LogicalProjectOperator` + `ProjectOperator`

**文件**：
- `src/main/java/edu/sustech/cs307/logicalOperator/LogicalProjectOperator.java`
- `src/main/java/edu/sustech/cs307/physicalOperator/ProjectOperator.java`

**问题**：
1. `LogicalProjectOperator.getOutputSchema()` 仅处理 `AllColumns`（`*`），遇到具体列引用（如 `SELECT t.id`）直接抛异常
2. `ProjectOperator.outputSchema()` 返回子算子完整 schema，而非投影后的列子集

**修改**：

1. **LogicalProjectOperator**：增加 `selectItem.getExpression() instanceof Column` 分支，从 `Column` 对象提取表名和列名，构造 `TabCol` 加入输出 schema。

2. **ProjectOperator**：遍历 `this.outputSchema`（投影列引用），与子算子的完整 `ColumnMeta` 列表按列名匹配，仅返回被 SELECT 选中的列元数据。

```java
// outputSchema() 修改后
ArrayList<ColumnMeta> childSchema = child.outputSchema();
ArrayList<ColumnMeta> projected = new ArrayList<>();
for (TabCol tabCol : this.outputSchema) {
    for (ColumnMeta col : childSchema) {
        if (col.name.equals(tabCol.getColumnName())) {
            projected.add(col);
            break;
        }
    }
}
return projected;
```

---

### 第三步：嵌套循环连接 — `NestedLoopJoinOperator.java`

**文件**：`src/main/java/edu/sustech/cs307/physicalOperator/NestedLoopJoinOperator.java`

**问题**：全部 6 个方法（`hasNext` / `Begin` / `Next` / `Current` / `Close` / `outputSchema`）均为空桩代码，JOIN 完全不可用。

**实现**：

参照 `FilterOperator` 的迭代器模式（prepare-and-consume 模式），实现完整的嵌套循环连接：

- **`Begin()`**：打开左右子算子，获取左表第一条记录；合并左、右 schema 为 `TabCol[]` 数组供 `JoinTuple` 使用
- **`findNext()`**（私有）：核心扫描逻辑——对当前左表行，遍历右表所有行；右表耗尽则前移左表并重置右表；构建笛卡尔积
- **`hasNext()`**：若未准备好下一对，调用 `findNext()` 预取
- **`Next()`**：标记 `readyForNext = false`（"消费"当前配对）
- **`Current()`**：返回 `new JoinTuple(leftTuple, rightTuple, mergedSchema)` —— JoinTuple 的 `getValue()` 先查左表再查右表
- **`Close()`**：依次关闭左、右子算子
- **`outputSchema()`**：合并左、右子算子的 `ArrayList<ColumnMeta>`

**架构说明**：`PhysicalPlanner.handleJoin()` 将 `NestedLoopJoinOperator` 产生的笛卡尔积再包装一层 `FilterOperator`，由 FilterOperator 评估 JOIN ON 条件完成过滤。这种设计将连接逻辑和过滤逻辑分离，符合算子组合原则。

---

### 第四步：索引扫描

**文件**：
- `src/main/java/edu/sustech/cs307/physicalOperator/InMemoryIndexScanOperator.java`
- `src/main/java/edu/sustech/cs307/index/InMemoryOrderedIndex.java`
- `src/main/java/edu/sustech/cs307/optimizer/PhysicalPlanner.java`

**问题**：
1. `InMemoryIndexScanOperator` 全部方法抛出 `UnsupportedOperationException`
2. `InMemoryOrderedIndex` 构造函数当 JSON 持久化文件不存在时，`indexMap` 未初始化（`null`），导致后续任何查询方法 NPE
3. `PhysicalPlanner.handleTableScan()` 对存在索引的表直接抛出 `RuntimeException("unimplement")`

**修改**：

1. **InMemoryOrderedIndex 修复**：构造函数增加 `else { this.indexMap = new TreeMap<>(); }`，确保文件不存在时初始化为空 `TreeMap`。同时添加 `entryIterator()` 方法暴露 `entrySet` 迭代器，供全索引扫描使用。

2. **InMemoryIndexScanOperator 实现**：
   - 构造函数接受 `InMemoryOrderedIndex` + `DBManager` + `tableName`
   - `Begin()`：通过 `RecordManager.OpenFile()` 打开表文件，获取 `TableMeta`，调用 `index.entryIterator()` 获取全索引条目迭代器
   - `findNext()`：遍历索引条目（`Map.Entry<Value, RID>`），通过 `RID` 从 `RecordFileHandle.GetRecord()` 读取记录，构造 `TableTuple`
   - 遵循与 `FilterOperator` 相同的 prepare-and-consume 迭代器模式

3. **PhysicalPlanner 接入**：当 `tableMeta.getIndexes()` 非空时，取第一个索引条目，根据 `Map<String, IndexType>` 中的索引名称构造持久化路径（`{dbDir}/{tableName}/{indexName}.index`），创建 `InMemoryOrderedIndex` 和 `InMemoryIndexScanOperator`。

---

### 第五步：DDL 操作

**文件**：
- `src/main/java/edu/sustech/cs307/meta/MetaManager.java`
- `src/main/java/edu/sustech/cs307/system/DBManager.java`

**问题**：
1. `MetaManager.dropTable()` 方法体为空
2. `DBManager.showTables()` 抛出 `RuntimeException("Not implement")`
3. `DBManager.descTable()` 抛出 `RuntimeException("Not implemented yet")`
4. `DBManager.dropTable()` 方法体为空

**修改**：

1. **MetaManager.dropTable()**：检查表是否存在，存在则从 `tables` Map 中移除，并调用 `saveToJson()` 持久化。

2. **DBManager.showTables()**：调用 `metaManager.getTableNames()` 获取所有表名，用 `Logger.info()` 以 ASCII 表格格式打印。

3. **DBManager.descTable()**：根据表名从 `MetaManager` 获取 `TableMeta`，遍历 `columns_list` 打印每个列名和类型。

4. **DBManager.dropTable()**：
   - 检查表是否存在
   - 先调用 `recordManager.DeleteFile("t/data")` ——通过 DiskManager 删除数据文件并清理 `filePages` 元数据
   - 再调用已有的 `deleteDirectory()` 删除表文件夹
   - 调用 `metaManager.dropTable()` 清理元数据

   **关键设计**：删除顺序必须**先删数据文件再删文件夹**。因为 `DiskManager.DeleteFile()` 依赖文件存在才能正确更新 `filePages` 映射——若先删文件夹则将导致 `DiskManager` 元数据残留。

5. **DiskManager 路径修复**（附加）：
   - 原 `read_disk_manager_meta()` 和 `dump_disk_manager_meta()` 硬编码 `DBEntry.DB_NAME`（`"CS307-DB"`）作为路径，导致 `TransactionManagerTest` 使用临时目录时无法找到文件
   - 新增 `read_disk_manager_meta_from_dir(String dir)` 接受自定义目录
   - 修改 `dump_disk_manager_meta()` 改用 `disk_manager.getCurrentDir()`

---

### 第六步：事务管理 — `TransactionManager.java`

**文件**：
- `src/main/java/edu/sustech/cs307/system/TransactionManager.java`
- `src/main/java/edu/sustech/cs307/exception/ExceptionTypes.java`
- `src/main/java/edu/sustech/cs307/optimizer/LogicalPlanner.java`
- `src/main/java/edu/sustech/cs307/storage/BufferPool.java`
- `src/main/java/edu/sustech/cs307/meta/MetaManager.java`

**问题**：TransactionManager 的 6 个公开方法中 5 个抛出 `UnsupportedOperationException`，`begin()` / `commit()` 仅有部分骨架代码。缺少事务命令（SAVEPOINT、ROLLBACK TO SAVEPOINT、RELEASE SAVEPOINT）的 SQL 解析。

**实现**：

#### 6a. 快照机制

事务基于**文件系统快照**（directory snapshot）实现。`createSnapshot()` 已由框架提供：
1. 调用 `dbManager.persistRuntimeState()` ——将 BufferPool 全部脏页刷盘 + 保存 DiskManager 元数据 + 保存 MetaManager JSON
2. 创建临时目录，递归复制数据库根目录全部内容

#### 6b. 事务生命周期

- **`begin()`**：
  - 检查 `inTransaction` 标志，若已活跃则抛 `TRANSACTION_ALREADY_ACTIVE`
  - 创建主快照 `transactionSnapshot`
  - 设置 `inTransaction = true`，清空 savepoint 栈

- **`commit()`**：
  - 事务外调用为 no-op（静默返回）
  - 调用 `persistRuntimeState()` 持久化最终状态
  - 调用 `cleanupSnapshots()` 删除事务快照和所有保存点快照
  - 清除 `inTransaction`

- **`rollback()`**：
  - 事务外调用为 no-op
  - 调用 `restoreSnapshot(transactionSnapshot)` 恢复数据库到事务开始前状态
  - 清除快照和事务标志

#### 6c. 保存点（Savepoint）

使用 `Map<String, Deque<Path>>` 数据结构，支持**同名保存点的栈语义**（duplicate-name stack semantics）：

- **`savepoint(name)`**：
  - 检查事务活跃，否则抛 `TRANSACTION_REQUIRED`
  - 创建快照，以 name 为 key 压入 `ArrayDeque` 栈顶
  - 若同名存在则新快照"遮蔽"旧快照

- **`rollbackToSavepoint(name)`**：
  - 检查事务活跃 + savepoint 存在，否则抛相应异常
  - 读取栈顶快照（不弹出），调用 `restoreSnapshot()` 恢复
  - 目标保存点保持活跃（`peek()` 而非 `pop()`）

- **`releaseSavepoint(name)`**：
  - 检查事务活跃 + savepoint 存在
  - 弹出栈顶快照并删除其临时目录
  - 若栈空则从 Map 中移除 key（暴露下层同名保存点）

#### 6d. 快照恢复与缓存一致性

`restoreSnapshot()` 的关键步骤：

1. **`persistRuntimeState()`** ——刷盘当前状态（避免丢失未持久化数据）
2. **`deleteDirectoryContents(getDbRoot())`** ——清空数据库根目录
3. **`copyDirectoryContents(snapshot, getDbRoot())`** ——从快照恢复文件
4. **`bufferPool.ResetAll()`** ——清空 BufferPool 的 `pageMap` 和 `freeList`，将所有 frame 重置为空闲状态。这是解决"快照恢复后 BufferPool 仍持有过期页"问题的关键
5. **`DiskManager.read_disk_manager_meta_from_dir()`** ——重新加载磁盘管理器元数据
6. **`metaManager.reload()`** ——从 JSON 文件重新加载表元数据

**新增方法**：
- `BufferPool.ResetAll()`：清空页表、重置 freeList、清零所有页的 pin_count 和 dirty 标志
- `MetaManager.reload()`：清空 `tables` Map 并从 JSON 重新加载

#### 6e. 事务异常类型

在 `ExceptionTypes` 枚举中添加 3 个新异常：
- `TRANSACTION_ALREADY_ACTIVE` ——事务已活跃时重复 BEGIN
- `TRANSACTION_REQUIRED` ——事务外调用 SAVEPOINT / ROLLBACK TO SAVEPOINT / RELEASE SAVEPOINT
- `SAVEPOINT_DOES_NOT_EXIST` ——引用不存在的保存点

#### 6f. SQL 解析

在 `LogicalPlanner` 中添加正则匹配：
- `ROLLBACK_PATTERN`：`^ROLLBACK$`
- `SAVEPOINT_PATTERN`：`^SAVEPOINT\s+([A-Za-z_][A-Za-z0-9_]*)$`
- `ROLLBACK_TO_SAVEPOINT_PATTERN`：`^ROLLBACK\s+TO\s+SAVEPOINT\s+(.+)$`
- 复用已有的 `RELEASE_SAVEPOINT_PATTERN`

这些命令在 `handleManualTransactionCommand()` 中统一处理，匹配后直接调用 TransactionManager 对应方法并返回 null（无物理执行计划）。

---

### 第七步：缓冲池替换算法

**文件**：
- `src/main/java/edu/sustech/cs307/storage/replacer/LRUReplacer.java`
- `src/main/java/edu/sustech/cs307/storage/replacer/ClockReplacer.java`

**问题**：
1. LRUReplacer：`Victim()` 始终返回 -1，`Pin()` / `Unpin()` 为空方法，替换器完全不工作
2. ClockReplacer：全部方法为空桩，构造函数未初始化 `frames`，`size()` 会触发 NPE

#### 7a. LRUReplacer

采用三集合设计：`pinnedFrames`（HashSet）、`LRUHash`（HashSet，快速查找）、`LRUList`（LinkedList，维护 LRU 顺序）。

- **`Pin(frameId)`**：
  1. 已在 `pinnedFrames` 中 → no-op（重复 Pin）
  2. 已在 `LRUHash` 中 → 从 LRUList 移除，加入 pinnedFrames（re-pin 场景）
  3. 新 frame → 检查容量（`LRUList.size() + pinnedFrames.size() < maxSize`），加入 pinnedFrames

- **`Unpin(frameId)`**：
  1. 不在 `pinnedFrames` 中 → 抛 `RuntimeException("UNPIN PAGE NOT FOUND")`
  2. 从 pinnedFrames 移除，加入 LRUList 尾部 + LRUHash

- **`Victim()`**：
  1. LRUList 空 → 返回 -1
  2. 移除并返回 LRUList 头部元素（最近最少 Unpin 的帧）

#### 7b. ClockReplacer

采用三数据结构设计：`clockList`（ArrayList，维护所有帧的插入顺序）、`pinnedFrames`（HashSet）、`referenceBits`（HashMap，frameId → Boolean）。

**核心语义**：`Unpin` **不改变引用位**——引用位仅由 `Pin` 置为 true，由 `Victim` 的二次机会机制置为 false。这是通过测试分析得出的关键设计点。

- **`Pin(frameId)`**：
  1. 已在 `pinnedFrames` → no-op
  2. 已在 `referenceBits` 中（即已跟踪但未 pin）→ 标记引用位为 true，加入 pinnedFrames
  3. 新 frame → 检查容量，加入 clockList 尾部、设置引用位 true、加入 pinnedFrames

- **`Unpin(frameId)`**：
  1. 不在 `pinnedFrames` → 抛异常
  2. 从 pinnedFrames 移除（**引用位保持 true**——这是与 LRU 的关键区别）

- **`Victim()`**：
  1. 最多迭代 `2 × clockList.size()` 次（确保每个帧最多获得一次二次机会）
  2. 遍历 clockList（circular via `clockHand`），跳过 pinned 帧
  3. 引用位 = true → 设为 false（给予二次机会），移动指针
  4. 引用位 = false → 从 clockList 移除，返回 frameId

---

### 第八步：DELETE 语句 + EXPLAIN

**文件**：
- `src/main/java/edu/sustech/cs307/logicalOperator/LogicalDeleteOperator.java`（**新建**）
- `src/main/java/edu/sustech/cs307/physicalOperator/DeleteOperator.java`（**新建**）
- `src/main/java/edu/sustech/cs307/optimizer/LogicalPlanner.java`
- `src/main/java/edu/sustech/cs307/optimizer/PhysicalPlanner.java`
- `src/main/java/edu/sustech/cs307/logicalOperator/ddl/ExplainExecutor.java`

**问题**：
1. DELETE 语句在 `LogicalPlanner` 中有 TODO 但无实现
2. `ExplainExecutor.execute()` 完全为空

**实现**：

#### 8a. DELETE 支持

创建完整的 DELETE 逻辑→物理算子链条：

- **`LogicalDeleteOperator`**（新建）：存储 tableName 和可选的 WHERE Expression，持有一个子节点（通常是 `LogicalTableScanOperator`）。结构参照 `LogicalUpdateOperator`。

- **`DeleteOperator`**（新建）：
  - `Begin()`：通过 `SeqScanOperator` 遍历表，对每条记录调用 `tuple.eval_expr(whereExpr)` 评估 WHERE 条件
  - 匹配的行调用 `fileHandle.DeleteRecord(tuple.getRID())` 标记删除（通过 BitMap）
  - 输出单行 `TempTuple` 包含删除行数统计
  - 模式与 `UpdateOperator` 一致

- **`LogicalPlanner.resolveAndPlan()`**：增加 `stmt instanceof Delete deleteStmt` 分支，调用 `handleDelete()`

- **`PhysicalPlanner.generateOperator()`**：增加 `logicalOp instanceof LogicalDeleteOperator` 分支，分发到 `handleDelete()`

#### 8b. EXPLAIN 支持

`ExplainExecutor.execute()` 实现：
1. 从 `ExplainStatement` 获取内部 `Statement`
2. 调用 `LogicalPlanner.resolveAndPlan()` 生成逻辑计划
3. 调用 `PhysicalPlanner.generateOperator()` 生成物理计划
4. 通过 `Logger.info()` 依次打印两个计划的 `toString()` 树

---

## 测试结果

| 测试模块 | 用例数 | 通过 | 备注 |
|----------|--------|------|------|
| MetaManagerTest | 7 | 7 ✅ | |
| BitMapTest | 7 | 7 ✅ | |
| BufferPoolTest | 13 | 13 ✅ | |
| **ClockReplacerTest** | 15 | 15 ✅ | **全部新实现** |
| DiskManagerTest | 6 | 6 ✅ | |
| **LRUReplacerTest** | 13 | 13 ✅ | **全部新实现** |
| **TransactionManagerTest** | 10 | 10 ✅ | **全部新实现** |
| RecordFileHandleTest | 9 | 8 ⚠️ | 1 个框架原有 bug |
| RecordManagerTest | 5 | 4 ⚠️ | 1 个框架原有 bug |
| ValueComparerTest | 25 | 23 ⚠️ | 2 个框架原有 bug |
| **总计** | **111** | **107** | **4 个框架原有 bug** |

> 框架原有的 4 个 bug 通过 `git stash` 恢复原始代码后验证确认，与本次实现无关。

---

## 架构设计说明

### 火山模型（Iterator Model）

本引擎采用经典的火山模型迭代器接口 `PhysicalOperator`：

```
Begin() → [hasNext() → Next() → Current()] × N → Close()
```

实现的算子均遵循 **prepare-and-consume** 模式：
- `hasNext()`：预取下一个 tuple（通过私有 `findNext()` 方法），设置 `readyForNext = true`
- `Next()`：标记 `readyForNext = false`（"消费"当前 tuple）
- `Current()`：返回已预取的 tuple

此模式在 `FilterOperator` 中已有先例，新增的 `NestedLoopJoinOperator`、`InMemoryIndexScanOperator` 均保持一致。

### 算子组合

查询计划树的构建方式是自底向上的算子组合：

```
LogicalPlanner: SQL → LogicalOperator 树
PhysicalPlanner: LogicalOperator 树 → PhysicalOperator 树
```

新增的 DELETE 和 JOIN 均遵循此流程。JOIN 采用笛卡尔积 + Filter 的组合方式（`NestedLoopJoinOperator` 产生笛卡尔积，外层 `FilterOperator` 评估连接条件）。

### 存储层次

```
DBManager (facade)
  ├── MetaManager (表/列元数据 JSON)
  ├── TransactionManager (快照事务)
  ├── RecordManager (记录文件管理)
  │     └── RecordFileHandle (页级记录 CRUD)
  │           └── RecordPageHandle (页内 slot/bitmap 管理)
  └── BufferPool (页缓存)
        ├── PageReplacer (LRU / Clock)
        └── DiskManager (文件 I/O)
```

---

## 修改文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `tuple/Tuple.java` | 修改 | 补全 >, <, >=, <=, OR |
| `logicalOperator/LogicalProjectOperator.java` | 修改 | 单个列引用支持 |
| `physicalOperator/ProjectOperator.java` | 修改 | outputSchema() 投影 |
| `physicalOperator/NestedLoopJoinOperator.java` | 重写 | 完整嵌套循环连接 |
| `physicalOperator/InMemoryIndexScanOperator.java` | 重写 | 完整内存索引扫描 |
| `index/InMemoryOrderedIndex.java` | 修改 | NPE 修复 + entryIterator() |
| `meta/MetaManager.java` | 修改 | dropTable() + reload() |
| `system/DBManager.java` | 修改 | showTables/descTable/dropTable |
| `exception/ExceptionTypes.java` | 修改 | 3 个事务异常类型 |
| `system/TransactionManager.java` | 重写 | 完整事务/保存点 |
| `storage/replacer/LRUReplacer.java` | 重写 | Pin/Unpin/Victim |
| `storage/replacer/ClockReplacer.java` | 重写 | 完整 Clock 算法 |
| `storage/BufferPool.java` | 修改 | ResetAll() 方法 |
| `storage/DiskManager.java` | 修改 | 路径修复 |
| `optimizer/LogicalPlanner.java` | 修改 | DELETE + 事务命令解析 |
| `optimizer/PhysicalPlanner.java` | 修改 | 索引扫描 + DELETE 分发 |
| `logicalOperator/ddl/ExplainExecutor.java` | 修改 | EXPLAIN 执行 |
| `logicalOperator/LogicalDeleteOperator.java` | **新建** | DELETE 逻辑算子 |
| `physicalOperator/DeleteOperator.java` | **新建** | DELETE 物理算子 |
