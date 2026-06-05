package edu.sustech.cs307.system;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.storage.DiskManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * 事务管理器 —— 基于文件系统快照实现。
 * BEGIN 时全量复制数据库目录作为回滚点，COMMIT 时持久化并清理，ROLLBACK 时从快照恢复。
 * 保存点用 Map&lt;String, Deque&lt;Path&gt;&gt; 支持同名栈遮蔽语义。
 */
public class TransactionManager {

    private final DBManager dbManager;
    /** BEGIN 时的数据库全量快照，事务回滚锚点 */
    private Path transactionSnapshot;
    /** 是否处于活跃事务 */
    private boolean inTransaction;
    /** 保存点名 → 快照栈（栈顶为当前活跃快照，支持同名遮蔽） */
    private final Map<String, Deque<Path>> savepoints;

    public TransactionManager(DBManager dbManager) {
        this.dbManager = dbManager;
        this.savepoints = new HashMap<>();
    }

    /** 开启事务：检查重入 → 创建快照 → 标记活跃 → 清空保存点 */
    public void begin() throws DBException {
        if (inTransaction) {
            throw new DBException(ExceptionTypes.TransactionAlreadyActive());
        }
        transactionSnapshot = createSnapshot();
        inTransaction = true;
        savepoints.clear();
    }

    /** 提交事务：持久化脏页+元数据 → 删除所有快照 → 退出事务。不在事务中则为 no-op。 */
    public void commit() throws DBException {
        if (!inTransaction) {
            return;
        }
        dbManager.persistRuntimeState();
        cleanupSnapshots();
        inTransaction = false;
    }

    /** 全量回滚：恢复 BEGIN 快照 → 清理所有快照 → 退出事务。不在事务中则为 no-op。 */
    public void rollback() throws DBException {
        if (!inTransaction) {
            return;
        }
        restoreSnapshot(transactionSnapshot);
        cleanupSnapshots();
        inTransaction = false;
    }

    /** 创建保存点：创建快照 → 压入同名栈顶。同名遵循栈遮蔽语义。 */
    public void savepoint(String savepointName) throws DBException {
        if (!inTransaction) {
            throw new DBException(ExceptionTypes.TransactionRequired());
        }
        Path savepointSnapshot = createSnapshot();
        savepoints.computeIfAbsent(savepointName, k -> new ArrayDeque<>()).push(savepointSnapshot);
    }

    /** 回滚到保存点：peek 栈顶快照 → 恢复数据库。peek 而非 pop，保存点保持活跃可重复回滚。 */
    public void rollbackToSavepoint(String savepointName) throws DBException {
        if (!inTransaction) {
            throw new DBException(ExceptionTypes.TransactionRequired());
        }
        Deque<Path> stack = savepoints.get(savepointName);
        if (stack == null || stack.isEmpty()) {
            throw new DBException(ExceptionTypes.SavepointDoesNotExist());
        }
        Path savepointSnapshot = stack.peek();
        restoreSnapshot(savepointSnapshot);
    }

    /** 释放保存点：pop 栈顶快照 → 删除目录。栈空则移除 key，底层同名保存点自动暴露。 */
    public void releaseSavepoint(String savepointName) throws DBException {
        if (!inTransaction) {
            throw new DBException(ExceptionTypes.TransactionRequired());
        }
        Deque<Path> stack = savepoints.get(savepointName);
        if (stack == null || stack.isEmpty()) {
            throw new DBException(ExceptionTypes.SavepointDoesNotExist());
        }
        Path savepointPath = stack.pop();
        if (stack.isEmpty()) {
            savepoints.remove(savepointName);
        }
        deleteSnapshot(savepointPath);
    }

    /**
     * 创建数据库快照。三步：① 刷盘  ② 创建临时目录  ③ 递归复制数据库根目录。
     * 先刷盘是因为 BufferPool 脏页未写盘，必须先持久化再复制。
     */
    private Path createSnapshot() throws DBException {
        dbManager.persistRuntimeState();
        Path snapshotDir;
        try {
            snapshotDir = Files.createTempDirectory("cs307-txn-");
            copyDirectoryContents(getDbRoot(), snapshotDir);
        } catch (IOException e) {
            throw new DBException(ExceptionTypes.BadIOError(e.getMessage()));
        }
        return snapshotDir;
    }

    private Path getDbRoot() {
        return Path.of(dbManager.getDiskManager().getCurrentDir());
    }

    /**
     * 从快照恢复数据库。六步：
     *   ① 刷盘当前状态  ② 清空数据库目录  ③ 从快照复制回文件
     *   ④ 清空缓冲池（磁盘已变，缓存页全部失效）  ⑤ 重载 DiskManager 元数据  ⑥ 重载表结构
     */
    private void restoreSnapshot(Path snapshot) throws DBException {
        dbManager.persistRuntimeState();
        try {
            deleteDirectoryContents(getDbRoot());
            copyDirectoryContents(snapshot, getDbRoot());
        } catch (IOException e) {
            throw new DBException(ExceptionTypes.BadIOError(e.getMessage()));
        }
        dbManager.getBufferPool().ResetAll();
        DiskManager diskManager = dbManager.getDiskManager();
        diskManager.filePages = DiskManager.read_disk_manager_meta_from_dir(diskManager.getCurrentDir());
        dbManager.getMetaManager().reload();
    }

    /** 清空所有快照临时目录（COMMIT/ROLLBACK 终结时调用） */
    private void cleanupSnapshots() throws DBException {
        if (transactionSnapshot != null) {
            deleteSnapshot(transactionSnapshot);
            transactionSnapshot = null;
        }
        for (Deque<Path> stack : savepoints.values()) {
            for (Path path : stack) {
                deleteSnapshot(path);
            }
        }
        savepoints.clear();
    }

    /** 删除单个快照目录及其内容 */
    private void deleteSnapshot(Path snapshot) throws DBException {
        try {
            deleteDirectoryContents(snapshot);
            Files.deleteIfExists(snapshot);
        } catch (IOException e) {
            throw new DBException(ExceptionTypes.BadIOError(e.getMessage()));
        }
    }

    /** 递归删除目录内容（深度逆序，先删文件再删父目录） */
    private void deleteDirectoryContents(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var paths = Files.walk(dir)) {
            var list = paths.sorted(Comparator.reverseOrder()).toList();
            for (Path path : list) {
                if (!path.equals(dir)) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    /** 递归复制目录内容，保持目录结构，文件连同属性一并复制 */
    private void copyDirectoryContents(Path sourceRoot, Path targetRoot) throws IOException {
        if (!Files.exists(sourceRoot)) {
            Files.createDirectories(targetRoot);
            return;
        }
        Files.createDirectories(targetRoot);
        try (var paths = Files.walk(sourceRoot)) {
            for (Path source : paths.toList()) {
                Path relative = sourceRoot.relativize(source);
                Path target = targetRoot.resolve(relative);
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                }
            }
        }
    }
}
