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

class IndexQueryTest {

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
    @DisplayName("Index scan with data")
    class IndexScan {

        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, age int)");
            for (int i = 1; i <= 10; i++)
                exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));
        }

        @Test
        @DisplayName("CREATE INDEX then SELECT returns all rows via index")
        void testCreateIndexThenSelect() throws DBException {
            exec("CREATE INDEX idx_id ON t(id)");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).containsExactlyInAnyOrder(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L);
        }

        @Test
        @DisplayName("index maintained after INSERT")
        void testIndexAfterInsert() throws DBException {
            exec("CREATE INDEX idx_id ON t(id)");
            exec("INSERT INTO t VALUES (11, 21)");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).contains(11L);
        }

        @Test
        @DisplayName("index maintained after DELETE")
        void testIndexAfterDelete() throws DBException {
            exec("CREATE INDEX idx_id ON t(id)");
            exec("DELETE FROM t WHERE t.id = 5");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).doesNotContain(5L);
            assertThat(ids).hasSize(9);
        }

        @Test
        @DisplayName("index maintained after UPDATE of indexed column")
        void testIndexAfterUpdateIndexedCol() throws DBException {
            exec("CREATE INDEX idx_age ON t(age)");
            exec("UPDATE t SET age = 99 WHERE t.id = 3");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).hasSize(10);
            // Verify the update is visible
            var log = LogicalPlanner.resolveAndPlan(dbManager, "SELECT * FROM t WHERE t.age = 99");
            PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
            List<Object> result = new ArrayList<>();
            phy.Begin();
            while (phy.hasNext()) { phy.Next(); result.add(phy.Current().getValues()[0].value); }
            phy.Close();
            assertThat(result).containsExactly(3L);
        }

        @Test
        @DisplayName("multiple indexes on same table")
        void testMultipleIndexes() throws DBException {
            exec("CREATE INDEX idx_id ON t(id)");
            exec("CREATE INDEX idx_age ON t(age)");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).hasSize(10);
        }

        @Test
        @DisplayName("index with WHERE filter works correctly")
        void testIndexWithWhere() throws DBException {
            exec("CREATE INDEX idx_age ON t(age)");
            var ids = queryIds("SELECT * FROM t WHERE t.age > 15");
            assertThat(ids).containsExactlyInAnyOrder(6L, 7L, 8L, 9L, 10L);
        }
    }

    @Nested
    @DisplayName("Transaction + Index")
    class TransactionIndex {

        @Test
        @DisplayName("index survives transaction rollback")
        void testIndexWithRollback() throws DBException {
            exec("CREATE TABLE t (id int, age int)");
            exec("INSERT INTO t VALUES (1, 10)");
            exec("CREATE INDEX idx_age ON t(age)");
            exec("BEGIN");
            exec("INSERT INTO t VALUES (2, 20)");
            exec("ROLLBACK");
            var ids = queryIds("SELECT * FROM t");
            assertThat(ids).containsExactly(1L);
            assertThat(ids).doesNotContain(2L);
        }
    }
}
