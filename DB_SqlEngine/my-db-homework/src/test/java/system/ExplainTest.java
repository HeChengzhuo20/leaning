package system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.MetaManager;
import edu.sustech.cs307.optimizer.LogicalPlanner;
import edu.sustech.cs307.storage.BufferPool;
import edu.sustech.cs307.storage.DiskManager;
import edu.sustech.cs307.storage.replacer.ClockReplacer;
import edu.sustech.cs307.storage.replacer.PageReplacer;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.system.RecordManager;
import edu.sustech.cs307.system.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThatCode;

class ExplainTest {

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

    @Test
    @DisplayName("EXPLAIN DELETE 不报错")
    void testExplainDelete() throws DBException {
        executeSQL("CREATE TABLE t (id int, name char, age int)");
        assertThatCode(() -> executeSQL("EXPLAIN DELETE FROM t WHERE t.age > 18"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("EXPLAIN SELECT 不报错")
    void testExplainSelect() throws DBException {
        executeSQL("CREATE TABLE t (id int, name char, age int)");
        assertThatCode(() -> executeSQL("EXPLAIN SELECT * FROM t WHERE t.age > 18"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("EXPLAIN UPDATE 不报错")
    void testExplainUpdate() throws DBException {
        executeSQL("CREATE TABLE t (id int, name char, age int)");
        assertThatCode(() -> executeSQL("EXPLAIN UPDATE t SET age = 20 WHERE t.id = 1"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("EXPLAIN SELECT with JOIN 不报错")
    void testExplainSelectJoin() throws DBException {
        executeSQL("CREATE TABLE t1 (id int, val char)");
        executeSQL("CREATE TABLE t2 (id int, score int)");
        assertThatCode(() -> executeSQL("EXPLAIN SELECT * FROM t1 JOIN t2 ON t1.id = t2.id"))
                .doesNotThrowAnyException();
    }

    private void executeSQL(String sql) throws DBException {
        var logicalOperator = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (logicalOperator == null) return;
        var physicalOperator = edu.sustech.cs307.optimizer.PhysicalPlanner.generateOperator(dbManager, logicalOperator);
        physicalOperator.Begin();
        while (physicalOperator.hasNext()) { physicalOperator.Next(); physicalOperator.Current(); }
        physicalOperator.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }
}
