# 项目2：数据库系统开发

**设计：** 教学组  
**演示：** 张子阳（2025年提供），黄亮（2026年修改）  
**展示时间：** 第15周

## 项目介绍

为响应教育部“101计划”对数据库系统核心能力培养的强调，推动教学从“使用数据库”向“构建数据库”转变，本项目聚焦数据库内核实现。通过模块化的实验任务，学生将深入理解数据库管理系统的核心原理与工程实践，培养系统级开发能力。

GitHub 资源：https://github.com/CS307-Database/engine-project

本项目基于一个提供的 Java 框架（部分核心模块已实现），要求开发一个简单的数据库系统，涉及模块包括：SQL 解析、逻辑算子、物理算子、存储层设计及数据转换。学生需理解该框架，并在已有内容和代码示例的基础上完成或扩展各模块。框架目前已包含以下功能：

- 磁盘 I/O 读写（存储层设计）
- 支持 CREATE TABLE, INSERT, UPDATE 语句
- 等值过滤（WHERE）与逻辑运算（AND）
- 全表扫描（SELECT * 和 SeqScan 操作）

学生可以使用提供的项目结构，也可以构建全新的结构，只需满足任务要求即可。

## 数据准备

项目展示时，须至少创建一张测试表，并包含 30 行以上的数据。例如：

**建表**

```sql
create table t( id int, name char, age int, gpa float);
```

**插入**

```sql
insert into t (id, name, age, gpa) values (1, 'a', 18, 3.6);
insert into t (id, name, age, gpa) values (2, 'b', 19, 3.65);
insert into t (id, name, age, gpa) values (3, 'abb', 18, 3.86);
insert into t (id, name, age, gpa) values (4, 'abc', 19, 2.34);
insert into t (id, name, age, gpa) values (5, 'ef', 20, 3.25);
insert into t (id, name, age, gpa) values (6, 'bbc', 21, 3.20);
```

**查询**
```sql
select * from t;
select * from t where t.age = 19;
```

**更新**
```sql
update t set t.name = 'apple' where t.id = 1;
```

## 评分准则

- **基础部分：** 共 80 分，所有学生必须实现。
- **进阶部分：** 共 20 分。
  - 进阶部分包含在 2.2 连接算子与高级 SeqScan 计算、以及 3. 索引 中。分数可在这些部分之间转移，但最高溢出不超过 5 分。
  - 4. 事务 部分占 8 分，其溢出分数仅能计入进阶部分。
- 对于原始代码中的 bug，可提交 Pull Request，并以此获得进阶部分分数。
- **展示环节问答（Q&A）：** 该环节包括但不限于以下形式：
  - 回答问题（如选择题）
  - 阐述设计过程
  - 现场重写代码
  - **若回答错误，该部分及其关联的基础和进阶要求均不得分。**

---

## 任务 1：存储管理（20 分）

### 1. 页面置换策略 —— 最近最少使用（LRU）算法（10 分）
完成 `LRUReplacer` 中的 `Victim()`, `Pin(int frameId)` 和 `Unpin(int frameId)` 方法，并通过 `LRUReplacerTest` 单元测试。

### 2. Clock 置换器
实现 `PageReplacer` 接口，并完成 `ClockReplacer` 中的 `Victim()`, `Pin(int frameId)` 和 `Unpin(int frameId)` 方法，通过 `ClockReplacerTest` 单元测试。

---

## 任务 2：查询处理（60 分）

### 1. 基础：SQL 语句实现（50 分）

当前教学框架已支持以下功能，学生可在此基础上扩展：

**1. 表管理**
- 支持 `CREATE TABLE` 语句，至少包含以下数据类型：
  - `INT`（整数）
  - `VARCHAR`（变长字符串）
  - `DOUBLE`（双精度浮点）
- 表必须持久化存储在磁盘上，确保系统重启后数据仍存在。

**2. 数据操作**
- 支持 `INSERT` 和 `UPDATE` 操作。
- 至少需要插入和维护 30 条记录，以测试系统稳定性与存储管理。
- 所有数据修改操作（插入、删除、更新）必须实时写入磁盘，确保持久性。

#### 1.1 基本 DDL（数据定义语言）操作（20 分）
以下所有操作，无论成功或失败，都不得影响程序运行，并应生成相应的日志。

- **支持 `show tables` 命令。** 预期输出示例：
  ```
  21:29:38.281 INFO: Tables
  21:29:38.281 INFO: Tables
  21:29:38.281 INFO:t
  21:29:38.300 INFO: t
  21:29:38.301 INFO: a
  21:29:38.301 INFO:
  ```

- **支持 `describe table` 命令。** 返回表名、列名和数据类型。若表不存在，应抛出异常或记录错误。
  ```
  describe t;
  ```
  预期输出示例：
  ```
  21:35:18.211 INFO: | Field | Type |
  21:35:18.212 INFO: | id    | int  |
  21:35:18.212 INFO: | name  | char |
  21:35:18.212 INFO: | age   | int  |
  21:35:18.212 INFO: | gpa   | float |
  21:35:18.212 INFO:
  ```

- **支持 `DROP TABLE` 操作。** 无论表是否存在，均需妥善处理并记录日志。

- **支持 `EXPLAIN` 显示查询计划。** 示例：
  ```sql
  explain select t.id, t.name from t where t.age > 18
  ```
  输出：
  ```
  21:38:18.602 INFO: ProjectOperator(selectItems=[t.id, t.name])
  LogicalFilterOperator(condition = t.age > 18 )
  TableScanOperator(table = t)
  ```

#### 1.2 逻辑与物理算子（20 分）
- **支持投影操作（列选择，即 `ProjectOperator`）**，允许选择任意列，而非仅限 `SELECT *`。
  ```sql
  select t.id, t.name from t where t.age > 18
  ```
  输出示例：
  ```
  21:39:20.082 INFO: t.id t.name
  21:39:20.099 INFO: t.id t.name
  21:39:20.099 INFO: + + + + + + + + + + + + + + + + + + + +
  21:39:20.143 INFO: 4 abc
  21:39:20.143 INFO: + + + + + + + + + + + + + + + + + + + +
  21:39:20.143 INFO: 6 bbc
  21:39:20.144 INFO: + + + + + + + + + + + + + + + + + + + +
  ```

- **实现全表扫描和条件过滤（WHERE 子句解析）**，需支持：
  - 对任意列使用 `AND`, `OR` 逻辑
  - 等值和范围查询：`=`, `>`, `>=`, `<`, `<=`
  
  示例：
  ```sql
  select * from t1 where coll = xxx or col2 = yyy;
  select * from t1 where coll > xxx;
  select * from t1 where coll > xxx and col2 = yyy;
  ```

#### 1.3 顺序扫描实现（SeqScan）（10 分）
- **展示环节问答** —— 理解所提供的 SeqScan，能够详细解释其实现与执行逻辑，实现细节或回答问题将在展示时评估。
- **支持 `COUNT` 操作**，并完整支持条件（`AND`, `OR`, 等值及范围过滤）。（10 分）
- 阐述你对 COUNT 操作的设计，并在展示环节接受问答。

### 2. 进阶：连接算子与高级 SeqScan 计算（10 分）
- 支持聚合函数：`MAX()`, `MIN()`, `GROUP BY`
- 支持 `ORDER BY`
- 为等值连接实现嵌套循环连接（Nested Loop Join）
- 支持 `IN`, `NOT IN`, `EXISTS`
- 支持部分 `ALTER TABLE` 操作
- 实现查询优化器，为不同的 SQL 语句生成不同的查询计划
- **展示环节问答**（若此项未通过，则任务 2 进阶部分不得分）

---

## 任务 3（进阶）：索引（10 分）

**实现内存中的 B+ 树索引。**

1. **索引支持：**
   - 识别 `create index xx on t(col)` 和 `drop index xx` 语句，并相应修改 JSON 文件。
   - 在项目框架内，基于索引构建内存中的 B+ 树，并能够打印各节点。
   - 支持创建多个索引并构建多棵 B+ 树。
   - 支持在项目单次运行期间动态创建 B+ 树，并进行插入和删除操作。

2. **验证：**
   - 使用足够大的数据集进行测试。
   - 确保索引功能的正确性和性能。

### 展示环节问答
注意：此任务关注学生对查询优化器核心组件的理解与实现，需要兼具理论知识与工程实践能力。

---

## 任务 4：事务（8 分）

1. 通过 `TransactionManagerTest` 中的所有测试用例。（2 分）
   在 `TransactionManagerApi` 中实现 `rollback()`, `savepoint(String savepointName)`, `rollbackToSavepoint(String savepointName)` 和 `releaseSavepoint(String savepointName)` 方法，并完成 `TransactionManagerTest` 的所有测试用例。

2. **展示环节问答**。（若此项未通过，则任务 4 不得分。）
   - 解释如何在 `begin` 命令中设计快照（snapshot）。
   - 解释执行 `commit` 命令时，物理和逻辑结构会发生什么。
   - 阐述你对保存点（savepoint）和回滚（rollback）的设计。

---

## 任务 5：展示（10 分）

1. 完整的命令行界面，用于输入命令和显示结果。
2. 尽可能完善异常处理机制的设计。
3. 清晰有效的课堂展示与表达能力。
4. 在规定时间内完成。
5. 所有团队成员均无迟到或造成延误。

