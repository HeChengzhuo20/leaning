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

class AggregateTest {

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

    private List<Object[]> query(String sql) throws DBException {
        var log = LogicalPlanner.resolveAndPlan(dbManager, sql);
        PhysicalOperator phy = PhysicalPlanner.generateOperator(dbManager, log);
        List<Object[]> rows = new ArrayList<>();
        phy.Begin();
        while (phy.hasNext()) {
            phy.Next();
            Tuple t = phy.Current();
            var vals = t.getValues();
            Object[] row = new Object[vals.length];
            for (int i = 0; i < vals.length; i++)
                row[i] = vals[i] != null ? vals[i].value : null;
            rows.add(row);
        }
        phy.Close();
        return rows;
    }

    @Nested
    @DisplayName("MAX / MIN")
    class MaxMin {
        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, age int, gpa float)");
            exec("INSERT INTO t VALUES (1, 18, 3.6)");
            exec("INSERT INTO t VALUES (2, 19, 3.65)");
            exec("INSERT INTO t VALUES (3, 18, 3.86)");
            exec("INSERT INTO t VALUES (4, 19, 2.34)");
            exec("INSERT INTO t VALUES (5, 20, 3.25)");
        }

        @Test
        @DisplayName("SELECT MAX(age) FROM t")
        void testMax() throws DBException {
            var rows = query("SELECT MAX(age) FROM t");
            assertThat(rows).hasSize(1);
            assertThat(rows.get(0)[0]).isEqualTo(20L);
        }

        @Test
        @DisplayName("SELECT MIN(age) FROM t")
        void testMin() throws DBException {
            var rows = query("SELECT MIN(age) FROM t");
            assertThat(rows.get(0)[0]).isEqualTo(18L);
        }

        @Test
        @DisplayName("SELECT MAX(gpa) FROM t")
        void testMaxFloat() throws DBException {
            var rows = query("SELECT MAX(gpa) FROM t");
            assertThat(rows.get(0)[0]).isEqualTo(3.86);
        }

        @Test
        @DisplayName("SELECT MAX(age) WHERE")
        void testMaxWithWhere() throws DBException {
            var rows = query("SELECT MAX(age) FROM t WHERE t.gpa < 3.5");
            assertThat(rows.get(0)[0]).isEqualTo(20L);
        }

        @Test
        @DisplayName("SELECT MIN(gpa) FROM t")
        void testMinFloat() throws DBException {
            var rows = query("SELECT MIN(gpa) FROM t");
            assertThat(rows.get(0)[0]).isEqualTo(2.34);
        }
    }

    @Nested
    @DisplayName("ORDER BY")
    class OrderBy {
        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (id int, name char, age int)");
            exec("INSERT INTO t VALUES (3, 'charlie', 20)");
            exec("INSERT INTO t VALUES (1, 'alice', 18)");
            exec("INSERT INTO t VALUES (2, 'bob', 19)");
        }

        @Test
        @DisplayName("ORDER BY age ASC")
        void testOrderByAsc() throws DBException {
            var rows = query("SELECT * FROM t ORDER BY age ASC");
            List<Object> ages = new ArrayList<>();
            for (Object[] r : rows) ages.add(r[2]);
            assertThat(ages).containsExactly(18L, 19L, 20L);
        }

        @Test
        @DisplayName("ORDER BY id DESC")
        void testOrderByDesc() throws DBException {
            var rows = query("SELECT * FROM t ORDER BY id DESC");
            List<Object> ids = new ArrayList<>();
            for (Object[] r : rows) ids.add(r[0]);
            assertThat(ids).containsExactly(3L, 2L, 1L);
        }

        @Test
        @DisplayName("ORDER BY + WHERE")
        void testOrderByWithWhere() throws DBException {
            exec("INSERT INTO t VALUES (4, 'dave', 22)");
            var rows = query("SELECT * FROM t WHERE t.age >= 19 ORDER BY age ASC");
            List<Object> ages = new ArrayList<>();
            for (Object[] r : rows) ages.add(r[2]);
            assertThat(ages).containsExactly(19L, 20L, 22L);
        }
    }

    @Nested
    @DisplayName("GROUP BY")
    class GroupBy {
        @BeforeEach
        void setup() throws DBException {
            exec("CREATE TABLE t (name char, age int, score int)");
            exec("INSERT INTO t VALUES ('alice', 18, 90)");
            exec("INSERT INTO t VALUES ('bob', 19, 85)");
            exec("INSERT INTO t VALUES ('alice', 18, 95)");
            exec("INSERT INTO t VALUES ('charlie', 20, 88)");
            exec("INSERT INTO t VALUES ('bob', 19, 92)");
        }

        @Test
        @DisplayName("GROUP BY age + COUNT(*) + ORDER BY")
        void testGroupByCount() throws DBException {
            var rows = query("SELECT COUNT(*) FROM t GROUP BY age ORDER BY age ASC");
            assertThat(rows).hasSize(3);
            // age 18: 2, age 19: 2, age 20: 1
        }

        @Test
        @DisplayName("GROUP BY name + MAX(score)")
        void testGroupByMax() throws DBException {
            var rows = query("SELECT MAX(score) FROM t GROUP BY name ORDER BY name ASC");
            assertThat(rows).hasSize(3);
        }

        @Test
        @DisplayName("GROUP BY name + MIN(score)")
        void testGroupByMin() throws DBException {
            var rows = query("SELECT MIN(score) FROM t GROUP BY name ORDER BY name ASC");
            assertThat(rows).hasSize(3);
        }
    }

    @Test
    @DisplayName("SELECT COUNT(*) 回归")
    void testCountRegression() throws DBException {
        exec("CREATE TABLE t (id int)");
        exec("INSERT INTO t VALUES (1)");
        exec("INSERT INTO t VALUES (2)");
        var rows = query("SELECT COUNT(*) FROM t");
        assertThat(rows.get(0)[0]).isEqualTo(2L);
    }
}
