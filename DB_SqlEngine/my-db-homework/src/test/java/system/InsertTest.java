package system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.meta.MetaManager;
import edu.sustech.cs307.optimizer.LogicalPlanner;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.*;

class InsertTest {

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
    @DisplayName("INSERT 基本测试")
    void testBasicInsert() throws DBException {
        executeSQL("CREATE TABLE t( id int, name char, age int, gpa float)");
        assertThatCode(() -> executeSQL(
            "INSERT INTO t (id, name, age, gpa) VALUES (1, 'a', 18, 3.6)"))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("INSERT 后 SELECT 能查到数据")
    void testInsertThenSelect() throws DBException {
        executeSQL("CREATE TABLE t( id int, name char, age int, gpa float)");
        executeSQL("INSERT INTO t (id, name, age, gpa) VALUES (1, 'a', 18, 3.6)");
        executeSQL("INSERT INTO t (id, name, age, gpa) VALUES (2, 'b', 19, 3.65)");

        var result = selectIds("SELECT * FROM t");
        assertThat(result).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("INSERT 不带列名")
    void testInsertWithoutColumns() throws DBException {
        executeSQL("CREATE TABLE t( id int, name char, age int, gpa float)");
        assertThatCode(() -> executeSQL(
            "INSERT INTO t VALUES (1, 'a', 18, 3.6)"))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("INSERT 后 WHERE 过滤")
    void testInsertThenFilteredSelect() throws DBException {
        executeSQL("CREATE TABLE t( id int, name char, age int, gpa float)");
        executeSQL("INSERT INTO t (id, name, age, gpa) VALUES (1, 'a', 18, 3.6)");
        executeSQL("INSERT INTO t (id, name, age, gpa) VALUES (2, 'b', 19, 3.65)");
        executeSQL("INSERT INTO t (id, name, age, gpa) VALUES (3, 'abb', 18, 3.86)");

        var result = selectIds("SELECT * FROM t WHERE t.age = 18");
        assertThat(result).containsExactly(1L, 3L);
    }

    private void executeSQL(String sql) throws DBException {
        var logicalOperator = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (logicalOperator == null) return;
        PhysicalOperator physicalOperator = edu.sustech.cs307.optimizer.PhysicalPlanner
                .generateOperator(dbManager, logicalOperator);
        physicalOperator.Begin();
        while (physicalOperator.hasNext()) { physicalOperator.Next(); physicalOperator.Current(); }
        physicalOperator.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }

    private java.util.List<Long> selectIds(String sql) throws DBException {
        var logicalOperator = LogicalPlanner.resolveAndPlan(dbManager, sql);
        PhysicalOperator physicalOperator = edu.sustech.cs307.optimizer.PhysicalPlanner
                .generateOperator(dbManager, logicalOperator);
        java.util.List<Long> ids = new java.util.ArrayList<>();
        physicalOperator.Begin();
        while (physicalOperator.hasNext()) {
            physicalOperator.Next();
            Tuple tuple = physicalOperator.Current();
            ids.add((Long) tuple.getValues()[0].value);
        }
        physicalOperator.Close();
        return ids;
    }
}
