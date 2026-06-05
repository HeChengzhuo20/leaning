package system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.logicalOperator.LogicalOperator;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class DDLTest {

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
    @DisplayName("SHOW TABLES 应列出所有已创建的表")
    void testShowTables() throws DBException {
        executeSQL("CREATE TABLE users (id int, name char)");
        executeSQL("CREATE TABLE orders (oid int, uid int)");

        // SHOW TABLES should not throw
        assertThatCode(() -> executeSQL("SHOW TABLES"))
                .doesNotThrowAnyException();

        assertThat(dbManager.getMetaManager().getTableNames())
                .contains("users", "orders");
    }

    @Test
    @DisplayName("DESCRIBE TABLE 应显示表的列信息")
    void testDescribeTable() throws DBException {
        executeSQL("CREATE TABLE users (id int, name char, gpa float)");

        assertThatCode(() -> executeSQL("DESC users"))
                .doesNotThrowAnyException();

        assertThatCode(() -> executeSQL("DESCRIBE users"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SHOW DATABASES 仍应正常工作")
    void testShowDatabases() throws DBException {
        assertThatCode(() -> executeSQL("SHOW DATABASES"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SHOW TABLES 空数据库不报错")
    void testShowTablesEmpty() throws DBException {
        assertThatCode(() -> executeSQL("SHOW TABLES"))
                .doesNotThrowAnyException();
    }

    private void executeSQL(String sql) throws DBException {
        LogicalOperator logicalOperator = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (logicalOperator == null) {
            return;
        }
        var physicalOperator = edu.sustech.cs307.optimizer.PhysicalPlanner.generateOperator(dbManager, logicalOperator);
        physicalOperator.Begin();
        while (physicalOperator.hasNext()) {
            physicalOperator.Next();
            physicalOperator.Current();
        }
        physicalOperator.Close();
        dbManager.getBufferPool().FlushAllPages("");
    }
}
