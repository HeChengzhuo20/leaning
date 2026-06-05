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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.*;

class AdvancedSQLTest {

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
        Tuple.setDBManager(dbManager);
    }

    private void exec(String sql) throws DBException {
        var log = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (log == null) return;
        PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
        phy.Begin();
        while (phy.hasNext()) { phy.Next(); phy.Current(); }
        phy.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }

    private List<Object> queryIds(String sql) throws DBException {
        var log = LogicalPlanner.resolveAndPlan(dbManager, sql);
        PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
        List<Object> ids = new ArrayList<>();
        phy.Begin();
        while (phy.hasNext()) {
            phy.Next();
            ids.add(phy.Current().getValues()[0].value);
        }
        phy.Close();
        return ids;
    }

    @Nested
    @DisplayName("IN / NOT IN")
    class InNotIn {
        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, age int)");
            for (int i = 1; i <= 10; i++)
                exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));
        }

        @Test
        @DisplayName("IN (1, 3, 5)")
        void testIn() throws DBException {
            var ids = queryIds("SELECT * FROM t WHERE t.id IN (1, 3, 5)");
            assertThat(ids).containsExactly(1L, 3L, 5L);
        }

        @Test
        @DisplayName("NOT IN (1, 2, 3, 4, 5, 6, 7, 8)")
        void testNotIn() throws DBException {
            var ids = queryIds("SELECT * FROM t WHERE t.id NOT IN (1, 2, 3, 4, 5, 6, 7, 8)");
            assertThat(ids).containsExactly(9L, 10L);
        }

        @Test
        @DisplayName("IN 配合 AND")
        void testInWithAnd() throws DBException {
            var ids = queryIds("SELECT * FROM t WHERE t.id IN (1, 2, 3, 4, 5) AND t.age > 13");
            assertThat(ids).containsExactly(4L, 5L);
        }
    }

    @Nested
    @DisplayName("ALTER TABLE")
    class AlterTable {
        @Test
        @DisplayName("ALTER TABLE ADD COLUMN int")
        void testAddColumn() throws DBException {
            exec("CREATE TABLE t (id int)");
            exec("ALTER TABLE t ADD COLUMN age int");
            assertThat(dbManager.getMetaManager().getTable("t").getColumnMeta("age")).isNotNull();
        }

        @Test
        @DisplayName("ALTER TABLE ADD COLUMN char")
        void testAddCharColumn() throws DBException {
            exec("CREATE TABLE t (id int)");
            exec("ALTER TABLE t ADD name char");
            assertThat(dbManager.getMetaManager().getTable("t").getColumnMeta("name")).isNotNull();
        }

        @Test
        @DisplayName("ALTER TABLE DROP COLUMN")
        void testDropColumn() throws DBException {
            exec("CREATE TABLE t (id int, age int, name char)");
            exec("ALTER TABLE t DROP COLUMN age");
            assertThat(dbManager.getMetaManager().getTable("t").getColumnMeta("age")).isNull();
        }

        @Test
        @DisplayName("ALTER TABLE ADD without COLUMN keyword")
        void testAddWithoutColumnKeyword() throws DBException {
            exec("CREATE TABLE t (id int)");
            exec("ALTER TABLE t ADD score float");
            assertThat(dbManager.getMetaManager().getTable("t").getColumnMeta("score")).isNotNull();
        }
    }

    @Nested
    @DisplayName("EXISTS")
    class Exists {
        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t1 (id int)");
            exec("CREATE TABLE t2 (id int)");
            exec("INSERT INTO t1 VALUES (1)");
            exec("INSERT INTO t1 VALUES (2)");
            exec("INSERT INTO t1 VALUES (3)");
            exec("INSERT INTO t2 VALUES (2)");
            exec("INSERT INTO t2 VALUES (4)");
        }

        @Test
        @DisplayName("EXISTS 基本测试")
        void testExists() throws DBException {
            // t1 has rows → EXISTS should match
            var ids = queryIds("SELECT * FROM t1 WHERE EXISTS (SELECT * FROM t2)");
            assertThat(ids).hasSize(3); // all 3 rows match because t2 exists
        }
    }
}
