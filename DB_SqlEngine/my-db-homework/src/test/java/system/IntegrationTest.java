package system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.MetaManager;
import edu.sustech.cs307.optimizer.LogicalPlanner;
import edu.sustech.cs307.optimizer.PhysicalPlanner;
import edu.sustech.cs307.physicalOperator.PhysicalOperator;
import edu.sustech.cs307.storage.BufferPool;
import edu.sustech.cs307.storage.DiskManager;
import edu.sustech.cs307.storage.replacer.ClockReplacer;
import edu.sustech.cs307.storage.replacer.PageReplacer;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.system.RecordManager;
import edu.sustech.cs307.system.TransactionManager;
import edu.sustech.cs307.tuple.Tuple;
import edu.sustech.cs307.value.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.*;

class IntegrationTest {

    @TempDir
    Path tempDir;

    private DBManager dbManager;

    @BeforeEach
    void setUp() throws DBException {
        HashMap<String, Integer> fileOffsets = new HashMap<>();
        DiskManager diskManager = new DiskManager(tempDir.toString(), fileOffsets);
        IntFunction<PageReplacer> replacerFactory = ClockReplacer::new;
        BufferPool bufferPool = new BufferPool(16, diskManager, replacerFactory.apply(16));
        RecordManager recordManager = new RecordManager(diskManager, bufferPool);
        MetaManager metaManager = new MetaManager(tempDir.resolve("meta").toString());
        dbManager = new DBManager(diskManager, bufferPool, recordManager, metaManager, null, replacerFactory);
        dbManager.setTransactionManager(new TransactionManager(dbManager));
    }

    // ── helpers ──

    private void exec(String sql) throws DBException {
        var logical = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (logical == null) return;
        PhysicalOperator physical = PhysicalPlanner.generateOperator(dbManager, logical);
        physical.Begin();
        while (physical.hasNext()) { physical.Next(); physical.Current(); }
        physical.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }

    private List<Value[]> query(String sql) throws DBException {
        var logical = LogicalPlanner.resolveAndPlan(dbManager, sql);
        PhysicalOperator physical = PhysicalPlanner.generateOperator(dbManager, logical);
        List<Value[]> rows = new ArrayList<>();
        physical.Begin();
        while (physical.hasNext()) {
            physical.Next();
            rows.add(physical.Current().getValues());
        }
        physical.Close();
        return rows;
    }

    private List<Object> col(List<Value[]> rows, int idx) {
        return rows.stream().map(r -> r[idx].value).toList();
    }

    // ── tests ──

    @Nested
    @DisplayName("README 示例 SQL")
    class ReadmeExample {

        @Test
        @DisplayName("create → insert × 6 → select * → select where =")
        void testReadmeExample() throws DBException {
            exec("CREATE TABLE t( id int, name char, age int, gpa float)");

            exec("INSERT INTO t (id, name, age, gpa) VALUES (1, 'a', 18, 3.6)");
            exec("INSERT INTO t (id, name, age, gpa) VALUES (2, 'b', 19, 3.65)");
            exec("INSERT INTO t (id, name, age, gpa) VALUES (3, 'abb', 18, 3.86)");
            exec("INSERT INTO t (id, name, age, gpa) VALUES (4, 'abc', 19, 2.34)");
            exec("INSERT INTO t (id, name, age, gpa) VALUES (5, 'ef', 20, 3.25)");
            exec("INSERT INTO t (id, name, age, gpa) VALUES (6, 'bbc', 21, 3.20)");

            var all = query("SELECT * FROM t");
            assertThat(col(all, 0)).containsExactly(1L, 2L, 3L, 4L, 5L, 6L);

            var filtered = query("SELECT * FROM t WHERE t.age = 19");
            assertThat(col(filtered, 0)).containsExactly(2L, 4L);
        }
    }

    @Nested
    @DisplayName("投影查询")
    class Projection {

        @BeforeEach
        void setupData() throws DBException {
            exec("CREATE TABLE t( id int, name char, age int, gpa float)");
            exec("INSERT INTO t VALUES (1, 'a', 18, 3.6)");
            exec("INSERT INTO t VALUES (2, 'b', 19, 3.65)");
            exec("INSERT INTO t VALUES (3, 'abb', 18, 3.86)");
            exec("INSERT INTO t VALUES (4, 'abc', 19, 2.34)");
            exec("INSERT INTO t VALUES (5, 'ef', 20, 3.25)");
            exec("INSERT INTO t VALUES (6, 'bbc', 21, 3.20)");
        }

        @Test
        @DisplayName("SELECT t.id, t.name — 投影指定列")
        void testSelectColumns() throws DBException {
            var rows = query("SELECT t.id, t.name FROM t WHERE t.age > 18");
            assertThat(col(rows, 0)).containsExactly(2L, 4L, 5L, 6L);
            assertThat(rows).allMatch(r -> r.length == 2);
        }

        @Test
        @DisplayName("SELECT * — 返回所有列")
        void testSelectStar() throws DBException {
            var rows = query("SELECT * FROM t");
            assertThat(rows).hasSize(6);
            assertThat(rows.get(0)).hasSize(4);
        }
    }

    @Nested
    @DisplayName("比较运算符")
    class Comparison {

        @BeforeEach
        void setupData() throws DBException {
            exec("CREATE TABLE t( id int, age int)");
            for (int i = 1; i <= 10; i++) {
                exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));
            }
        }

        @Test
        @DisplayName("> 大于")
        void testGreaterThan() throws DBException {
            var rows = query("SELECT * FROM t WHERE t.age > 17");
            assertThat(col(rows, 0)).containsExactly(8L, 9L, 10L);
        }

        @Test
        @DisplayName("< 小于")
        void testLessThan() throws DBException {
            var rows = query("SELECT * FROM t WHERE t.age < 14");
            assertThat(col(rows, 0)).containsExactly(1L, 2L, 3L);
        }

        @Test
        @DisplayName(">= 大于等于")
        void testGreaterThanEquals() throws DBException {
            var rows = query("SELECT * FROM t WHERE t.age >= 19");
            assertThat(col(rows, 0)).containsExactly(9L, 10L);
        }

        @Test
        @DisplayName("<= 小于等于")
        void testLessThanEquals() throws DBException {
            var rows = query("SELECT * FROM t WHERE t.age <= 13");
            assertThat(col(rows, 0)).containsExactly(1L, 2L, 3L);
        }

        @Test
        @DisplayName("OR 条件")
        void testOr() throws DBException {
            var rows = query("SELECT * FROM t WHERE t.age = 12 OR t.age = 20");
            assertThat(col(rows, 0)).containsExactly(2L, 10L);
        }
    }

    @Nested
    @DisplayName("UPDATE")
    class Update {

        @Test
        @DisplayName("UPDATE 更新单行")
        void testUpdate() throws DBException {
            exec("CREATE TABLE t( id int, age int)");
            exec("INSERT INTO t VALUES (1, 18)");
            exec("INSERT INTO t VALUES (2, 19)");

            exec("UPDATE t SET age = 20 WHERE t.id = 1");

            var rows = query("SELECT * FROM t");
            var ages = rows.stream().map(r -> r[1].value).toList();
            assertThat(ages).containsExactly(20L, 19L);
        }
    }

    @Nested
    @DisplayName("DELETE")
    class Delete {

        @Test
        @DisplayName("DELETE 删除单行")
        void testDeleteWhere() throws DBException {
            exec("CREATE TABLE t( id int, age int)");
            exec("INSERT INTO t VALUES (1, 18)");
            exec("INSERT INTO t VALUES (2, 19)");
            exec("INSERT INTO t VALUES (3, 20)");

            exec("DELETE FROM t WHERE t.age > 18");

            var rows = query("SELECT * FROM t");
            assertThat(col(rows, 0)).containsExactly(1L);
        }

        @Test
        @DisplayName("DELETE 无条件删除全部")
        void testDeleteAll() throws DBException {
            exec("CREATE TABLE t( id int)");
            exec("INSERT INTO t VALUES (1)");
            exec("INSERT INTO t VALUES (2)");

            exec("DELETE FROM t");

            var rows = query("SELECT * FROM t");
            assertThat(rows).isEmpty();
        }
    }

    @Nested
    @DisplayName("DDL 完整流程")
    class DDL {

        @Test
        @DisplayName("CREATE → SHOW → DESC → INSERT → DROP")
        void testFullDDLFlow() throws DBException {
            exec("CREATE TABLE users (id int, name char)");
            assertThat(dbManager.isTableExists("users")).isTrue();

            exec("SHOW TABLES");
            exec("DESC users");
            exec("INSERT INTO users VALUES (1, 'alice')");

            exec("DROP TABLE users");
            assertThat(dbManager.isTableExists("users")).isFalse();
        }
    }
}
