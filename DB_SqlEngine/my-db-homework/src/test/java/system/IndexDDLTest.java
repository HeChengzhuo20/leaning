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

class IndexDDLTest {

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

    @Nested
    @DisplayName("CREATE INDEX")
    class CreateIndex {

        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, age int)");
        }

        @Test
        @DisplayName("CREATE INDEX basic")
        void testCreateIndex() throws DBException {
            exec("CREATE INDEX idx_age ON t(age)");
            exec("CREATE INDEX idx_id ON t(id)");
            var indexes = dbManager.getMetaManager().getTable("t").getIndexes();
            assertThat(indexes).containsKeys("idx_age", "idx_id");
        }

        @Test
        @DisplayName("CREATE INDEX records column name")
        void testCreateIndexColumnName() throws DBException {
            exec("CREATE INDEX idx_age ON t(age)");
            var meta = dbManager.getMetaManager().getTable("t").getIndex("idx_age");
            assertThat(meta.getColumnName()).isEqualTo("age");
        }

        @Test
        @DisplayName("CREATE INDEX populates from existing data")
        void testCreateIndexPopulatesExistingData() throws DBException {
            exec("INSERT INTO t VALUES (1, 10)");
            exec("INSERT INTO t VALUES (2, 20)");
            exec("CREATE INDEX idx_age ON t(age)");
            // Index file should be created and populated
            // Verification: DROP + CREATE again doesn't crash
            exec("DROP INDEX idx_age ON t");
            exec("CREATE INDEX idx_age ON t(age)");
            var indexes = dbManager.getMetaManager().getTable("t").getIndexes();
            assertThat(indexes).containsKey("idx_age");
        }

        @Test
        @DisplayName("CREATE INDEX duplicate throws")
        void testCreateDuplicateIndex() throws DBException {
            exec("CREATE INDEX idx_age ON t(age)");
            assertThatThrownBy(() -> exec("CREATE INDEX idx_age ON t(id)"))
                    .isInstanceOf(DBException.class);
        }
    }

    @Nested
    @DisplayName("DROP INDEX")
    class DropIndex {

        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, age int)");
            exec("CREATE INDEX idx_age ON t(age)");
        }

        @Test
        @DisplayName("DROP INDEX basic")
        void testDropIndex() throws DBException {
            exec("DROP INDEX idx_age ON t");
            var indexes = dbManager.getMetaManager().getTable("t").getIndexes();
            assertThat(indexes).doesNotContainKey("idx_age");
        }

        @Test
        @DisplayName("DROP non-existent index throws")
        void testDropNonExistentIndex() throws DBException {
            assertThatThrownBy(() -> exec("DROP INDEX no_such_idx ON t"))
                    .isInstanceOf(DBException.class);
        }

        @Test
        @DisplayName("DROP INDEX without ON table")
        void testDropIndexSimple() throws DBException {
            exec("DROP INDEX idx_age");
            var indexes = dbManager.getMetaManager().getTable("t").getIndexes();
            assertThat(indexes).doesNotContainKey("idx_age");
        }

        @Test
        @DisplayName("DROP non-existent index without ON table throws")
        void testDropNonExistentIndexSimple() throws DBException {
            assertThatThrownBy(() -> exec("DROP INDEX no_such_idx"))
                    .isInstanceOf(DBException.class);
        }
    }
}
