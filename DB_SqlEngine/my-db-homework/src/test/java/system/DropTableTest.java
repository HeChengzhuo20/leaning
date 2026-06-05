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

import static org.assertj.core.api.Assertions.*;

class DropTableTest {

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
    @DisplayName("DROP TABLE 删除已存在的表")
    void testDropTable() throws DBException {
        executeSQL("CREATE TABLE t (id int)");
        assertThat(dbManager.isTableExists("t")).isTrue();

        executeSQL("DROP TABLE t");
        assertThat(dbManager.isTableExists("t")).isFalse();
    }

    @Test
    @DisplayName("DROP TABLE 删除不存在的表应报错")
    void testDropTableNotExist() {
        assertThatThrownBy(() -> executeSQL("DROP TABLE nonexist"))
                .isInstanceOf(DBException.class)
                .hasMessageContaining("TABLE_DOES_NOT_EXIST");
    }

    @Test
    @DisplayName("DROP TABLE IF EXISTS 不存在的表不应报错")
    void testDropTableIfExists() throws DBException {
        assertThatCode(() -> executeSQL("DROP TABLE IF EXISTS nonexist"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("DROP TABLE 后 SHOW TABLES 不再包含该表")
    void testDropTableRemovesFromShowTables() throws DBException {
        executeSQL("CREATE TABLE t1 (id int)");
        executeSQL("CREATE TABLE t2 (id int)");
        executeSQL("DROP TABLE t1");

        assertThat(dbManager.getMetaManager().getTableNames())
                .contains("t2")
                .doesNotContain("t1");
    }

    @Test
    @DisplayName("DROP TABLE 后可以重建同名表")
    void testDropThenRecreate() throws DBException {
        executeSQL("CREATE TABLE t (id int)");
        executeSQL("INSERT INTO t (id) VALUES (1)");
        executeSQL("DROP TABLE t");

        assertThatCode(() -> executeSQL("CREATE TABLE t (id int, name char)"))
                .doesNotThrowAnyException();
        assertThat(dbManager.isTableExists("t")).isTrue();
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
