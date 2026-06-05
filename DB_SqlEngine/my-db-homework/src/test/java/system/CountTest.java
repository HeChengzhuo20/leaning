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

class CountTest {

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

    private void exec(String sql) throws DBException {
        var log = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (log == null) return;
        PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
        phy.Begin();
        while (phy.hasNext()) { phy.Next(); phy.Current(); }
        phy.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }

    private long countQuery(String sql) throws DBException {
        var log = LogicalPlanner.resolveAndPlan(dbManager, sql);
        PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
        phy.Begin();
        phy.Next();
        Tuple t = phy.Current();
        long c = (Long) t.getValues()[0].value;
        phy.Close();
        return c;
    }

    @Test
    @DisplayName("SELECT COUNT(*) — 空表返回 0")
    void testCountEmpty() throws DBException {
        exec("CREATE TABLE t (id int)");
        assertThat(countQuery("SELECT COUNT(*) FROM t")).isEqualTo(0);
    }

    @Test
    @DisplayName("SELECT COUNT(*) — 6 行返回 6")
    void testCountAll() throws DBException {
        exec("CREATE TABLE t( id int, name char, age int, gpa float)");
        exec("INSERT INTO t VALUES (1, 'a', 18, 3.6)");
        exec("INSERT INTO t VALUES (2, 'b', 19, 3.65)");
        exec("INSERT INTO t VALUES (3, 'abb', 18, 3.86)");
        exec("INSERT INTO t VALUES (4, 'abc', 19, 2.34)");
        exec("INSERT INTO t VALUES (5, 'ef', 20, 3.25)");
        exec("INSERT INTO t VALUES (6, 'bbc', 21, 3.20)");

        assertThat(countQuery("SELECT COUNT(*) FROM t")).isEqualTo(6);
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE = — 等值过滤")
    void testCountWithEquality() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        exec("INSERT INTO t VALUES (1, 18)");
        exec("INSERT INTO t VALUES (2, 19)");
        exec("INSERT INTO t VALUES (3, 18)");
        exec("INSERT INTO t VALUES (4, 19)");

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age = 19")).isEqualTo(2);
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE > — 范围过滤")
    void testCountWithGreaterThan() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        for (int i = 1; i <= 10; i++)
            exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age > 17")).isEqualTo(3);
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE < — 小于过滤")
    void testCountWithLessThan() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        for (int i = 1; i <= 10; i++)
            exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age < 14")).isEqualTo(3);
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE AND — 多条件与")
    void testCountWithAnd() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        for (int i = 1; i <= 10; i++)
            exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age > 14 AND t.age < 19"))
                .isEqualTo(4); // ages 15,16,17,18 → ids 5,6,7,8
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE OR — 多条件或")
    void testCountWithOr() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        for (int i = 1; i <= 10; i++)
            exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age = 12 OR t.age = 20"))
                .isEqualTo(2); // ids 2 and 10
    }

    @Test
    @DisplayName("SELECT COUNT(*) WHERE >= AND <= — 闭区间")
    void testCountWithClosedRange() throws DBException {
        exec("CREATE TABLE t( id int, age int)");
        for (int i = 1; i <= 10; i++)
            exec(String.format("INSERT INTO t VALUES (%d, %d)", i, 10 + i));

        assertThat(countQuery("SELECT COUNT(*) FROM t WHERE t.age >= 15 AND t.age <= 17"))
                .isEqualTo(3); // ages 15,16,17 → ids 5,6,7
    }
}
